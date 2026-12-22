package com.ourmagic.magic.ritual;

import com.ourmagic.OurMagic;
import com.ourmagic.item.RunicChalkItem;
import com.ourmagic.registry.ModItems;
import com.ourmagic.network.ModNetwork;
import com.ourmagic.network.RitualDrawingPacket;
import com.ourmagic.network.RitualMarkingsPacket;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.MoverType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import com.ourmagic.magic.spell.payloads.SummonPayload;
import net.minecraft.core.particles.ParticleTypes;
import com.ourmagic.mana.PlayerMana;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.NonNullList;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import java.util.*;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID)
public final class WorldRituals extends SavedData {
    private static final DustParticleOptions CHALK = new DustParticleOptions(new Vector3f(.86f,.84f,.78f), .65f);
    private static final int MAX_CIRCLES = 128;
    private final Map<BlockPos, Circle> circles = new HashMap<>();
    private final Map<BlockPos, List<ItemStack>> pendingOutputs = new HashMap<>();
    private final Map<UUID, Preview> previews = new HashMap<>();
    private final Map<UUID, Drawing> drawings = new HashMap<>();
    private record Creation(UUID caster, UUID catalyst, RealmWorlds.Profile profile, int cost, long start) {}
    private final Map<BlockPos, Creation> creations=new HashMap<>();
    private final Map<BlockPos, Long> creationGlow=new HashMap<>();
    private final Map<BlockPos, Gateway> gateways = new HashMap<>();
    private static final int GATEWAY_FORMATION_TICKS=80;
    private record Gateway(UUID caster, ResourceKey<Level> destination, BlockPos arrival, long nextCharge,long opensAt) {}

    private record Preview(BlockPos center, RitualDesign design, long expires) {}
    private record Circle(BlockPos center, RitualDesign design, UUID owner, RitualCircleState state, List<OfferingSlot> offerings) {}
    
    private static final class Drawing {
        final BlockPos center;
        final RitualDesign design;
        final InteractionHand hand;
        final List<RitualLayout.Step> steps;
        final ItemStack chalk;
        int index;
        int stalled;
        Drawing(BlockPos center, RitualDesign design, InteractionHand hand, ItemStack chalk, List<RitualLayout.Step> steps) {
            this.center=center; this.design=design; this.hand=hand; this.chalk=chalk; this.steps=steps;
        }
    }

    public static WorldRituals get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(WorldRituals::load, WorldRituals::new, OurMagic.MOD_ID + "_rituals");
    }

    public static boolean confirmOrPreview(ServerLevel level, ServerPlayer player, BlockPos center, RitualDesign design, InteractionHand hand) {
        WorldRituals data=get(level);
        UUID id=player.getUUID();
        if (data.drawings.containsKey(id)) return true;
        Preview previous=data.previews.put(id,new Preview(center,design,level.getGameTime()+200));
        if (previous==null || !previous.center.equals(center) || previous.design!=design || previous.expires<level.getGameTime()) return false;
        data.previews.remove(id);
        if (data.circles.size()+data.drawings.size()>=MAX_CIRCLES ||
                data.circles.values().stream().anyMatch(c->overlap(center,design,c.center,c.design)) ||
                data.drawings.values().stream().anyMatch(c->overlap(center,design,c.center,c.design))) {
            player.displayClientMessage(Component.literal("Ritual overlaps another circle or the dimension limit is reached."),true);
            return true;
        }
        if (!player.mayBuild() || player.isPassenger() || player.getAbilities().flying || player.isFallFlying()) {
            player.displayClientMessage(Component.literal("Stand on the floor to inscribe a ritual."),true);
            return true;
        }
        if (!player.onGround() || Math.abs(player.getY()-center.getY()) > .15) {
            player.displayClientMessage(Component.literal("Stand on the ritual floor before confirming."),true);
            return true;
        }
        List<RitualLayout.Step> steps=path(design.layout());
        data.drawings.put(id,new Drawing(center,design,hand,player.getItemInHand(hand),steps));
        visual(level,player,true);
        player.displayClientMessage(Component.literal("Inscribing "+design.label+" — sneak to cancel."),true);
        return true;
    }

    private static boolean overlap(BlockPos a,RitualDesign ad,BlockPos b,RitualDesign bd) {
        long x=(long)a.getX()-b.getX(),z=(long)a.getZ()-b.getZ(),r=ad.radius+bd.radius+1;
        return a.getY()==b.getY() && x*x+z*z<=r*r;
    }

    private static List<RitualLayout.Step> path(RitualLayout layout) {
        return layout.path();
    }

    private static BlockPos at(BlockPos center,RitualLayout.Step step) {
        return BlockPos.containing(center.getX()+.5+step.x(),center.getY(),center.getZ()+.5+step.z());
    }
    private static boolean dry(ServerLevel level,BlockPos pos) {
        return level.getFluidState(pos).isEmpty() && level.getFluidState(pos.below()).isEmpty()
                && level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP) && !level.isRainingAt(pos);
    }
    private static void mark(ServerLevel level,BlockPos center,RitualLayout.Step step) {
        level.sendParticles(CHALK,center.getX()+.5+step.x(),center.getY()+.035,center.getZ()+.5+step.z(),1,0,0,0,0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        get(level).advance(level);
    }
    private void advance(ServerLevel level) {
        long time=level.getGameTime();
        previews.values().removeIf(p->p.expires<time);
        Iterator<Map.Entry<UUID,Drawing>> iter=drawings.entrySet().iterator();
        while(iter.hasNext()) {
            var entry=iter.next(); Drawing d=entry.getValue();
            ServerPlayer player=level.getServer().getPlayerList().getPlayer(entry.getKey());
            if(player==null || player.level()!=level || !player.isAlive() || player.isShiftKeyDown() ||
                    player.isPassenger() || player.getAbilities().flying || player.isFallFlying() || player.hurtTime>0 || player.getItemInHand(d.hand)!=d.chalk || !d.chalk.is(ModItems.RUNIC_CHALK.get()) ||
                    RunicChalkItem.selected(d.chalk)!=d.design || player.distanceToSqr(d.center.getX()+.5,d.center.getY(),d.center.getZ()+.5)>225) {
                if(player!=null && player.level()==level) visual(level,player,false);
                iter.remove(); continue;
            }
            if(time%10==0) visual(level,player,true);
            RitualLayout.Step step=d.steps.get(d.index); BlockPos pos=at(d.center,step);
            if(!level.hasChunkAt(pos) || !dry(level,pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
                player.displayClientMessage(Component.literal("Inscription interrupted: floor no longer clear and dry."),true);
                visual(level,player,false); iter.remove(); continue;
            }
            double tx=d.center.getX()+.5+step.x(), tz=d.center.getZ()+.5+step.z();
            double dx=tx-player.getX(), dz=tz-player.getZ(), distance=Math.hypot(dx,dz);
            if(Math.abs(player.getY()-d.center.getY())>.25 || !level.hasChunkAt(player.blockPosition()) || !dry(level,player.blockPosition())) {
                visual(level,player,false); iter.remove(); continue;
            }
            if(distance>.035) {
                double amount=Math.min(.12,distance);
                float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
                Vec3 before=player.position();
                player.move(MoverType.SELF,new Vec3(dx/distance*amount,0,dz/distance*amount));
                if(player.position().distanceToSqr(before)<.0001) d.stalled++; else d.stalled=0;
                if(d.stalled>20) { visual(level,player,false); iter.remove(); continue; }
                player.setDeltaMovement(Vec3.ZERO);
                // The independent overhead camera no longer inherits player view bob.
                // Keep the local player's authoritative position current every tick.
                player.setYHeadRot(yaw);
                player.connection.teleport(player.getX(),player.getY(),player.getZ(),yaw,48f);
                if(distance>amount+.035) continue;
            }
            if(step.mark() && d.index%4==0) mark(level,d.center,step);
            d.index++;

            if(d.index==d.steps.size()) {
                if(!player.getAbilities().instabuild) d.chalk.shrink(1);
                circles.put(d.center,new Circle(d.center,d.design,player.getUUID(),d.design.initialState().finishDrawing(),newSlots(d.design.slots)));
                setDirty(); visual(level,player,false); iter.remove();
                player.displayClientMessage(Component.literal(d.design.label+" circle inscribed."),true);
            }
        }
        advanceGateways(level,time);
        if(time%4==0) {
            deliverOutputs(level);
            syncMarkings(level);
        }
        if(time%20!=0) return;
        Iterator<Circle> existing=circles.values().iterator();
        while(existing.hasNext()) {
            Circle c=existing.next();
            if(!level.hasChunkAt(c.center)) continue;
            List<RitualLayout.Step> steps=path(c.design.layout());
            boolean ruined=false;
            for(RitualLayout.Step s:steps) if(s.mark()) {
                BlockPos pos=at(c.center,s);
                if(level.hasChunkAt(pos) && !dry(level,pos)) { ruined=true; break; }
            }
            if(ruined && !gateways.containsKey(c.center) && !creations.containsKey(c.center) && releaseOfferings(level,c)) { existing.remove(); setDirty(); }
        }
    }

    /**
     * Empty means no ritual was targeted; false means a ritual was targeted but rejected.
     * Called before ordinary spell casting, so mana is charged exactly once.
     */
    private static Circle aimedCircle(ServerLevel level,ServerPlayer player,boolean anywhere){
        Vec3 eye=player.getEyePosition();
        BlockHitResult hit=level.clip(new ClipContext(eye,eye.add(player.getLookAngle().scale(8)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        if(hit.getType()!=HitResult.Type.BLOCK||hit.getDirection()!=Direction.UP)return null;
        BlockPos aimed=hit.getBlockPos().above();
        WorldRituals data=get(level);
        Circle exact=data.circles.get(aimed);
        if(exact!=null||!anywhere)return exact;
        return data.circles.values().stream().filter(c->c.center.getY()==aimed.getY()&&c.center.distSqr(aimed)<=c.design.radius*c.design.radius).findFirst().orElse(null);
    }

    public static Optional<Boolean> tryUniversal(ServerLevel level,ServerPlayer player,int baseMana){
        Circle c=aimedCircle(level,player,true);
        if(c==null)return rejected(player,"Aim at a completed ritual circle.");
        return switch(c.design){
            case TRANSMUTATION -> tryTransmuteCircle(level,player,baseMana,c);
            case SUMMONING -> tryOtherCircle(level,player,"summon_random@point",baseMana,c);
            case LOCATION_PORTAL, REALM_GATEWAY -> tryOtherCircle(level,player,"warp@target",baseMana,c);
            case REALM_CREATION -> tryOtherCircle(level,player,"realm_creation@point",baseMana,c);
        };
    }

    private static int ritualSurcharge(Circle c){
        return switch(c.design){
            case TRANSMUTATION -> TransmutationValues.plan(c.offerings).map(TransmutationValues.Exchange::extraMana).orElse(-1);
            case SUMMONING -> 10;
            case LOCATION_PORTAL -> 15;
            case REALM_GATEWAY -> 60;
            case REALM_CREATION -> 150;
        };
    }

    public static Optional<Boolean> tryTransmute(ServerLevel level,ServerPlayer player,int baseMana) {
        Circle c=aimedCircle(level,player,false);
        if(c==null)return Optional.empty();
        return tryTransmuteCircle(level,player,baseMana,c);
    }
    private static Optional<Boolean> tryTransmuteCircle(ServerLevel level,ServerPlayer player,int baseMana,Circle c){
        WorldRituals data=get(level);
        if(c.design!=RitualDesign.TRANSMUTATION) return rejected(player,"This is not a transmutation circle.");
        if(!c.owner.equals(player.getUUID()) || !player.mayBuild()) return rejected(player,"Only the owner may activate this circle.");
        if(c.state.state()!=RitualCircleState.State.DORMANT) return rejected(player,"Circle is not ready.");
        for(RitualLayout.Step step:path(c.design.layout())) {
            if(!step.mark()) continue;
            BlockPos pos=at(c.center,step);
            if(!level.hasChunkAt(pos) || !dry(level,pos) || !level.getBlockState(pos).isAir()
                    || !level.mayInteract(player,pos.below())
                    || com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(level,pos))
                return rejected(player,"Circle must be dry, intact and unprotected by anti-magic.");
        }
        if(!level.getBlockState(c.center).isAir()) return rejected(player,"Clear the output center.");
        var plan=TransmutationValues.plan(c.offerings);
        if(plan.isEmpty()) return rejected(player,"Slot 1: one plain output sample. Other slots: enough plain materials for at least one output. Fractional value is discarded.");
        var exchange=plan.get();
        int cost=Math.max(1,baseMana)+ritualSurcharge(c);
        PlayerMana mana=PlayerMana.get(player);
        // Once committed, the ritual consumes all inputs, even when underfunded.
        if(data.pendingOutputs.containsKey(c.center)) return rejected(player,"Previous output is still materializing.");
        int manaDraw=0,lifeDraw=0,paid=cost;
        if(!player.getAbilities().instabuild) {
            manaDraw=Math.min(cost,Math.max(0,mana.mana()));
            // Match Creation health fallback: 1 health point provides 2 MP.
            // Never reduce the caster below one health point (half a heart).
            int lifeCapacity=(int)Math.floor(Math.max(0f,player.getHealth()-1f)*2f);
            lifeDraw=Math.min(cost-manaDraw,lifeCapacity);
            paid=manaDraw+lifeDraw;
        }
        int produced=exchange.fundedCount(Math.max(0,paid-Math.max(1,baseMana)));
        var outputs=exchange.outputs(produced);
        if(!outputs.isEmpty()) data.pendingOutputs.put(c.center,new ArrayList<>(outputs));
        if(!player.getAbilities().instabuild) {
            mana.spend(manaDraw);
            if(lifeDraw>0) player.setHealth(Math.max(1f,player.getHealth()-lifeDraw*.5f));
        }
        for(int i=1;i<c.offerings.size();i++) c.offerings.get(i).clear();
        RitualCircleState next=c.state.activate().complete();
        data.circles.put(c.center,new Circle(c.center,c.design,c.owner,next,c.offerings));
        data.setDirty();
        ModNetwork.syncMana(player,mana);
        data.syncMarkings(level);
        // Cosmetic effects follow the committed exchange.
        try {
            var points=c.design.layout().offerings();
            for(int i=1;i<points.size();i++) {
                var point=points.get(i);
                for(int frame=0;frame<12;frame++) {
                    double t=frame/11.0;
                    level.sendParticles(ParticleTypes.ENCHANT,c.center.getX()+.5+point.x()*(1-t),
                            c.center.getY()+.2+Math.sin(t*Math.PI)*.6,c.center.getZ()+.5+point.z()*(1-t),1,0,0,0,0);
                }
            }
            level.sendParticles(ParticleTypes.END_ROD,c.center.getX()+.5,c.center.getY()+.45,c.center.getZ()+.5,24,.25,.25,.25,.04);
            if(lifeDraw>0) {
                Vec3 from=player.position().add(0,1,0),to=Vec3.atCenterOf(c.center);
                for(int i=0;i<=16;i++){
                    Vec3 p=from.lerp(to,i/16.0);
                    level.sendParticles(ParticleTypes.SOUL,p.x,p.y,p.z,1,0,0,0,0);
                }
            }
            if(produced<exchange.count()) level.sendParticles(ParticleTypes.SMOKE,c.center.getX()+.5,c.center.getY()+.6,c.center.getZ()+.5,64,.6,.8,.6,.04);
        } catch(RuntimeException e) { OurMagic.LOGGER.warn("Ritual visual failed after exchange",e); }
        player.displayClientMessage(Component.literal("Transmutation: "+produced+"/"+exchange.count()+" item(s); "+manaDraw+" MP, "+(lifeDraw*.5f)+" HP"+(produced<exchange.count()?"; excess dissipated.":".")),true);
        return Optional.of(true);
    }
    /** Staff offhand exception is limited to casting at a realm gateway, never ordinary Warp. */
    public static boolean aimsAtRealmGateway(ServerLevel level,ServerPlayer player){
        Circle c=aimedCircle(level,player,true);
        return c!=null&&c.design==RitualDesign.REALM_GATEWAY;
    }

    public static Optional<Boolean> tryOtherRitual(ServerLevel level,ServerPlayer player,String spell,int baseMana) {
        boolean creation=spell.equals("realm_creation@point");
        boolean summon=spell.equals("summon_undead@point") || spell.equals("summon_beast@point") || spell.equals("summon_guardian@point") || spell.equals("summon_random@point");
        boolean sustained=spell.equals("warp@target");
        boolean portal=spell.equals("warp@self")||sustained;
        if(!creation && !summon && !portal) return Optional.empty();
        Vec3 eye=player.getEyePosition();
        BlockHitResult hit=level.clip(new ClipContext(eye,eye.add(player.getLookAngle().scale(8)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        if(hit.getType()!=HitResult.Type.BLOCK || hit.getDirection()!=Direction.UP) return Optional.empty();
        WorldRituals data=get(level); Circle c=data.circles.get(hit.getBlockPos().above());
        if(creation){
            BlockPos aimed=hit.getBlockPos().above();
            c=data.circles.values().stream().filter(circle->circle.design==RitualDesign.REALM_CREATION && circle.center.getY()==aimed.getY() && circle.center.distSqr(aimed)<=circle.design.radius*circle.design.radius).findFirst().orElse(null);
        }
        if(c==null) return creation?rejected(player,"Aim at a Realm Creation circle."):Optional.empty();
        return tryOtherCircle(level,player,spell,baseMana,c);
    }
    private static Optional<Boolean> tryOtherCircle(ServerLevel level,ServerPlayer player,String spell,int baseMana,Circle c){
        WorldRituals data=get(level);
        boolean creation=spell.equals("realm_creation@point");
        boolean summon=spell.startsWith("summon_");
        boolean sustained=spell.equals("warp@target");
        boolean portal=spell.equals("warp@self")||sustained;
        if(creation && c.design!=RitualDesign.REALM_CREATION || summon && c.design!=RitualDesign.SUMMONING || portal && c.design!=RitualDesign.LOCATION_PORTAL && c.design!=RitualDesign.REALM_GATEWAY)
            return rejected(player,"Wrong ritual design for this spell.");
        if(!c.owner.equals(player.getUUID()) || !player.mayBuild() || c.state.state()!=RitualCircleState.State.DORMANT || data.gateways.containsKey(c.center))
            return rejected(player,"Only the owner may activate a dormant ritual.");
        for(RitualLayout.Step step:path(c.design.layout())) {
            if(!step.mark()) continue;
            BlockPos pos=at(c.center,step);
            if(!level.hasChunkAt(pos)||!dry(level,pos)||!level.getBlockState(pos).isAir()||!level.mayInteract(player,pos.below())
                    ||com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(level,pos))
                return rejected(player,"Circle must be intact, dry and outside anti-magic.");
        }
        if(!level.getBlockState(c.center).isAir() || !level.getBlockState(c.center.above()).isAir() || !dry(level,c.center))
            return rejected(player,"Clear the center.");
        int cost=Math.max(1,baseMana)+ritualSurcharge(c);
        PlayerMana mana=PlayerMana.get(player);
        boolean realmRitual=creation||c.design==RitualDesign.REALM_GATEWAY;
        int manaDraw=player.getAbilities().instabuild?0:Math.min(cost,Math.max(0,mana.mana()));
        int lifeDraw=player.getAbilities().instabuild?0:cost-manaDraw;
        if(!player.getAbilities().instabuild && (lifeDraw>0&&(!realmRitual||lifeDraw>lifeCapacity(player))))
            return rejected(player,realmRitual?"Ritual requires "+cost+" MP equivalent; mana and life can provide "+(manaDraw+lifeCapacity(player))+" without falling below half a heart.":"Ritual requires "+cost+" MP.");
        if(creation){
            if(!plain(c.offerings.get(0).portion(2),Items.NETHER_STAR,1)||!plain(c.offerings.get(4).portion(2),Items.AMETHYST_SHARD,1))
                return rejected(player,"Realm Creation requires the star in position 1 and amethyst in position 5.");
            RealmProfile profile;
            try{profile=RealmProfile.fromOfferings(c.offerings);}
            catch(IllegalArgumentException invalid){return rejected(player,invalid.getMessage());}
            var eyes=level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(c.center).inflate(.35),
                e->e.isAlive()&&e.getItem().is(Items.ENDER_EYE)&&!e.getItem().isEmpty());
            if(eyes.isEmpty())return rejected(player,"Throw an Eye of Ender into the center.");
            ServerLevel created;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL,c.center.getX()+.5,c.center.getY()+1,c.center.getZ()+.5,180,2,1.5,2,.25);
            try{created=RealmCreation.create(level,profile);}
            catch(RuntimeException failure){OurMagic.LOGGER.error("Realm creation failed",failure);return rejected(player,"Realm creation failed; offerings retained.");}
            if(created==null||level.getServer().getLevel(created.dimension())!=created)
                return rejected(player,"Realm registration failed; offerings retained.");
            var offeredEye=eyes.get(0);offeredEye.getItem().shrink(1);if(offeredEye.getItem().isEmpty())offeredEye.discard();
            for(int n=0;n<120;n++){
                double angle=n*Math.PI*2/120;
                level.sendParticles(new DustParticleOptions(new Vector3f(.1f,1f,.2f),1.5f),c.center.getX()+.5+Math.cos(angle)*c.design.radius,c.center.getY()+.15,c.center.getZ()+.5+Math.sin(angle)*c.design.radius,1,0,0,0,0);
            }
            com.ourmagic.magic.GrimoireRealms.recordPortal(player,created.dimension().location(),created.getSharedSpawnPos(),true);
            com.ourmagic.magic.RealmAddressPaper.give(player,created.dimension().location());
            player.sendSystemMessage(Component.literal("Realm created: "+created.dimension().location()));
            player.sendSystemMessage(Component.literal("Realm properties: "+profile.description()));
        } else if(summon) {
            ItemStack essence=c.offerings.get(0).portion(2);
            EntityType<? extends Mob> type=null;
            SummonPayload.Variant variant=SummonPayload.Variant.RANDOM;
            if(plain(essence,Items.BONE,1) && (spell.equals("summon_undead@point")||spell.equals("summon_random@point"))) {type=EntityType.SKELETON;variant=SummonPayload.Variant.UNDEAD;}
            if(plain(essence,Items.ROTTEN_FLESH,1) && (spell.equals("summon_undead@point")||spell.equals("summon_random@point"))) {type=EntityType.ZOMBIE;variant=SummonPayload.Variant.UNDEAD;}
            if(plain(essence,Items.LEATHER,1) && (spell.equals("summon_beast@point")||spell.equals("summon_random@point"))) {type=EntityType.WOLF;variant=SummonPayload.Variant.BEAST;}
            if(plain(essence,Items.IRON_BLOCK,1) && (spell.equals("summon_guardian@point")||spell.equals("summon_random@point"))) {type=EntityType.IRON_GOLEM;variant=SummonPayload.Variant.GUARDIAN;}
            if(type==null || !plain(c.offerings.get(1).portion(2),Items.AMETHYST_SHARD,1) || !plain(c.offerings.get(2).portion(2),Items.GLOWSTONE_DUST,1) || !plain(c.offerings.get(3).portion(2),Items.PAPER,1))
                return rejected(player,"Summon: north essence, east amethyst, south glowstone, west paper (one each).");
            if(!SummonPayload.ritualSummon(level,player,type,Vec3.atBottomCenterOf(c.center),variant))
                return rejected(player,"Summon could not materialize; offerings retained.");
        } else {
            ServerLevel destination=level; BlockPos arrival=null;
            ResourceLocation addressId=com.ourmagic.magic.RealmAddressPaper.heldAddress(c.offerings.get(0).portion(2));
            ResourceKey<Level> address=addressId==null?null:ResourceKey.create(Registries.DIMENSION,addressId);
            if(c.design==RitualDesign.LOCATION_PORTAL) {
                ItemStack compass=c.offerings.get(0).portion(2);
                CompoundTag tag=compass.getTag();
                String selected=com.ourmagic.magic.GrimoireRealms.selected(com.ourmagic.magic.GrimoireKnowledge.researchBook(player));
                if(!plain(c.offerings.get(1).portion(2),Items.ENDER_PEARL,1)||!plain(c.offerings.get(2).portion(2),Items.AMETHYST_SHARD,1)||!emptyAfter(c,3))
                    return rejected(player,"Location portal requires pearl and amethyst; other slots empty.");
                if(!selected.isEmpty()){
                    var target=com.ourmagic.magic.GrimoireRealms.parsePortal(selected);
                    if(target==null||!target.dimension().equals(level.dimension().location()))
                        return rejected(player,"Select a valid location portal in this dimension.");
                    // Saved location addresses still require a nearby intact lodestone.
                    if(!compass.isEmpty())return rejected(player,"Remove the compass to use the selected Grimoire address.");
                    BlockPos anchor=target.position();
                    if(!level.isInWorldBounds(anchor)||!level.getWorldBorder().isWithinBounds(anchor)||!level.hasChunkAt(anchor))
                        return rejected(player,"Saved destination is outside the loaded world.");
                    boolean lodestone=false;
                    for(Direction dir:Direction.Plane.HORIZONTAL){
                        BlockPos adjacent=anchor.relative(dir);
                        if(level.hasChunkAt(adjacent)&&level.getBlockState(adjacent).is(net.minecraft.world.level.block.Blocks.LODESTONE))lodestone=true;
                    }
                    if(!lodestone)return rejected(player,"Saved destination lodestone is missing.");
                    if(safeArrival(level,player,anchor))arrival=anchor;
                }else{
                    if(!compass.is(Items.COMPASS)||compass.getCount()!=1||tag==null||!tag.contains("LodestonePos",10)
                            ||!tag.getString("LodestoneDimension").equals(level.dimension().location().toString()))
                        return rejected(player,"Use a lodestone compass or a selected Grimoire portal address.");
                    BlockPos target=net.minecraft.nbt.NbtUtils.readBlockPos(tag.getCompound("LodestonePos"));
                    if(!level.hasChunkAt(target)||!level.getBlockState(target).is(net.minecraft.world.level.block.Blocks.LODESTONE))
                        return rejected(player,"Destination lodestone must be loaded and intact.");
                    for(Direction dir:Direction.Plane.HORIZONTAL){
                        BlockPos candidate=target.relative(dir);
                        if(safeArrival(level,player,candidate)){arrival=candidate;break;}
                    }
                }
            } else if(address!=null) {
                if(!plain(c.offerings.get(1).portion(2),Items.DIAMOND,1)
                        ||!plain(c.offerings.get(2).portion(2),Items.AMETHYST_SHARD,1)||!emptyAfter(c,3))
                    return rejected(player,"Address gateway: address paper, diamond, amethyst shard.");
                destination=level.getServer().getLevel(address);
                if(destination==null)return rejected(player,"Unknown or unavailable realm address.");
                if(destination==level)return rejected(player,"You are already in that realm.");
                arrival=realmSpawn(destination,player);
            } else {
                if(!plain(c.offerings.get(0).portion(2),Items.ENDER_EYE,1)||!plain(c.offerings.get(1).portion(2),Items.DIAMOND,1)
                        ||!plain(c.offerings.get(2).portion(2),Items.AMETHYST_SHARD,1)||!emptyAfter(c,3))
                    return rejected(player,"Realm: north eye of ender, next diamond, next amethyst; other slots empty.");
                ResourceKey<Level> realm=ResourceKey.create(Registries.DIMENSION,new ResourceLocation(OurMagic.MOD_ID,"arcane_realm"));
                String selected=com.ourmagic.magic.GrimoireRealms.selected(com.ourmagic.magic.GrimoireKnowledge.researchBook(player));
                // A physical address in the offhand overrides a selected Grimoire destination.
                ItemStack addressPaper=player.getOffhandItem();
                if(com.ourmagic.magic.RealmAddressPaper.isAddressPaper(addressPaper)){
                    var paperAddress=com.ourmagic.magic.RealmAddressPaper.address(addressPaper);
                    if(paperAddress==null)return rejected(player,"Invalid realm address paper.");
                    selected=paperAddress.toString();
                }else if(addressPaper.is(Items.PAPER)&&addressPaper.hasCustomHoverName()){
                    // Also accept older papers named with an exact realm address.
                    var legacy=ResourceLocation.tryParse(addressPaper.getHoverName().getString());
                    if(com.ourmagic.magic.RealmAddressPaper.allowed(legacy))selected=legacy.toString();
                    else return rejected(player,"Paper must contain a valid realm address.");
                }
                ResourceKey<Level> target=level.dimension().equals(realm)||RealmCreation.isRealm(level.dimension().location())?Level.OVERWORLD:realm;
                if(!selected.isEmpty()){
                    var id=ResourceLocation.tryParse(selected);
                    if(id==null)return rejected(player,"Select a valid realm address.");
                    target=ResourceKey.create(Registries.DIMENSION,id);
                    // Restrict gateways to OurMagic realms and the original return dimension.
                    if(!target.equals(realm)&&!target.equals(Level.OVERWORLD)&&!RealmCreation.isRealm(id))
                        return rejected(player,"This realm is not supported by the current gateway system.");
                }
                destination=level.getServer().getLevel(target);
                if(destination==null) return rejected(player,"Arcane realm not available in this world.");
                BlockPos spawn=destination.getSharedSpawnPos();
                if(sustained&&data.gateways.values().stream().anyMatch(p->p.caster.equals(player.getUUID())))
                    return rejected(player,"You already sustain a ritual portal.");
                // Do not overwrite the overworld or create a deck at the source of a self-loop.
                if(destination==level)return rejected(player,"Select a different realm.");
                try{
                    arrival=RealmLanding.prepare(destination,player,spawn);
                }catch(RuntimeException failure){
                    OurMagic.LOGGER.error("Realm landing preparation failed",failure);
                    return rejected(player,"Could not prepare the destination landing; offerings retained.");
                }

            }
            if(arrival==null) return rejected(player,"No safe arrival point; offerings retained.");
            if(com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(destination,arrival)) return rejected(player,"Destination suppresses magic.");
            if(sustained) {
                if(data.gateways.values().stream().anyMatch(p->p.caster.equals(player.getUUID())))
                    return rejected(player,"You already sustain a ritual portal.");
                if(destination==level && arrival.distSqr(c.center)<(c.design.radius+2)*(c.design.radius+2))
                    return rejected(player,"Destination is too close to this circle.");
                payRitualEnergy(level,player,mana,c.center,manaDraw,lifeDraw);
                for(int i=0;i<c.offerings.size();i++) if(!(c.design==RitualDesign.LOCATION_PORTAL&&i==0)) c.offerings.get(i).clear();
                data.gateways.put(c.center,new Gateway(player.getUUID(),destination.dimension(),arrival,level.getGameTime()+GATEWAY_FORMATION_TICKS+20,level.getGameTime()+GATEWAY_FORMATION_TICKS));
                data.circles.put(c.center,new Circle(c.center,c.design,c.owner,c.state.activate(),c.offerings));
                data.setDirty(); ModNetwork.syncMana(player,mana); data.syncMarkings(level);
                com.ourmagic.magic.GrimoireRealms.recordPortal(player,destination.dimension().location(),arrival,c.design==RitualDesign.REALM_GATEWAY);
                level.playSound(null,c.center,net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,net.minecraft.sounds.SoundSource.BLOCKS,.8f,.65f);
                player.displayClientMessage(Component.literal("Drawing magic into the gateway... "+manaDraw+" MP"+(lifeDraw>0?", "+(lifeDraw*.5f)+" HP":"")),true);
                return Optional.of(true);
            }
            player.teleportTo(destination,arrival.getX()+.5,arrival.getY(),arrival.getZ()+.5,player.getYRot(),player.getXRot());
            if(player.level()!=destination || player.distanceToSqr(arrival.getX()+.5,arrival.getY(),arrival.getZ()+.5)>1)
                return rejected(player,"Teleport did not complete; offerings retained.");
            com.ourmagic.magic.GrimoireRealms.recordPortal(player,destination.dimension().location(),arrival,c.design==RitualDesign.REALM_GATEWAY);
        }
        payRitualEnergy(level,player,mana,c.center,manaDraw,lifeDraw);
        for(int i=0;i<c.offerings.size();i++) if(!(c.design==RitualDesign.LOCATION_PORTAL&&i==0)) c.offerings.get(i).clear();
        RitualCircleState next=c.state.activate().complete();
        if(next.state()==RitualCircleState.State.CONSUMED){
            List<ItemStack> retained=new ArrayList<>();
            for(OfferingSlot slot:c.offerings)if(!slot.isEmpty())retained.add(slot.portion(64));
            if(!retained.isEmpty())data.pendingOutputs.computeIfAbsent(c.center,k->new ArrayList<>()).addAll(retained);
            data.circles.remove(c.center);
        }
        else data.circles.put(c.center,new Circle(c.center,c.design,c.owner,next,c.offerings));
        data.setDirty(); ModNetwork.syncMana(player,mana); data.syncMarkings(level);
        level.sendParticles(ParticleTypes.PORTAL,c.center.getX()+.5,c.center.getY()+.6,c.center.getZ()+.5,48,.7,.5,.7,.06);
        player.displayClientMessage(Component.literal(c.design.label+" complete. "+manaDraw+" MP"+(lifeDraw>0?", "+(lifeDraw*.5f)+" HP":"")+"."),true);
        return Optional.of(true);
    }
    private static int lifeCapacity(ServerPlayer player){
        return (int)Math.floor(Math.max(0f,player.getHealth()-1f)*2f);
    }
    /** Payment follows validation and successful destination preparation. One HP supplies two MP. */
    private static void payRitualEnergy(ServerLevel level,ServerPlayer player,PlayerMana mana,BlockPos center,int manaDraw,int lifeDraw){
        if(player.getAbilities().instabuild)return;
        if(manaDraw>0)mana.spend(manaDraw);
        if(lifeDraw>0){
            player.setHealth(Math.max(1f,player.getHealth()-lifeDraw*.5f));
            Vec3 from=player.position().add(0,1,0),to=Vec3.atCenterOf(center);
            for(int n=0;n<=16;n++){
                Vec3 point=from.lerp(to,n/16.0);
                level.sendParticles(ParticleTypes.SOUL,point.x,point.y,point.z,1,0,0,0,0);
            }
        }
    }

    private void advanceGateways(ServerLevel level,long time) {
        for(BlockPos center:new ArrayList<>(gateways.keySet())) {
            Gateway gate=gateways.get(center);
            Circle circle=circles.get(center);
            ServerPlayer caster=level.getServer().getPlayerList().getPlayer(gate.caster);
            ServerLevel destination=level.getServer().getLevel(gate.destination);
            if(circle==null || caster==null || !caster.isAlive() || caster.level()!=level || destination==null
                    || !level.hasChunkAt(center) || !dry(level,center)
                    || !level.getBlockState(center).isAir() || !level.getBlockState(center.above()).isAir()
                    || com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(level,center)) {
                closeGateway(level,center,caster);continue;
            }
            if(time>=gate.nextCharge) {
                PlayerMana mana=PlayerMana.get(caster);
                if(!caster.getAbilities().instabuild){
                    if(mana.mana()>0)mana.spend(1);
                    else if(circle.design==RitualDesign.REALM_GATEWAY&&lifeCapacity(caster)>=1){
                        payRitualEnergy(level,caster,mana,center,0,1);
                        caster.displayClientMessage(Component.literal("Gateway drawing life: 0.5 HP/s"),true);
                    }else {closeGateway(level,center,caster);continue;}
                }
                ModNetwork.syncMana(caster,mana);
                gateways.put(center,new Gateway(gate.caster,gate.destination,gate.arrival,time+20,gate.opensAt));
                boolean intact=true;
                for(RitualLayout.Step step:path(circle.design.layout())) if(step.mark()) {
                    BlockPos pos=at(center,step);
                    if(!level.hasChunkAt(pos)||!dry(level,pos)||!level.getBlockState(pos).isAir()
                            ||com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(level,pos)){intact=false;break;}
                }
                if(!intact){closeGateway(level,center,caster);continue;}
            }
            if(time<gate.opensAt){
                drawGatewayFormation(level,center,circle,time,gate.opensAt);
                continue; // No entity can enter until the aperture is fully formed.
            }
            if(time==gate.opensAt){
                level.sendParticles(ParticleTypes.FLASH,center.getX()+.5,center.getY()+.4,center.getZ()+.5,1,0,0,0,0);
                level.playSound(null,center,net.minecraft.sounds.SoundEvents.END_PORTAL_SPAWN,net.minecraft.sounds.SoundSource.BLOCKS,.65f,1.25f);
                caster.displayClientMessage(Component.literal("Portal open — 1 MP/s. Enter last to close it."),true);
            }
            drawOpenGateway(level,center,circle,time);
            // The central aperture is deliberately smaller than the outer inscription.
            var box=new net.minecraft.world.phys.AABB(center).inflate(1.05,0,1.05).expandTowards(0,1.5,0);
            var travelers=level.getEntities((net.minecraft.world.entity.Entity)null,box,
                    entity->entity.isAlive()&&!entity.isSpectator()&&!entity.isPassenger()&&!entity.isVehicle()
                            &&Math.pow(entity.getX()-center.getX()-.5,2)+Math.pow(entity.getZ()-center.getZ()-.5,2)<=1.35*1.35
                            &&entity.getY()>=center.getY()-.15&&entity.getY()<=center.getY()+1.6);
            // Move the caster last when multiple travelers enter on the same tick.
            travelers.sort(java.util.Comparator.comparing(entity->entity.getUUID().equals(gate.caster)));
            for(var entity:travelers){
                if(entity.level()!=level||!entity.isAlive())continue;
                if(circle.design==RitualDesign.REALM_GATEWAY)RealmLanding.loadArea(destination,gate.arrival);
                BlockPos arrival=findGatewayArrival(destination,caster,entity,gate.arrival,circle.design==RitualDesign.REALM_GATEWAY);
                if(arrival==null){if(entity instanceof ServerPlayer p&&time%20==0)p.displayClientMessage(Component.literal("Gateway destination is obstructed; no safe arrival."),true);continue;}
                double x=arrival.getX()+.5,y=arrival.getY(),z=arrival.getZ()+.5;
                boolean moved;
                if(entity instanceof ServerPlayer player){
                    player.teleportTo(destination,x,y,z,player.getYRot(),player.getXRot());
                    moved=player.level()==destination&&player.distanceToSqr(x,y,z)<1;
                    if(moved){player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;}
                    else if(time%20==0)player.displayClientMessage(Component.literal("Portal travel was cancelled by the server."),true);
                }else if(destination==level){
                    entity.teleportTo(x,y,z);
                    moved=entity.distanceToSqr(x,y,z)<1;
                }else{
                    // Forge teleporter preserves entity NBT (including villager professions and trades).
                    var result=entity.changeDimension(destination,new net.minecraftforge.common.util.ITeleporter(){
                        @Override public net.minecraft.world.level.portal.PortalInfo getPortalInfo(net.minecraft.world.entity.Entity e,ServerLevel dest,
                                java.util.function.Function<ServerLevel,net.minecraft.world.level.portal.PortalInfo> fallback){
                            return new net.minecraft.world.level.portal.PortalInfo(new Vec3(x,y,z),Vec3.ZERO,e.getYRot(),e.getXRot());
                        }
                    });
                    moved=result!=null&&result.level()==destination;
                }
                if(moved)destination.sendParticles(ParticleTypes.PORTAL,x,y+.7,z,24,.4,.6,.4,.08);
                if(moved&&entity.getUUID().equals(gate.caster)){closeGateway(level,center,caster);break;}
            }
        }
    }

    private static final DustParticleOptions GATE_VIOLET=new DustParticleOptions(new Vector3f(.56f,.17f,.95f),1.2f);
    private static final DustParticleOptions GATE_CYAN=new DustParticleOptions(new Vector3f(.2f,.85f,1f),.85f);
    private static final DustParticleOptions GATE_WHITE=new DustParticleOptions(new Vector3f(.95f,.9f,1f),.75f);

    /** A travelling spiral, not random stationary smoke. All geometry is anchored to the circle. */
    private static void drawGatewayFormation(ServerLevel level,BlockPos center,Circle circle,long time,long opensAt){
        double x=center.getX()+.5,y=center.getY(),z=center.getZ()+.5;
        double progress=1-(opensAt-time)/(double)GATEWAY_FORMATION_TICKS;
        if(time%2==0){
            // Illuminate the actual inscription in a clockwise sweep.
            var marks=path(circle.design.layout());
            int lit=(int)(marks.size()*Math.min(1,progress*2.8));
            for(int i=0;i<lit;i+=3){
                var step=marks.get(i);if(!step.mark())continue;
                var pos=at(center,step);
                level.sendParticles(GATE_CYAN,pos.getX()+.5,pos.getY()+.06,pos.getZ()+.5,1,0,0,0,0);
            }
            // Staggered streams originate at the outer circumference, spiral inward and rise.
            for(int arm=0;arm<6;arm++)for(int k=0;k<9;k++){
                double f=(progress*2.4+k/9.0)%1;
                double radius=.14+circle.design.radius*(1-f);
                double angle=arm*Math.PI/3+f*2.8+time*.055;
                double height=.10+Math.sin(f*Math.PI)*.65+f*.3;
                level.sendParticles(k%3==0?GATE_WHITE:GATE_VIOLET,x+Math.cos(angle)*radius,y+height,z+Math.sin(angle)*radius,1,0,0,0,0);
            }
            if(progress>.42){
                double r=1.05*Math.min(1,(progress-.42)/.58);
                for(int i=0;i<24;i++){
                    double a=i*Math.PI/12+time*.10;
                    level.sendParticles(i%4==0?GATE_WHITE:GATE_CYAN,x+Math.cos(a)*r,y+.08,z+Math.sin(a)*r,1,0,0,0,0);
                }
                level.sendParticles(ParticleTypes.REVERSE_PORTAL,x,y+.5,z,8,r*.4,.3,r*.4,.04);
            }
        }
        if(time%16==0)level.playSound(null,center,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,net.minecraft.sounds.SoundSource.BLOCKS,.7f,(float)(.6+progress));
    }

    private static void drawOpenGateway(ServerLevel level,BlockPos center,Circle circle,long time){
        if(time%2!=0)return;
        double x=center.getX()+.5,y=center.getY()+.08,z=center.getZ()+.5;
        // A broad flat aperture and rotating spiral arms delineate the traversable area.
        for(int i=0;i<16;i++){
            double a=i*Math.PI/8+time*.065;
            level.sendParticles(i%4==0?GATE_WHITE:GATE_CYAN,x+Math.cos(a)*1.35,y,z+Math.sin(a)*1.35,1,0,0,0,0);
        }
        for(int arm=0;arm<3;arm++)for(int k=1;k<=3;k++){
            double r=1.15+k*.07;
            double a=arm*Math.PI*2/3+r*4.2-time*.12;
            level.sendParticles(k%3==0?GATE_CYAN:GATE_VIOLET,x+Math.cos(a)*r,y+.03,z+Math.sin(a)*r,1,0,0,0,0);
        }
        if(time%8==0)level.sendParticles(ParticleTypes.REVERSE_PORTAL,x,y+.25,z,3,.6,.15,.6,.025);
        if(time%8==0)for(int i=0;i<16;i++){
            double a=i*Math.PI/8+time*.04;
            level.sendParticles(GATE_VIOLET,x+Math.cos(a)*circle.design.radius,y,z+Math.sin(a)*circle.design.radius,1,0,0,0,0);
        }
    }

    private static BlockPos findGatewayArrival(ServerLevel destination,ServerPlayer caster,net.minecraft.world.entity.Entity entity,BlockPos anchor,boolean realm){
        for(int radius=0;radius<=4;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;
            BlockPos pos=anchor.offset(dx,0,dz);
            if(!(realm?RealmLanding.safe(destination,caster,pos):safeArrival(destination,caster,pos))||com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(destination,pos))continue;
            var bounds=entity.getBoundingBox().move(pos.getX()+.5-entity.getX(),pos.getY()-entity.getY(),pos.getZ()+.5-entity.getZ());
            if(destination.noCollision(null,bounds))return pos;
        }
        return null;
    }

    private static boolean safeGatewayGround(ServerLevel level,BlockPos pos){
        // Travelling does not edit the destination floor; spawn build permissions are not travel permissions.
        return level.hasChunkAt(pos)&&level.isInWorldBounds(pos.above())&&level.getWorldBorder().isWithinBounds(pos)
                &&level.getBlockState(pos).isAir()&&level.getBlockState(pos.above()).isAir()
                &&level.getFluidState(pos).isEmpty()&&level.getFluidState(pos.below()).isEmpty()
                &&level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP);
    }

    private void closeGateway(ServerLevel level,BlockPos center,ServerPlayer caster){
        if(gateways.remove(center)==null)return;
        Circle c=circles.get(center);
        if(c!=null&&c.state.state()==RitualCircleState.State.ACTIVE){
            RitualCircleState next=c.state.complete();
            if(next.state()==RitualCircleState.State.CONSUMED){
                // Keep reusable address papers even when the final chalk use expires.
                List<ItemStack> retained=new ArrayList<>();
                for(OfferingSlot slot:c.offerings)if(!slot.isEmpty())retained.add(slot.portion(64));
                if(!retained.isEmpty())pendingOutputs.computeIfAbsent(center,k->new ArrayList<>()).addAll(retained);
                circles.remove(center);
            }
            else circles.put(center,new Circle(center,c.design,c.owner,next,c.offerings));
            setDirty();
        }
        syncMarkings(level);
        if(caster!=null)caster.displayClientMessage(Component.literal("Ritual portal closed."),true);
    }

    private static BlockPos realmSpawn(ServerLevel destination,ServerPlayer player){
        BlockPos spawn=destination.getSharedSpawnPos();
        destination.getChunk(spawn);
        for(int r=0;r<=12;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            BlockPos column=spawn.offset(dx,0,dz);
            if(!destination.hasChunkAt(column))continue;
            BlockPos candidate=destination.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
            if(safeGatewayGround(destination,candidate)&&destination.noCollision(player,new net.minecraft.world.phys.AABB(candidate.getX()+.2,candidate.getY(),candidate.getZ()+.2,candidate.getX()+.8,candidate.getY()+1.8,candidate.getZ()+.8))&&!com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(destination,candidate))return candidate;
        }
        return null;
    }

    private static boolean plain(ItemStack stack,net.minecraft.world.item.Item item,int count) {
        return stack.is(item)&&stack.getCount()==count&&!stack.hasTag();
    }
    private static boolean emptyAfter(Circle c,int index) {
        for(int i=index;i<c.offerings.size();i++) if(!c.offerings.get(i).isEmpty()) return false;
        return true;
    }
    private static boolean safeArrival(ServerLevel level,ServerPlayer player,BlockPos pos) {
        return level.hasChunkAt(pos)&&level.isInWorldBounds(pos.above())&&level.getWorldBorder().isWithinBounds(pos)
                &&level.getBlockState(pos).isAir()&&level.getBlockState(pos.above()).isAir()
                &&level.getFluidState(pos).isEmpty()&&level.getFluidState(pos.below()).isEmpty()
                &&level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                &&level.mayInteract(player,pos.below())
                &&level.noCollision(player,new net.minecraft.world.phys.AABB(pos.getX()+.2,pos.getY(),pos.getZ()+.2,pos.getX()+.8,pos.getY()+1.8,pos.getZ()+.8));
    }

    private static Optional<Boolean> rejected(ServerPlayer player,String message) {
        player.displayClientMessage(Component.literal(message),true);
        return Optional.of(false);
    }

    private void deliverOutputs(ServerLevel level) {
        Iterator<Map.Entry<BlockPos,List<ItemStack>>> iterator=pendingOutputs.entrySet().iterator();
        while(iterator.hasNext()) {
            var entry=iterator.next(); BlockPos pos=entry.getKey();
            if(!level.hasChunkAt(pos) || !level.getBlockState(pos).isAir() || !level.getFluidState(pos).isEmpty()) continue;
            if(level.players().stream().noneMatch(p->p.distanceToSqr(pos.getX()+.5,pos.getY(),pos.getZ()+.5)<256)) continue;
            List<ItemStack> stacks=entry.getValue();
            for(int i=0;i<4&&!stacks.isEmpty();i++) {
                ItemEntity output=new ItemEntity(level,pos.getX()+.5,pos.getY()+.35,pos.getZ()+.5,stacks.get(0).copy());
                output.setDefaultPickUpDelay();
                if(!level.addFreshEntity(output)) break;
                stacks.remove(0); setDirty();
            }
            if(stacks.isEmpty()) {iterator.remove();setDirty();}
        }
    }

    private static List<RitualMarkingsPacket.Offering> visualOfferings(Circle c) {
        // Send item identity only, not inventories, custom NBT, or private contents.
        return c.offerings.stream().map(s->new RitualMarkingsPacket.Offering(s.isEmpty()?-1:net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(s.item().getItem()),s.count())).toList();
    }

    private static List<OfferingSlot> newSlots(int count) {
        List<OfferingSlot> slots=new ArrayList<>();
        for(int i=0;i<count;i++) slots.add(new OfferingSlot());
        return slots;
    }

    private boolean releaseOfferings(ServerLevel level,Circle c) {
        if(!level.hasChunkAt(c.center)) return false;
        int budget=8;
        for(OfferingSlot slot:c.offerings) {
            while(!slot.isEmpty() && budget-->0) {
                ItemStack stack=slot.portion(64);
                ItemEntity drop=new ItemEntity(level,c.center.getX()+.5,c.center.getY()+.25,c.center.getZ()+.5,stack);
                drop.setDefaultPickUpDelay();
                if(!level.addFreshEntity(drop)) return false;
                slot.remove(stack.getCount()); setDirty();
            }
            if(!slot.isEmpty()) return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void offerLeft(PlayerInteractEvent.LeftClickBlock event) {
        if(event.getAction()!=PlayerInteractEvent.LeftClickBlock.Action.START) return;
        if(!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof ServerPlayer player))return;
        Vec3 eye=player.getEyePosition();
        BlockHitResult hit=level.clip(new ClipContext(eye,eye.add(player.getLookAngle().scale(6)),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        if(hit.getType()!=HitResult.Type.BLOCK||!hit.getBlockPos().equals(event.getPos()))return;
        if(interactOffering(level,player,hit,true)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void offer(PlayerInteractEvent.RightClickBlock event) {
        if(!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof ServerPlayer player)
                ||event.getHand()!=InteractionHand.MAIN_HAND)return;
        if(interactOffering(level,player,event.getHitVec(),false)){
            event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static boolean interactOffering(ServerLevel level,ServerPlayer player,BlockHitResult hit,boolean deposit) {
        if(hit.getDirection()!=Direction.UP||player.isSpectator()||player.distanceToSqr(hit.getLocation())>36)return false;
        ItemStack held=player.getMainHandItem();
        if(held.is(ModItems.RUNIC_CHALK.get())||held.getItem() instanceof com.ourmagic.item.WandItem)return false;
        WorldRituals data=get(level);
        Vec3 at=hit.getLocation();
        for(Circle c:data.circles.values()) {
            if(c.center.getY()!=hit.getBlockPos().getY()+1||c.state.state()!=RitualCircleState.State.DORMANT)continue;
            var points=c.design.layout().offerings();
            for(int i=0;i<points.size();i++) {
                var point=points.get(i);
                if(Math.hypot(at.x-c.center.getX()-.5-point.x(),at.z-c.center.getZ()-.5-point.z())>.4)continue;
                if(!player.mayBuild()||!level.mayInteract(player,hit.getBlockPos())||!c.owner.equals(player.getUUID()))return true;
                if(!dry(level,hit.getBlockPos().above()))return true;
                OfferingSlot slot=c.offerings.get(i);
                if(deposit) {
                    int limit=c.design==RitualDesign.TRANSMUTATION&&i>0?OfferingSlot.LIMIT:1;
                    int moved=slot.deposit(held,player.isShiftKeyDown()?held.getCount():1,limit);
                    if(moved==0&&!held.isEmpty()) player.displayClientMessage(Component.literal("Offering full or different item."),true);
                } else {
                    ItemStack portion=slot.portion(player.isShiftKeyDown()?64:1);
                    int before=portion.getCount();
                    if(before>0){player.getInventory().add(portion);slot.remove(before-portion.getCount());}
                }
                player.getInventory().setChanged();player.containerMenu.broadcastChanges();
                data.setDirty(); data.syncMarkings(level);
                player.displayClientMessage(Component.literal("Offering "+(i+1)+": "+slot.count()),true);
                return true;
            }
        }
        return false;
    }

    private void syncMarkings(ServerLevel level) {
        for(ServerPlayer player:level.players()) {
            List<RitualMarkingsPacket.Entry> entries=new ArrayList<>();
            for(Circle c:circles.values()) {
                if(visible(level,player,c.center))
                    {
                    Gateway gate=gateways.get(c.center);
                    int stage=gate==null?-1:(int)Math.max(0,Math.min(GATEWAY_FORMATION_TICKS,GATEWAY_FORMATION_TICKS+level.getGameTime()-gate.opensAt));
                    entries.add(new RitualMarkingsPacket.Entry(c.center,c.design,-1,visualOfferings(c),stage,ritualSurcharge(c)));
                    }
            }
            for(Drawing d:drawings.values()) {
                if(visible(level,player,d.center))
                    entries.add(new RitualMarkingsPacket.Entry(d.center,d.design,d.index,List.of()));
            }
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->player),
                    new RitualMarkingsPacket(level.dimension().location().toString(),entries));
        }
    }

    private static boolean visible(ServerLevel level,ServerPlayer player,BlockPos center) {
        return level.hasChunkAt(center) && player.distanceToSqr(center.getX()+.5,center.getY(),center.getZ()+.5)<4096;
    }

    private static void visual(ServerLevel level,ServerPlayer player,boolean active) {
        Drawing drawing=active?get(level).drawings.get(player.getUUID()):null;
        if(active&&drawing==null)return;
        RitualDrawingPacket packet=new RitualDrawingPacket(player.getUUID(),active,
                drawing==null?BlockPos.ZERO:drawing.center,drawing==null?0:drawing.design.radius);
        for(ServerPlayer viewer:level.players()) {
            if(viewer==player || viewer.distanceToSqr(player)<4096)
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->viewer),packet);
        }
    }

    public static WorldRituals load(CompoundTag tag) {
        WorldRituals data=new WorldRituals();
        ListTag entries=tag.getList("Circles",10);
        for(int i=0;i<entries.size() && data.circles.size()<MAX_CIRCLES;i++) {
            CompoundTag entry=entries.getCompound(i);
            try {
                BlockPos center=BlockPos.of(entry.getLong("Center"));
                RitualDesign design=RitualDesign.valueOf(entry.getString("Design"));
                RitualCircleState state=new RitualCircleState(RitualCircleState.State.valueOf(entry.getString("State")),entry.getInt("Uses"));
                if(state.state()==RitualCircleState.State.ACTIVE) state=state.complete();
                if(state.state()==RitualCircleState.State.DORMANT) {
                    List<OfferingSlot> offerings=newSlots(design.slots);
                    ListTag stored=entry.getList("Offerings",10);
                    for(int j=0;j<stored.size();j++) {
                        CompoundTag slot=stored.getCompound(j);
                        int index=slot.getInt("Slot");
                        if(index>=0 && index<offerings.size()) {
                            ItemStack prototype=ItemStack.of(slot.getCompound("Item"));
                            offerings.get(index).restore(prototype,slot.contains("Quantity")?slot.getInt("Quantity"):prototype.getCount());
                        }
                    }
                    data.circles.put(center,new Circle(center,design,entry.getUUID("Owner"),state,offerings));
                }
            } catch(IllegalArgumentException ignored) {}
        }
        ListTag pending=tag.getList("PendingOutputs",10);
        for(int i=0;i<pending.size();i++) {
            CompoundTag record=pending.getCompound(i);
            ListTag items=record.getList("Items",10);
            List<ItemStack> stacks=new ArrayList<>();
            for(int j=0;j<items.size();j++) {
                ItemStack stack=ItemStack.of(items.getCompound(j));
                if(!stack.isEmpty()) stacks.add(stack);
            }
            if(!stacks.isEmpty()) data.pendingOutputs.put(BlockPos.of(record.getLong("Center")),stacks);
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag entries=new ListTag();
        for(Circle c:circles.values()) {
            CompoundTag entry=new CompoundTag();
            entry.putLong("Center",c.center.asLong()); entry.putString("Design",c.design.name());
            entry.putUUID("Owner",c.owner); entry.putString("State",c.state.state().name()); entry.putInt("Uses",c.state.usesRemaining());
            ListTag stored=new ListTag();
            for(int i=0;i<c.offerings.size();i++) {
                if(c.offerings.get(i).isEmpty()) continue;
                CompoundTag slot=new CompoundTag(); slot.putInt("Slot",i);
                slot.put("Item",c.offerings.get(i).item().save(new CompoundTag())); slot.putInt("Quantity",c.offerings.get(i).count()); stored.add(slot);
            }
            entry.put("Offerings",stored);
            entries.add(entry);
        }
        tag.put("Circles",entries);
        ListTag pending=new ListTag();
        for(var output:pendingOutputs.entrySet()) {
            CompoundTag record=new CompoundTag();
            record.putLong("Center",output.getKey().asLong());
            ListTag items=new ListTag();
            for(ItemStack stack:output.getValue()) items.add(stack.save(new CompoundTag()));
            record.put("Items",items); pending.add(record);
        }
        tag.put("PendingOutputs",pending); return tag;
    }
}
