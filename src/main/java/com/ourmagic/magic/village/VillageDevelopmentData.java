package com.ourmagic.magic.village;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** Dimension-local settlement identity and resource ledger. All mutations on the server thread. */
public final class VillageDevelopmentData extends SavedData {
    private static final String ID = "ourmagic_village_development";
    public enum Resource { WOOD, STONE, FOOD }
    public enum Work { BUILD, INFRASTRUCTURE, HARVEST_WOOD, MINE_STONE, REQUEST_SUPPLIES, IDLE }
    // Village-only construction cost; does not alter vanilla recipes.
    public static final int BED_WOOD_COST = 3;
    public enum ProjectType {
        BED(BED_WOOD_COST, 0), COTTAGE(48, 24), FARM(16, 0), LUMBER_WORKSHOP(32, 8),
        MINER_WORKSHOP(24, 32), GUARD_POST(24, 32), WARD_PLATFORM(8, 48), ROAD(0, 2), STREET_LAMP(3, 1), WALL_SECTION(0, 6), GATEHOUSE(12, 16), TOWNHOUSE(96, 48), LARGE_TOWNHOUSE(144, 72), RESIDENTIAL_HALL(192, 96), BARRACKS(64, 64), GUARD_TOWER(32, 48);
        public final int wood, stone;
        ProjectType(int wood, int stone) { this.wood = wood; this.stone = stone; }
    }
    public record Project(ProjectType type, int quantity) {
        public Project {
            if (quantity < 1 || quantity > 64) throw new IllegalArgumentException("invalid quantity");
        }
        public int wood() { return type.wood * quantity; }
        public int stone() { return type.stone * quantity; }
    }
    private static final int MAX_STOCK = 100000;
    private final Map<Long, Settlement> settlements = new LinkedHashMap<>();
    private static final class Settlement {
        final int[] stock = new int[Resource.values().length];
        final java.util.ArrayList<Project> queue = new java.util.ArrayList<>();
        boolean bootstrapUsed;
        final java.util.ArrayList<Long> cottages = new java.util.ArrayList<>();
        final Map<Long,ProjectType> residences = new LinkedHashMap<>();
        final Map<Long,ProjectType> buildings = new LinkedHashMap<>();
        HousingUpgrade renovation;
        int renovationStep;
        int renovationSignature;
        boolean renovationStarted;
        boolean emergencyBedNeeded;
        boolean renovationRosterKnown;
        final Map<java.util.UUID,Long> renovationResidents=new LinkedHashMap<>();
        int pendingRenovationStep=-1;
        long buildOrigin;
        int buildStep;
        ProjectType buildType;
        int population;
        int beds;
        long observedAt = -1;
    }
    public static VillageDevelopmentData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageDevelopmentData::load, VillageDevelopmentData::new, ID);
    }
    public boolean register(ChunkPos start) {
        if (settlements.putIfAbsent(start.toLong(), new Settlement()) != null) return false;
        setDirty();
        return true;
    }
    public boolean contains(ChunkPos start) { return settlements.containsKey(start.toLong()); }
    public void observe(ChunkPos start, int population, int beds, long gameTime) {
        Settlement s = require(start);
        s.population = Math.max(0, population);
        s.beds = Math.max(0, beds);
        s.observedAt = gameTime;
        planHousing(start);
        setDirty();
    }
    public boolean bootstrapUsed(ChunkPos start) { return require(start).bootstrapUsed; }
    public void markBootstrapUsed(ChunkPos start) {
        require(start).bootstrapUsed = true;
        setDirty();
    }
    public List<Long> settlementKeys() { return List.copyOf(settlements.keySet()); }
    /** Transient chunk index rebuilt from authoritative project records on start/finish/cancel or load. */
    private record Site(long settlement,net.minecraft.world.phys.AABB bounds) {}
    private List<Long> activeRenovationKeys;
    private List<Site> activeSites;
    private final Map<Long,List<Site>> sitesByChunk=new java.util.HashMap<>();
    private void invalidateSites() {activeSites=null;activeRenovationKeys=null;sitesByChunk.clear();}
    private static net.minecraft.world.phys.AABB buildBounds(ProjectType type,long origin) {
        var p=net.minecraft.core.BlockPos.of(origin);
        int w=VillageConstructionTemplates.width(type),h=VillageConstructionTemplates.height(type);
        return new net.minecraft.world.phys.AABB(p,p.offset(w,h+1,w));
    }
    private void ensureSites() {
        if(activeSites!=null)return;
        var sites=new java.util.ArrayList<Site>();var renovations=new java.util.ArrayList<Long>();
        settlements.forEach((key,s)->{
            if(s.renovation!=null) {
                sites.add(new Site(key,VillageResidentRelocation.footprint(s.renovation)));renovations.add(key);
            }
            if(s.buildType!=null)sites.add(new Site(key,buildBounds(s.buildType,s.buildOrigin)));
        });
        for(var site:sites) {
            var box=site.bounds().inflate(1);
            int minX=((int)Math.floor(box.minX))>>4,maxX=((int)Math.floor(box.maxX))>>4;
            int minZ=((int)Math.floor(box.minZ))>>4,maxZ=((int)Math.floor(box.maxZ))>>4;
            for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++)
                sitesByChunk.computeIfAbsent(new ChunkPos(x,z).toLong(),k->new java.util.ArrayList<>()).add(site);
        }
        renovations.sort(Long::compare);activeRenovationKeys=List.copyOf(renovations);activeSites=List.copyOf(sites);
    }
    public List<Long> activeRenovationKeys() {ensureSites();return activeRenovationKeys;}
    public boolean inActiveConstruction(net.minecraft.core.BlockPos p) {
        ensureSites();
        var cell=new net.minecraft.world.phys.AABB(p);
        for(var site:sitesByChunk.getOrDefault(new ChunkPos(p).toLong(),List.of()))
            if(site.bounds().inflate(1).intersects(cell))return true;
        return false;
    }
    public boolean constructionConflict(ChunkPos start,net.minecraft.world.phys.AABB bounds) {
        ensureSites();
        for(var site:activeSites)if(site.settlement()!=start.toLong()&&site.bounds().intersects(bounds))return true;
        return false;
    }
    public int population(ChunkPos start) { return require(start).population; }
    public long observedAt(ChunkPos start) { return require(start).observedAt; }
    public int bedWoodDemand(ChunkPos start) {
        return Math.min(64, housingShortage(start)) * BED_WOOD_COST;
    }
    public int housingShortage(ChunkPos start) {
        Settlement s = require(start);
        return s.observedAt < 0 || s.population == 0 ? 0 : (int)Math.max(0L, (long)s.population - s.beds + 2);
    }
    /** Reconcile unstarted bed demand after a fresh census; no resource debit here. */
    private void planHousing(ChunkPos start) {
        Settlement s = require(start);
        s.queue.removeIf(p -> p.type() == ProjectType.BED);
        int demand = Math.min(64, housingShortage(start));
        if (demand > 0) {
            int capacity=s.cottages.size()*2+s.residences.values().stream().mapToInt(VillageDevelopmentData::plannedHousingCapacity).sum();
            boolean housingQueued=s.queue.stream().anyMatch(p -> plannedHousingCapacity(p.type())>0);
            if(capacity<s.population+2 && s.population>=4 && !housingQueued
                    && (s.buildType==null || plannedHousingCapacity(s.buildType)==0) && s.queue.size()<15)
                s.queue.add(0,new Project(preferredHousing(start),1));
            int index=!s.queue.isEmpty() && plannedHousingCapacity(s.queue.get(0).type())>0?1:0;
            s.queue.add(index,new Project(ProjectType.BED,demand));
        }
    }
    public List<Project> projects(ChunkPos start) { return List.copyOf(require(start).queue); }
    public boolean enqueue(ChunkPos start, Project project) {
        Settlement s = require(start);
        if (s.queue.size() >= 16 || s.queue.stream().anyMatch(p -> p.type() == project.type())) return false;
        s.queue.add(project);
        setDirty();
        return true;
    }
    /** Commit one successfully placed bed; server thread only. */
    public boolean completeBed(ChunkPos start) {
        Settlement s = require(start);
        if (s.queue.isEmpty() || s.queue.get(0).type() != ProjectType.BED
                || !consume(start, BED_WOOD_COST, 0)) return false;
        Project p = s.queue.remove(0);
        if (p.quantity() > 1) s.queue.add(0, new Project(ProjectType.BED, p.quantity()-1));
        s.beds++;
        setDirty();
        return true;
    }
    /** Initial population eligibility; full settlement tiers will include infrastructure. */
    public boolean wallEligible(ChunkPos start) { return population(start)>=9; }
    public int desiredBarracks(ChunkPos start) {
        int p=population(start);
        return VillagePhaseVPolicy.barracks(p);
    }
    public int desiredGuardCapacity(ChunkPos start) {
        int p=population(start);
        return VillagePhaseVPolicy.guards(p);
    }
    public ProjectType preferredHousing(ChunkPos start) {
        int p=population(start);
        return p>=81?ProjectType.RESIDENTIAL_HALL:p>=41?ProjectType.LARGE_TOWNHOUSE:
                p>=21?ProjectType.TOWNHOUSE:ProjectType.COTTAGE;
    }
    public record HousingUpgrade(long origin, ProjectType existing, ProjectType target) {}
    public static ProjectType nextHousingUpgrade(ProjectType type) {
        return switch(type) {
            case COTTAGE -> ProjectType.TOWNHOUSE;
            case TOWNHOUSE -> ProjectType.LARGE_TOWNHOUSE;
            case LARGE_TOWNHOUSE -> ProjectType.RESIDENTIAL_HALL;
            default -> null;
        };
    }
    /** Advisory only: execution must verify ownership, footprint and resident safety. */
    public java.util.Optional<HousingUpgrade> preferredHousingUpgrade(ChunkPos start) {
        ProjectType preferred=preferredHousing(start);
        int limit=plannedHousingCapacity(preferred);
        return java.util.stream.Stream.concat(
            cottages(start).stream().map(origin -> new HousingUpgrade(origin,ProjectType.COTTAGE,ProjectType.TOWNHOUSE)),
            residences(start).entrySet().stream().map(e -> new HousingUpgrade(e.getKey(),e.getValue(),nextHousingUpgrade(e.getValue()))))
            .filter(u -> u.target()!=null && plannedHousingCapacity(u.target())<=limit)
            .sorted(java.util.Comparator.comparingInt((HousingUpgrade u)->plannedHousingCapacity(u.existing()))
                .thenComparingLong(HousingUpgrade::origin))
            .findFirst();
    }
    public record Renovation(HousingUpgrade upgrade,int step) {}
    public Renovation renovation(ChunkPos start) {
        Settlement s=require(start);
        return s.renovation==null?null:new Renovation(s.renovation,s.renovationStep);
    }
    /** Reserve a registered property only after external site and resident checks. */
    public boolean reserveRenovation(ChunkPos start,HousingUpgrade upgrade) {
        return reserveRenovation(start,upgrade,Map.of());
    }
    public boolean reserveRenovation(ChunkPos start,HousingUpgrade upgrade, Map<java.util.UUID,net.minecraft.core.BlockPos> residents) {
        Settlement s=require(start);
        if(upgrade==null || s.renovation!=null || s.buildType!=null || housingShortage(start)==0
                || nextHousingUpgrade(upgrade.existing())!=upgrade.target())return false;
        boolean owned=upgrade.existing()==ProjectType.COTTAGE?s.cottages.contains(upgrade.origin()):
                s.residences.get(upgrade.origin())==upgrade.existing();
        if(!owned||constructionConflict(start,VillageResidentRelocation.footprint(upgrade)))return false;
        s.renovation=upgrade;s.renovationStep=0;s.renovationSignature=VillageRenovationPlan.signature(upgrade);
        s.renovationStarted=false;s.pendingRenovationStep=-1;s.renovationRosterKnown=true;
        s.renovationResidents.clear();residents.forEach((id,home)->s.renovationResidents.put(id,home.asLong()));
        invalidateSites();setDirty();return true;
    }
    public boolean renovationRosterKnown(ChunkPos start) { return require(start).renovationRosterKnown; }
    public Map<java.util.UUID,Long> renovationResidents(ChunkPos start) { return Map.copyOf(require(start).renovationResidents); }
    public void initializeRenovationRoster(ChunkPos start,Map<java.util.UUID,Long> roster) {
        Settlement s=require(start);
        if(s.renovation!=null&&!s.renovationRosterKnown) {
            s.renovationResidents.putAll(roster);s.renovationRosterKnown=true;setDirty();
        }
    }
    public void addRenovationResident(ChunkPos start,java.util.UUID resident,long originalHome) {
        Settlement s=require(start);
        if(s.renovation!=null&&!s.renovationStarted&&s.renovationResidents.putIfAbsent(resident,originalHome)==null)setDirty();
    }
    public void forgetRenovationResident(ChunkPos start,java.util.UUID resident) {
        if(require(start).renovationResidents.remove(resident)!=null)setDirty();
    }
    public boolean renovationPlanMatches(ChunkPos start) {
        Settlement s=require(start);
        return s.renovation!=null&&s.renovationSignature==VillageRenovationPlan.signature(s.renovation)
            &&s.renovationStep>=0&&s.renovationStep<=VillageRenovationPlan.changes(s.renovation).size()
            &&(s.pendingRenovationStep==-1||s.pendingRenovationStep==s.renovationStep);
    }
    public int pendingRenovationStep(ChunkPos start) { return require(start).pendingRenovationStep; }
    public boolean emergencyBedNeeded(ChunkPos start) { return require(start).emergencyBedNeeded; }
    public void setEmergencyBedNeeded(ChunkPos start,boolean needed) {
        Settlement s=require(start);
        if(s.emergencyBedNeeded!=needed){s.emergencyBedNeeded=needed;setDirty();}
    }
    public boolean renovationStarted(ChunkPos start) { return require(start).renovationStarted; }
    public void markRenovationStarted(ChunkPos start) {
        Settlement s=require(start);
        if(s.renovation!=null&&!s.renovationStarted){s.renovationStarted=true;setDirty();}
    }
    /** Debit and checkpoint in the same SavedData record. Retrying does not debit twice. */
    public boolean beginRenovationStep(ChunkPos start,int expectedStep) {
        Settlement s=require(start);
        if(!renovationPlanMatches(start)||s.renovationStep!=expectedStep
                ||expectedStep>=VillageRenovationPlan.changes(s.renovation).size())return false;
        if(s.pendingRenovationStep==expectedStep)return true;
        if(s.pendingRenovationStep!=-1)return false;
        var cost=VillageRenovationMaterials.placement(VillageRenovationPlan.changes(s.renovation).get(expectedStep));
        if(!consume(start,cost.wood(),cost.stone()))return false;
        s.pendingRenovationStep=expectedStep;s.renovationStarted=true;setDirty();return true;
    }
    /** World mutation and ownership must be verified by the executor before committing. */
    public boolean advanceRenovation(ChunkPos start,int expectedStep) {
        Settlement s=require(start);
        if(!renovationPlanMatches(start)||s.renovationStep!=expectedStep
                ||s.pendingRenovationStep!=expectedStep
                ||expectedStep>=VillageRenovationPlan.changes(s.renovation).size())return false;
        var salvage=VillageRenovationMaterials.salvage(VillageRenovationPlan.changes(s.renovation).get(expectedStep));
        deposit(start,Resource.WOOD,salvage.wood());deposit(start,Resource.STONE,salvage.stone());
        s.renovationStep++;s.pendingRenovationStep=-1;setDirty();return true;
    }
    public boolean cancelUntouchedRenovation(ChunkPos start) {
        Settlement s=require(start);
        if(s.renovation==null||s.renovationStarted||s.renovationStep!=0||s.pendingRenovationStep!=-1)return false;
        s.renovation=null;s.emergencyBedNeeded=false;s.renovationResidents.clear();s.renovationRosterKnown=false;invalidateSites();setDirty();return true;
    }
    /** Called only after the executor verifies the finished replacement and usable beds. */
    public boolean finishRenovation(ChunkPos start) {
        Settlement s=require(start);
        if(!renovationPlanMatches(start)||s.pendingRenovationStep!=-1
                ||s.renovationStep!=VillageRenovationPlan.changes(s.renovation).size())return false;
        HousingUpgrade u=s.renovation;
        s.cottages.remove(Long.valueOf(u.origin()));
        s.residences.put(u.origin(),u.target());
        s.renovation=null;s.renovationStep=0;s.renovationStarted=false;s.emergencyBedNeeded=false;s.pendingRenovationStep=-1;
        s.renovationResidents.clear();s.renovationRosterKnown=false;invalidateSites();setDirty();return true;
    }
    public static int plannedHousingCapacity(ProjectType type) {
        return switch(type) {
            case COTTAGE -> 2;
            case TOWNHOUSE -> 4;
            case LARGE_TOWNHOUSE -> 6;
            case RESIDENTIAL_HALL -> 8;
            default -> 0;
        };
    }
    public Map<Long,ProjectType> residences(ChunkPos start) { return Map.copyOf(require(start).residences); }
    public Map<Long,ProjectType> completedBuildings(ChunkPos start) { return Map.copyOf(require(start).buildings); }
    public List<Long> cottages(ChunkPos start) { return List.copyOf(require(start).cottages); }
    public record ActiveBuild(ProjectType type, long origin, int step) {}
    public ActiveBuild activeBuild(ChunkPos start) {
        Settlement s=require(start);
        return s.buildType==null?null:new ActiveBuild(s.buildType,s.buildOrigin,s.buildStep);
    }
    public boolean beginBuild(ChunkPos start, ProjectType type, long origin) {
        Settlement s=require(start);
        if(s.renovation!=null || s.buildType!=null || s.queue.isEmpty() || s.queue.get(0).type()!=type
                || VillageConstructionTemplates.steps(type).isEmpty()
                || constructionConflict(start,buildBounds(type,origin))
                || !consume(start,type.wood,type.stone)) return false;
        s.buildType=type;s.buildOrigin=origin;s.buildStep=0;invalidateSites();setDirty();return true;
    }
    public void advanceBuild(ChunkPos start) {
        Settlement s=require(start);
        if(s.buildType==null)return;
        s.buildStep++;
        if(s.buildStep>=VillageConstructionTemplates.steps(s.buildType).size()) {
            ProjectType type=s.buildType;
            if(type==ProjectType.COTTAGE && !s.cottages.contains(s.buildOrigin)) s.cottages.add(s.buildOrigin);
            else if(plannedHousingCapacity(type)>2) s.residences.put(s.buildOrigin,type);
            else s.buildings.put(s.buildOrigin,type);
            for(int i=0;i<s.queue.size();i++) {
                Project p=s.queue.get(i);
                if(p.type()!=type)continue;
                s.queue.remove(i);
                if(p.quantity()>1)s.queue.add(i,new Project(type,p.quantity()-1));
                break;
            }
            s.buildType=null;s.buildStep=0;invalidateSites();
        }
        setDirty();
    }
    public Work chooseNextWork(ChunkPos start, boolean danger, boolean lumberjack, boolean miner) {
        if (require(start).buildType != null || require(start).renovation != null) return danger ? Work.IDLE : Work.BUILD;
        var queue = require(start).queue;
        if (queue.isEmpty()) return Work.IDLE;
        Project p = queue.get(0);
        // Gather for one unit at a time, not the whole batch.
        return chooseWork(start, danger, true, p.type().wood, p.type().stone, lumberjack, miner);
    }
    public int stock(ChunkPos start, Resource resource) {
        return require(start).stock[resource.ordinal()];
    }
    /** Returns accepted quantity; callers must account for overflow. */
    public int deposit(ChunkPos start, Resource resource, int amount) {
        if (amount < 0) throw new IllegalArgumentException("negative deposit");
        Settlement s = require(start);
        int i = resource.ordinal();
        int accepted = Math.min(amount, MAX_STOCK - s.stock[i]);
        s.stock[i] += accepted;
        if (accepted > 0) setDirty();
        return accepted;
    }
    /** Atomic debit of the complete construction cost. */
    public boolean consume(ChunkPos start, int wood, int stone) {
        if (wood < 0 || stone < 0) throw new IllegalArgumentException("negative cost");
        Settlement s = require(start);
        int w = Resource.WOOD.ordinal(), r = Resource.STONE.ordinal();
        if (s.stock[w] < wood || s.stock[r] < stone) return false;
        s.stock[w] -= wood;
        s.stock[r] -= stone;
        if (wood > 0 || stone > 0) setDirty();
        return true;
    }
    /** Pure task selection; does not change profession or generate resources. */
    public Work chooseWork(ChunkPos start, boolean danger, boolean hasProject,
                           int woodNeeded, int stoneNeeded, boolean lumberjack, boolean miner) {
        if (danger) return Work.IDLE;
        boolean wood = stock(start, Resource.WOOD) < Math.max(0, woodNeeded);
        boolean stone = stock(start, Resource.STONE) < Math.max(0, stoneNeeded);
        if (wood && !lumberjack) return Work.HARVEST_WOOD;
        if (stone && !miner) return Work.MINE_STONE;
        if (wood || stone) return Work.REQUEST_SUPPLIES;
        return hasProject ? Work.BUILD : Work.IDLE;
    }
    private Settlement require(ChunkPos start) {
        Settlement s = settlements.get(start.toLong());
        if (s == null) throw new IllegalArgumentException("unknown settlement");
        return s;
    }
    private static VillageDevelopmentData load(CompoundTag tag) {
        VillageDevelopmentData data = new VillageDevelopmentData();
        for (Tag raw : tag.getList("Settlements", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Settlement s = new Settlement();
            for (Resource resource : Resource.values())
                s.stock[resource.ordinal()] = Math.max(0, Math.min(MAX_STOCK, entry.getInt(resource.name())));
            s.bootstrapUsed = entry.getBoolean("BootstrapUsed");
            s.emergencyBedNeeded=entry.getBoolean("EmergencyBedNeeded");
            for(Tag rawBuilding:entry.getList("Buildings",Tag.TAG_COMPOUND)) {
                CompoundTag b=(CompoundTag)rawBuilding;try{s.buildings.put(b.getLong("Origin"),ProjectType.valueOf(b.getString("Type")));}catch(IllegalArgumentException ignored){}
            }
            for(Tag rawHome:entry.getList("Residences",Tag.TAG_COMPOUND)) {
                CompoundTag home=(CompoundTag)rawHome;
                try {
                    ProjectType type=ProjectType.valueOf(home.getString("Type"));
                    if(plannedHousingCapacity(type)>2)s.residences.put(home.getLong("Origin"),type);
                } catch(IllegalArgumentException ignored) {}
            }
            for(long origin:entry.getLongArray("Cottages")) if(!s.cottages.contains(origin)) s.cottages.add(origin);
            if(entry.contains("BuildType")) try {
                s.buildType=ProjectType.valueOf(entry.getString("BuildType"));
                s.buildOrigin=entry.getLong("BuildOrigin");
                s.buildStep=entry.getInt("BuildStep");
                if(s.buildStep<0 || s.buildStep>=VillageConstructionTemplates.steps(s.buildType).size()) s.buildType=null;
            } catch(IllegalArgumentException ignored) {s.buildType=null;}
            if(entry.contains("Renovation",Tag.TAG_COMPOUND)) {
                CompoundTag ren=entry.getCompound("Renovation");
                try {
                    ProjectType old=ProjectType.valueOf(ren.getString("Existing"));
                    ProjectType target=ProjectType.valueOf(ren.getString("Target"));
                    long origin=ren.getLong("Origin");
                    if(nextHousingUpgrade(old)==target && (old==ProjectType.COTTAGE?s.cottages.contains(origin):s.residences.get(origin)==old)) {
                        s.renovation=new HousingUpgrade(origin,old,target);
                        s.renovationStep=ren.getInt("Step");
                        s.renovationSignature=ren.contains("Signature")?ren.getInt("Signature"):VillageRenovationPlan.signature(s.renovation);
                        s.pendingRenovationStep=ren.contains("PendingStep")?ren.getInt("PendingStep"):-1;
                        s.renovationStarted=ren.getBoolean("Started")||s.renovationStep>0||s.pendingRenovationStep!=-1;
                        s.renovationRosterKnown=ren.getBoolean("RosterKnown");
                        for(Tag rawResident:ren.getList("Roster",Tag.TAG_COMPOUND)) {
                            CompoundTag resident=(CompoundTag)rawResident;
                            if(resident.hasUUID("Resident")&&resident.contains("Home",Tag.TAG_LONG))
                                s.renovationResidents.putIfAbsent(resident.getUUID("Resident"),resident.getLong("Home"));
                        }
                    }
                } catch(IllegalArgumentException ignored) {}
            }
            s.population = Math.max(0, entry.getInt("Population"));
            s.beds = Math.max(0, entry.getInt("Beds"));
            s.observedAt = entry.contains("ObservedAt") ? entry.getLong("ObservedAt") : -1;
            for (Tag rawProject : entry.getList("Projects", Tag.TAG_COMPOUND)) {
                CompoundTag project = (CompoundTag) rawProject;
                try {
                    Project p = new Project(ProjectType.valueOf(project.getString("Type")), project.getInt("Quantity"));
                    if (s.queue.size() < 16 && s.queue.stream().noneMatch(q -> q.type() == p.type())) s.queue.add(p);
                } catch (IllegalArgumentException ignored) { }
            }
            data.settlements.put(entry.getLong("Start"), s);
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        settlements.forEach((key, s) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Start", key);
            entry.putBoolean("BootstrapUsed", s.bootstrapUsed);
            entry.putBoolean("EmergencyBedNeeded",s.emergencyBedNeeded);
            ListTag homes=new ListTag();
            s.residences.forEach((origin,type)->{
                CompoundTag home=new CompoundTag();
                home.putLong("Origin",origin);home.putString("Type",type.name());homes.add(home);
            });
            entry.put("Residences",homes);
            ListTag buildings=new ListTag();s.buildings.forEach((p,t)->{CompoundTag b=new CompoundTag();b.putLong("Origin",p);b.putString("Type",t.name());buildings.add(b);});entry.put("Buildings",buildings);
            entry.putLongArray("Cottages",s.cottages.stream().mapToLong(Long::longValue).toArray());
            if(s.buildType!=null) {
                entry.putString("BuildType",s.buildType.name());
                entry.putLong("BuildOrigin",s.buildOrigin);
                entry.putInt("BuildStep",s.buildStep);
            }
            if(s.renovation!=null) {
                CompoundTag ren=new CompoundTag();
                ren.putLong("Origin",s.renovation.origin());
                ren.putString("Existing",s.renovation.existing().name());
                ren.putString("Target",s.renovation.target().name());
                ren.putInt("Step",s.renovationStep);
                ren.putInt("Signature",s.renovationSignature);ren.putInt("PendingStep",s.pendingRenovationStep);
                ren.putBoolean("Started",s.renovationStarted);ren.putBoolean("RosterKnown",s.renovationRosterKnown);
                ListTag roster=new ListTag();
                s.renovationResidents.forEach((id,home)->{
                    CompoundTag resident=new CompoundTag();resident.putUUID("Resident",id);resident.putLong("Home",home);roster.add(resident);
                });ren.put("Roster",roster);
                entry.put("Renovation",ren);
            }
            entry.putInt("Population", s.population);
            entry.putInt("Beds", s.beds);
            entry.putLong("ObservedAt", s.observedAt);
            for (Resource resource : Resource.values())
                entry.putInt(resource.name(), s.stock[resource.ordinal()]);
            ListTag projects = new ListTag();
            for (Project p : s.queue) {
                CompoundTag project = new CompoundTag();
                project.putString("Type", p.type().name());
                project.putInt("Quantity", p.quantity());
                projects.add(project);
            }
            entry.put("Projects", projects);
            list.add(entry);
        });
        tag.put("Settlements", list);
        return tag;
    }
}
