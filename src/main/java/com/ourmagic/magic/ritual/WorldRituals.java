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
    private record Gateway(UUID caster, ResourceKey<Level> destination, BlockPos arrival, long nextCharge) {}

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
        advanceCreations(level,time);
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
    public static Optional<Boolean> tryTransmute(ServerLevel level,ServerPlayer player,int baseMana) {
        Vec3 eye=player.getEyePosition();
        BlockHitResult hit=level.clip(new ClipContext(eye,eye.add(player.getLookAngle().scale(8)),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        if(hit.getType()!=HitResult.Type.BLOCK || hit.getDirection()!=Direction.UP) return Optional.empty();
        WorldRituals data=get(level);
        Circle c=data.circles.get(hit.getBlockPos().above());
        if(c==null) return Optional.empty();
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
        int cost=Math.max(1,baseMana)+exchange.extraMana();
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
    public static Optional<Boolean> tryOtherRitual(ServerLevel level,ServerPlayer player,String spell,int baseMana) {
        boolean summon=spell.equals("summon_undead@point") || spell.equals("summon_beast@point") || spell.equals("summon_guardian@point") || spell.equals("summon_random@point");
        boolean sustained=spell.equals("warp@target");
        boolean portal=spell.equals("warp@self")||sustained;
        if(spell.equals("realm_creation@target")) return startRealmCreation(level,player,baseMana);
        if(!summon && !portal) return Optional.empty();
        Vec3 eye=player.getEyePosition();
        BlockHitResult hit=level.clip(new ClipContext(eye,eye.add(player.getLookAngle().scale(8)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        if(hit.getType()!=HitResult.Type.BLOCK || hit.getDirection()!=Direction.UP) return Optional.empty();
        WorldRituals data=get(level); Circle c=data.circles.get(hit.getBlockPos().above());
        if(c==null) return Optional.empty();
        if(summon && c.design!=RitualDesign.SUMMONING || portal && c.design!=RitualDesign.LOCATION_PORTAL && c.design!=RitualDesign.REALM_GATEWAY)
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
        var address=RealmWorlds.address(c.offerings.get(0).portion(1));
        int cost=Math.max(1,baseMana)+(summon?10:c.design==RitualDesign.LOCATION_PORTAL?15:25);
        PlayerMana mana=PlayerMana.get(player);
        if(!player.getAbilities().instabuild&&!mana.has(cost)) return rejected(player,"Ritual requires "+cost+" MP.");
        if(summon) {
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
            if(c.design==RitualDesign.LOCATION_PORTAL) {
                ItemStack compass=c.offerings.get(0).portion(2);
                CompoundTag tag=compass.getTag();
                if(!compass.is(Items.COMPASS)||compass.getCount()!=1||tag==null||!tag.contains("LodestonePos",10)
                        ||!tag.getString("LodestoneDimension").equals(level.dimension().location().toString())
                        ||!plain(c.offerings.get(1).portion(2),Items.ENDER_PEARL,1)||!plain(c.offerings.get(2).portion(2),Items.AMETHYST_SHARD,1)||!emptyAfter(c,3))
                    return rejected(player,"Location: north lodestone compass, next pearl, next amethyst; other slots empty.");
                BlockPos target=net.minecraft.nbt.NbtUtils.readBlockPos(tag.getCompound("LodestonePos"));
                if(!level.hasChunkAt(target)||!level.getBlockState(target).is(net.minecraft.world.level.block.Blocks.LODESTONE))
                    return rejected(player,"Destination lodestone must be loaded and intact.");
                for(Direction dir:Direction.Plane.HORIZONTAL) {
                    BlockPos candidate=target.relative(dir);
                    if(safeArrival(level,player,candidate)) {arrival=candidate;break;}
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
                destination=level.getServer().getLevel((level.dimension().equals(realm)||RealmClaims.isPersonal(level.dimension())||RealmWorlds.isCreated(level.dimension()))?Level.OVERWORLD:realm);
                if(destination==null) return rejected(player,"Arcane realm not available in this world.");
                BlockPos spawn=destination.getSharedSpawnPos();
                destination.getChunk(spawn);
                for(int dx=-4;dx<=4&&arrival==null;dx++) for(int dz=-4;dz<=4&&arrival==null;dz++) {
                    BlockPos column=spawn.offset(dx,0,dz);
                    if(!destination.hasChunkAt(column)) continue;
                    BlockPos candidate=destination.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
                    if(safeArrival(destination,player,candidate)) arrival=candidate;
                }
            }
            if(arrival==null) return rejected(player,"No safe arrival point; offerings retained.");
            if(com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(destination,arrival)) return rejected(player,"Destination suppresses magic.");
            if(sustained) {
                if(data.gateways.values().stream().anyMatch(p->p.caster.equals(player.getUUID())))
                    return rejected(player,"You already sustain a ritual portal.");
                if(destination==level && arrival.distSqr(c.center)<(c.design.radius+2)*(c.design.radius+2))
                    return rejected(player,"Destination is too close to this circle.");
                if(!player.getAbilities().instabuild) mana.spend(cost);
                for(int i=0;i<c.offerings.size();i++) if(!((c.design==RitualDesign.LOCATION_PORTAL||address!=null)&&i==0)) c.offerings.get(i).clear();
                data.gateways.put(c.center,new Gateway(player.getUUID(),destination.dimension(),arrival,level.getGameTime()+20));
                data.circles.put(c.center,new Circle(c.center,c.design,c.owner,c.state.activate(),c.offerings));
                data.setDirty(); ModNetwork.syncMana(player,mana); data.syncMarkings(level);
                player.displayClientMessage(Component.literal("Portal open — 1 MP/s. Enter last to close it."),true);
                return Optional.of(true);
            }
            player.teleportTo(destination,arrival.getX()+.5,arrival.getY(),arrival.getZ()+.5,player.getYRot(),player.getXRot());
            if(player.level()!=destination || player.distanceToSqr(arrival.getX()+.5,arrival.getY(),arrival.getZ()+.5)>1)
                return rejected(player,"Teleport did not complete; offerings retained.");
        }
        if(!player.getAbilities().instabuild) mana.spend(cost);
        for(int i=0;i<c.offerings.size();i++) if(!((c.design==RitualDesign.LOCATION_PORTAL||address!=null)&&i==0)) c.offerings.get(i).clear();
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
        player.displayClientMessage(Component.literal(c.design.label+" complete. "+cost+" MP."),true);
        return Optional.of(true);
    }
    /** Dedicated creation spell: targets any floor point inside the circle, never opens a gateway. */
    private static Optional<Boolean> startRealmCreation(ServerLevel level,ServerPlayer player,int baseMana){
        if(!level.dimension().equals(Level.OVERWORLD))return rejected(player,"Realm Creation must be performed in the Overworld.");
        Vec3 eye=player.getEyePosition();
        BlockHitResult hit=level.clip(new ClipContext(eye,eye.add(player.getLookAngle().scale(16)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        if(hit.getType()!=HitResult.Type.BLOCK||hit.getDirection()!=Direction.UP)return rejected(player,"Aim anywhere on a Realm Creation circle.");
        WorldRituals data=get(level);
        Circle c=data.circles.values().stream().filter(circle->circle.design==RitualDesign.REALM_CREATION
                &&circle.center.getY()==hit.getBlockPos().getY()+1
                &&Math.hypot(hit.getLocation().x-circle.center.getX()-.5,hit.getLocation().z-circle.center.getZ()-.5)<=circle.design.radius+.15)
                .findFirst().orElse(null);
        if(c==null)return rejected(player,"Aim anywhere on a Realm Creation circle.");
        if(!c.owner.equals(player.getUUID())||!player.mayBuild()||c.state.state()!=RitualCircleState.State.DORMANT
                ||data.creationGlow.containsKey(c.center)||data.creations.values().stream().anyMatch(job->job.caster.equals(player.getUUID())))
            return rejected(player,"Only the owner may activate a dormant creation circle.");
        if(!creationIntact(level,player,c))return rejected(player,"Circle must be intact, dry and outside anti-magic.");
        if(!plain(c.offerings.get(0).portion(2),Items.NETHER_STAR,1)||!plain(c.offerings.get(4).portion(2),Items.AMETHYST_SHARD,1))
            return rejected(player,"Creation requires a Nether Star in slot 1 and an Amethyst Shard in slot 5.");
        var profile=RealmWorlds.profile(c.offerings.get(1).portion(1),c.offerings.get(2).portion(1),c.offerings.get(3).portion(1),
                c.offerings.get(5).portion(1),c.offerings.get(6).portion(1),c.offerings.get(7).portion(1));
        if(profile==null)return rejected(player,"Unknown or incompatible realm influence. See Guidebook.");
        Vec3 center=Vec3.atBottomCenterOf(c.center);
        ItemEntity catalyst=level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(c.center).inflate(.35,.25,.35),
                item->validCatalyst(item,center)).stream().min(Comparator.comparingDouble(item->item.distanceToSqr(center))).orElse(null);
        if(catalyst==null)return rejected(player,"Drop an Eye of Ender into the center.");
        int cost=Math.max(1,baseMana)+100;
        if(!player.getAbilities().instabuild&&!PlayerMana.get(player).has(cost))return rejected(player,"Ritual requires "+cost+" MP.");
        catalyst.setPickUpDelay(100);
        data.creations.put(c.center,new Creation(player.getUUID(),catalyst.getUUID(),profile,cost,level.getGameTime()));
        data.circles.put(c.center,new Circle(c.center,c.design,c.owner,c.state.activate(),c.offerings));
        data.setDirty();data.syncMarkings(level);
        player.displayClientMessage(Component.literal("Weaving a new dimension..."),true);
        return Optional.of(true);
    }

    private static boolean validCatalyst(ItemEntity item,Vec3 center){
        return item.isAlive()&&item.getItem().is(Items.ENDER_EYE)&&!item.getItem().hasTag()
                &&Math.abs(item.getY()-center.y)<.75&&Math.hypot(item.getX()-center.x,item.getZ()-center.z)<.65;
    }
    private static boolean creationIntact(ServerLevel level,ServerPlayer player,Circle c){
        if(!level.hasChunkAt(c.center)||!dry(level,c.center)||!level.getBlockState(c.center).isAir()||!level.getBlockState(c.center.above()).isAir())return false;
        for(RitualLayout.Step step:path(c.design.layout()))if(step.mark()){
            BlockPos pos=at(c.center,step);
            if(!level.hasChunkAt(pos)||!dry(level,pos)||!level.getBlockState(pos).isAir()
                    ||!level.mayInteract(player,pos.below())||com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(level,pos))return false;
        }
        return !com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(level,c.center);
    }

    private void advanceCreations(ServerLevel level,long time){
        creationGlow.entrySet().removeIf(entry->entry.getValue()<=time);
        for(var entry:new ArrayList<>(creations.entrySet())){
            BlockPos pos=entry.getKey();Creation job=entry.getValue();Circle c=circles.get(pos);
            ServerPlayer player=level.getServer().getPlayerList().getPlayer(job.caster);
            var entity=level.getEntity(job.catalyst);
            Vec3 center=Vec3.atBottomCenterOf(pos);
            if(c==null||player==null||player.level()!=level||!player.isAlive()||player.distanceToSqr(center)>1024
                    ||!(entity instanceof ItemEntity catalyst)||!validCatalyst(catalyst,center)
                    ||(time%10==0&&!creationIntact(level,player,c))){
                abortCreation(level,pos,player);continue;
            }
            long age=time-job.start;
            if(age<80){
                if(time%2==0)creationParticles(level,c,age,false);
                continue;
            }
            // World registration and initial chunk generation must remain on the server thread.
            if(!creationIntact(level,player,c)||(!player.getAbilities().instabuild&&!PlayerMana.get(player).has(job.cost))){
                abortCreation(level,pos,player);continue;
            }
            creations.remove(pos);
            ServerLevel realm;
            try{
                realm=RealmWorlds.create(level.getServer(),job.profile);
            }catch(RuntimeException failure){
                OurMagic.LOGGER.error("Realm creation failed",failure);
                restoreCreation(pos);syncMarkings(level);
                player.displayClientMessage(Component.literal("Realm creation failed. Offerings retained."),true);
                continue;
            }
            // Once registration succeeds the realm exists: never retry creation for a landing failure.
            try{
                realm.getChunk(realm.getSharedSpawnPos());
            }catch(RuntimeException failure){
                OurMagic.LOGGER.error("Realm registered but initial chunk preparation failed",failure);
                player.displayClientMessage(Component.literal("Realm registered; initial terrain preparation failed. Check server log before visiting."),true);
            }
            catalyst.getItem().shrink(1);if(catalyst.getItem().isEmpty())catalyst.discard();
            PlayerMana mana=PlayerMana.get(player);
            if(!player.getAbilities().instabuild)mana.spend(job.cost);
            for(OfferingSlot slot:c.offerings)slot.clear();
            ItemStack paper=RealmWorlds.paper(realm.dimension(),job.profile);
            if(!player.getInventory().add(paper))player.drop(paper,false);
            restoreCreation(pos);creationGlow.put(pos,time+60);
            ModNetwork.syncMana(player,mana);syncMarkings(level);
            creationParticles(level,c,80,true);
            player.displayClientMessage(Component.literal("Realm created! Take your address to a Realm Gateway."),true);
        }
        for(var entry:creationGlow.entrySet()){
            Circle c=circles.get(entry.getKey());
            if(c!=null&&time%4==0)creationParticles(level,c,Math.max(0,60-(entry.getValue()-time)),true);
        }
    }
    private void restoreCreation(BlockPos pos){
        Circle c=circles.get(pos);
        if(c!=null&&c.state.state()==RitualCircleState.State.ACTIVE)
            circles.put(pos,new Circle(c.center,c.design,c.owner,c.state.interrupt(),c.offerings));
        setDirty();
    }
    private void abortCreation(ServerLevel level,BlockPos pos,ServerPlayer player){
        creations.remove(pos);restoreCreation(pos);syncMarkings(level);
        if(player!=null)player.displayClientMessage(Component.literal("Realm creation interrupted. Offerings retained."),true);
    }
    private static void creationParticles(ServerLevel level,Circle c,long age,boolean success){
        Vec3 center=Vec3.atBottomCenterOf(c.center);
        if(success){
            float fade=age>=80?1f:Math.max(.15f,1f-age/60f);
            var green=new DustParticleOptions(new Vector3f(.10f*fade,1f*fade,.32f*fade),1.4f);
            for(int i=0;i<48;i++){
                double a=2*Math.PI*i/48+age*.06;
                level.sendParticles(green,center.x+Math.cos(a)*c.design.radius,center.y+.10,center.z+Math.sin(a)*c.design.radius,1,0,0,0,0);
            }
            if(age>=80)level.sendParticles(ParticleTypes.HAPPY_VILLAGER,center.x,center.y+1,center.z,45,1,.8,1,.03);
            return;
        }
        double progress=Math.min(1,age/80.0);
        // Streams from each offering spiral inward, forming a rotating miniature star field.
        for(var point:c.design.layout().offerings()){
            double a=Math.atan2(point.z(),point.x())+progress*Math.PI*2;
            double radius=Math.hypot(point.x(),point.z())*(1-progress);
            level.sendParticles(ParticleTypes.END_ROD,center.x+Math.cos(a)*radius,center.y+.2+Math.sin(progress*Math.PI)*2,center.z+Math.sin(a)*radius,1,0,0,0,0);
        }
        for(int i=0;i<24;i++){
            double a=2*Math.PI*i/24+age*.11;
            double radius=c.design.radius*(.95-.7*progress);
            level.sendParticles(ParticleTypes.ENCHANT,center.x+Math.cos(a)*radius,center.y+.1+progress*2,center.z+Math.sin(a)*radius,1,0,0,0,0);
        }
        double globe=.35+progress*1.35;
        for(int i=0;i<12;i++){
            double a=age*.16+i*Math.PI/6;
            level.sendParticles(ParticleTypes.PORTAL,center.x+Math.cos(a)*globe,center.y+1.5+Math.sin(a*2)*globe*.55,center.z+Math.sin(a)*globe,1,0,0,0,0);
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
                if(!caster.getAbilities().instabuild && !mana.spend(1)) {closeGateway(level,center,caster);continue;}
                ModNetwork.syncMana(caster,mana);
                gateways.put(center,new Gateway(gate.caster,gate.destination,gate.arrival,time+20));
                boolean intact=true;
                for(RitualLayout.Step step:path(circle.design.layout())) if(step.mark()) {
                    BlockPos pos=at(center,step);
                    if(!level.hasChunkAt(pos)||!dry(level,pos)||!level.getBlockState(pos).isAir()
                            ||com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(level,pos)){intact=false;break;}
                }
                if(!intact){closeGateway(level,center,caster);continue;}
            }
            if(time%4==0){
                for(int i=0;i<24;i++){
                    double a=i*Math.PI/12+time*.04;
                    level.sendParticles(ParticleTypes.END_ROD,center.getX()+.5+Math.cos(a)*circle.design.radius,center.getY()+.10,center.getZ()+.5+Math.sin(a)*circle.design.radius,1,0,0,0,0);
                }
                level.sendParticles(ParticleTypes.PORTAL,center.getX()+.5,center.getY()+.8,center.getZ()+.5,32,.5,.8,.5,.15);
            }
            // The same footprint is rendered as a horizontal End-style portal on the client.
            var box=RitualPortalGeometry.entrance(center);
            var travelers=new ArrayList<>(level.getEntities((net.minecraft.world.entity.Entity)null,box,
                    entity->entity.isAlive()&&!entity.isSpectator()&&!entity.isPassenger()&&!entity.isVehicle()
                            &&(entity instanceof net.minecraft.world.entity.LivingEntity || entity instanceof ItemEntity)));
            // Move the caster last when multiple travelers enter on the same tick.
            travelers.sort(java.util.Comparator.comparing(entity->entity.getUUID().equals(gate.caster)));
            for(var entity:travelers){
                if(entity.level()!=level||!entity.isAlive())continue;
                BlockPos arrival=findGatewayArrival(destination,caster,entity,gate.arrival);
                if(arrival==null){
                    if(entity instanceof ServerPlayer player&&time%20==0)
                        player.displayClientMessage(Component.literal("Portal blocked: no safe landing space at destination."),true);
                    continue;
                }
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

    private static BlockPos findGatewayArrival(ServerLevel destination,ServerPlayer caster,net.minecraft.world.entity.Entity entity,BlockPos anchor){
        // A destination is frequently unloaded by the time someone enters a sustained gateway.
        // Load its anchor chunk before checking collisions; unloaded is not the same as unsafe.
        destination.getChunk(anchor);
        for(int radius=0;radius<=6;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;
            BlockPos column=anchor.offset(dx,0,dz);
            if(!destination.hasChunkAt(column))destination.getChunk(column);
            BlockPos surface=destination.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
            for(BlockPos pos:List.of(column,surface)){
                if(Math.abs(pos.getY()-anchor.getY())>12)continue;
                if(!safeGatewayGround(destination,pos)||com.ourmagic.magic.ward.WorldWards.isMagicSuppressedAt(destination,pos))continue;
                var bounds=entity.getBoundingBox().move(pos.getX()+.5-entity.getX(),pos.getY()-entity.getY(),pos.getZ()+.5-entity.getZ());
                if(destination.noCollision(entity,bounds))return pos;
            }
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
                    entries.add(new RitualMarkingsPacket.Entry(c.center,c.design,creations.containsKey(c.center)?-2:creationGlow.containsKey(c.center)?-3:gateways.containsKey(c.center)?-4:-1,visualOfferings(c)));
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
