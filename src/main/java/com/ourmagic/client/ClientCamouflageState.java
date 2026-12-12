package com.ourmagic.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.ourmagic.OurMagic;
import com.ourmagic.network.CamouflageSyncPacket;
import com.ourmagic.block.entity.WardStoneBlockEntity;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Client-side one-way Camouflage Ward visibility state.
 *
 * 1.3.15 intentionally abandons the generated/projection shell. The cloak has
 * two simple responsibilities:
 *
 *  - all entities/effects inside the territory are occluded from a viewer who
 *    is outside the territory via a COLORLESS depth mask; and
 *  - only blocks explicitly selected by the Ward owner are locally replaced by
 *    air for outside viewers. The real server world is never changed.
 *
 * When the camera enters the ward, selected blocks are restored from the
 * authoritative state sent by the server. This gives the owner exact control
 * over what parts of a base disappear instead of trying to synthesize terrain.
 */
@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID, value = Dist.CLIENT)
public final class ClientCamouflageState {
    private static volatile String dimension = "";
    private static volatile List<CamouflageSyncPacket.Zone> zones = List.of();

    private static final Map<CamouflageSyncPacket.Zone, List<FacadeFace>> facadeCache = new HashMap<>();
    private static final Map<Long, CamouflageSyncPacket.HiddenBlock> knownHiddenBlocks = new HashMap<>();
    private static final Set<Long> locallyHiddenBlocks = new HashSet<>();
    private static final Set<Long> lightSuppressedWardStones = new HashSet<>();

    /**
     * EntityRenderDispatcher draws vanilla blob shadows after the entity's own
     * renderer. Canceling RenderLivingEvent therefore hides a mob model but can
     * still leave its shadow behind. During the entity render window we
     * temporarily force cloaked entities invisible on the logical client.
     * Vanilla's dispatcher skips shadows for invisible entities. The exact
     * prior flag is restored immediately after the entity pass.
     */
    private static final Map<Entity, Boolean> forcedInvisibleEntities = new java.util.IdentityHashMap<>();

    /**
     * Particles are rendered in their own pass after entities. 1.3.17 removes
     * particles that are currently inside a cloaked territory from the active
     * ParticleEngine queues just for that render pass, then restores the exact
     * same particle objects afterward. This keeps particle lifetimes/group
     * accounting intact while preventing both vanilla and modded particles
     * from leaking the location of a hidden base.
     */
    private static final Map<Queue<Particle>, List<Particle>> suppressedParticleQueues = new java.util.IdentityHashMap<>();
    private static Field particleQueuesField;
    private static boolean particleReflectionAttempted;

    private ClientCamouflageState() {
    }

    public static void accept(String dimensionId, List<CamouflageSyncPacket.Zone> updatedZones) {
        dimension = dimensionId == null ? "" : dimensionId;
        zones = List.copyOf(updatedZones);
        facadeCache.clear();
        for (CamouflageSyncPacket.Zone zone : zones) {
            for (CamouflageSyncPacket.HiddenBlock hidden : zone.hiddenBlocks()) {
                knownHiddenBlocks.put(hidden.pos().asLong(), hidden);
            }
        }
    }

    /**
     * Entity visibility: everything inside an active camouflage territory is
     * hidden from a camera outside that territory.
     */
    public static boolean shouldHideFromCamera(Vec3 point) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !dimensionMatches(minecraft)) {
            return false;
        }
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        for (CamouflageSyncPacket.Zone zone : zones) {
            if (!contains(zone, camera) && contains(zone, point)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Block visibility is opt-in. Only blocks selected with a Ward Tuner are
     * hidden from an outside camera.
     */
    public static boolean shouldHideFromCamera(BlockPos pos) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !dimensionMatches(minecraft)) {
            return false;
        }
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        long packed = pos.asLong();
        for (CamouflageSyncPacket.Zone zone : zones) {
            if (contains(zone, camera)) {
                continue;
            }
            for (CamouflageSyncPacket.HiddenBlock hidden : zone.hiddenBlocks()) {
                if (hidden.pos().asLong() == packed) {
                    return true;
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            restoreForcedEntityVisibility();
            restoreSuppressedParticles();
            zones = List.of();
            facadeCache.clear();
            knownHiddenBlocks.clear();
            locallyHiddenBlocks.clear();
            lightSuppressedWardStones.clear();
            dimension = "";
            return;
        }

        // Safety cleanup in case a render pass was interrupted before
        // AFTER_ENTITIES (resource reload, exception, world transition, etc.).
        restoreForcedEntityVisibility();
        if (!dimensionMatches(minecraft)) {
            restoreSuppressedParticles();
            // We cannot restore blocks into a level that is no longer the level
            // they came from. The new dimension will receive its own sync packet.
            knownHiddenBlocks.clear();
            locallyHiddenBlocks.clear();
            lightSuppressedWardStones.clear();
            return;
        }
        applySelectedBlockVisibility(minecraft, level);
    }

    private static void applySelectedBlockVisibility(Minecraft minecraft, ClientLevel level) {
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        Map<Long, CamouflageSyncPacket.HiddenBlock> selectedNow = new HashMap<>();
        Map<Long, CamouflageSyncPacket.HiddenBlock> desiredHidden = new HashMap<>();
        Set<Long> desiredWardStoneLightSuppression = new HashSet<>();

        for (CamouflageSyncPacket.Zone zone : zones) {
            boolean outside = !contains(zone, camera);
            for (CamouflageSyncPacket.HiddenBlock hidden : zone.hiddenBlocks()) {
                long packed = hidden.pos().asLong();
                selectedNow.put(packed, hidden);
                knownHiddenBlocks.put(packed, hidden);
                if (outside) {
                    desiredHidden.put(packed, hidden);
                    BlockState selectedState = Block.stateById(hidden.stateId());
                    if (selectedState != null && selectedState.is(ModBlocks.WARD_STONE.get())) {
                        desiredWardStoneLightSuppression.add(packed);
                    }
                }
            }
        }

        // Restore anything that should now be visible because the viewer walked
        // inside the ward or because the owner removed the selection.
        for (long packed : Set.copyOf(locallyHiddenBlocks)) {
            if (desiredHidden.containsKey(packed)) {
                continue;
            }
            CamouflageSyncPacket.HiddenBlock snapshot = knownHiddenBlocks.get(packed);
            if (snapshot != null) {
                restoreBlock(level, snapshot);
            }
            locallyHiddenBlocks.remove(packed);
            if (!selectedNow.containsKey(packed)) {
                knownHiddenBlocks.remove(packed);
            }
        }

        reconcileWardStoneLightSuppression(level, desiredWardStoneLightSuppression);

        // Outside viewers get a local AIR representation for selected blocks.
        // If the server updates a selected position while it is hidden, capture
        // the newer client state before hiding it again so reveal is not stale.
        for (CamouflageSyncPacket.HiddenBlock hidden : desiredHidden.values()) {
            BlockPos pos = hidden.pos();
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            BlockState current = level.getBlockState(pos);

            // Ward Stones are ENTITYBLOCK_ANIMATED and receive frequent block-entity
            // updates while Magic Flow/ward state changes. Replacing them with AIR on
            // the logical client races those server updates and produces a one-frame
            // flash every time the real state is synchronized. Keep the authoritative
            // client block present and suppress its renderer instead.
            BlockState selectedState = Block.stateById(hidden.stateId());
            if (selectedState != null && selectedState.is(ModBlocks.WARD_STONE.get())) {
                if (current.isAir() && locallyHiddenBlocks.remove(pos.asLong())) {
                    CamouflageSyncPacket.HiddenBlock snapshot = knownHiddenBlocks.getOrDefault(pos.asLong(), hidden);
                    restoreBlock(level, snapshot);
                } else if (!current.isAir()) {
                    knownHiddenBlocks.put(pos.asLong(), snapshotCurrent(level, pos, current));
                    locallyHiddenBlocks.remove(pos.asLong());
                }
                continue;
            }

            if (!current.isAir()) {
                CamouflageSyncPacket.HiddenBlock freshest = snapshotCurrent(level, pos, current);
                knownHiddenBlocks.put(pos.asLong(), freshest);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                level.getLightEngine().checkBlock(pos);
                locallyHiddenBlocks.add(pos.asLong());
            } else if (locallyHiddenBlocks.contains(pos.asLong())) {
                // Already cloaked; nothing to rebuild this tick.
            }
        }
    }

    /**
     * Ward Stones are the one selected block type we intentionally keep in the
     * logical client world. Their transient BE flag feeds WardStoneBlock's
     * location-sensitive Forge light-emission hook. Re-light only on state
     * transitions so there is no per-tick lighting churn.
     */
    private static void reconcileWardStoneLightSuppression(ClientLevel level, Set<Long> desired) {
        for (long packed : Set.copyOf(lightSuppressedWardStones)) {
            if (desired.contains(packed)) {
                continue;
            }
            BlockPos pos = BlockPos.of(packed);
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof WardStoneBlockEntity wardStone) {
                if (wardStone.setClientCamouflageHidden(false)) {
                    refreshWardStoneVisualOcclusion(level, pos);
                }
            }
            lightSuppressedWardStones.remove(packed);
        }

        for (long packed : desired) {
            BlockPos pos = BlockPos.of(packed);
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof WardStoneBlockEntity wardStone) {
                if (wardStone.setClientCamouflageHidden(true)) {
                    refreshWardStoneVisualOcclusion(level, pos);
                }
                lightSuppressedWardStones.add(packed);
            }
        }
    }

    /**
     * A hidden Ward Stone changes its client-only light blocking and occlusion
     * shape without changing BlockState. Ask both lighting and the chunk renderer
     * to recompute the affected position when that transient flag changes.
     */
    private static void refreshWardStoneVisualOcclusion(ClientLevel level, BlockPos pos) {
        level.getLightEngine().checkBlock(pos);
        level.getLightEngine().checkBlock(pos.below());
        BlockState state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, 3);

        // The visual artifact we are fixing lives on the SUPPORTING block's top
        // face, not on the Ward Stone itself. Explicitly invalidate that block too
        // so an already-built chunk mesh does not keep a stale culled/dark tile.
        BlockPos below = pos.below();
        if (level.hasChunkAt(below)) {
            BlockState belowState = level.getBlockState(below);
            level.sendBlockUpdated(below, belowState, belowState, 3);
        }
    }

    private static CamouflageSyncPacket.HiddenBlock snapshotCurrent(ClientLevel level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        CompoundTag tag = blockEntity == null ? null : blockEntity.getUpdateTag();
        return new CamouflageSyncPacket.HiddenBlock(pos, Block.getId(state), tag);
    }

    private static void restoreBlock(ClientLevel level, CamouflageSyncPacket.HiddenBlock hidden) {
        BlockPos pos = hidden.pos();
        if (!level.hasChunkAt(pos)) {
            return;
        }
        BlockState state = Block.stateById(hidden.stateId());
        if (state == null || state.isAir()) {
            return;
        }
        level.setBlock(pos, state, 3);
        level.getLightEngine().checkBlock(pos);
        if (hidden.blockEntityTag() != null) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) {
                blockEntity.load(hidden.blockEntityTag().copy());
            }
        }
    }

    /**
     * Invisible depth-only cloak. Opaque terrain has already rendered at this
     * stage, so this writes no color at all. It only prevents later entity and
     * translucent render passes from leaking protected content.
     */
    @SubscribeEvent
    public static void renderCamouflageDepthMask(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;

        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            restoreForcedEntityVisibility();
            // ParticleEngine renders later in the level pass. Temporarily pull
            // cloaked particles out now so no particle type (including custom
            // OurMagic/Forge render types) can leak through the ward.
            suppressCloakedParticlesForRender(minecraft);
            return;
        }

        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            restoreSuppressedParticles();
            return;
        }

        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || zones.isEmpty()) {
            return;
        }
        if (level == null || !dimensionMatches(minecraft)) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();

        // This must happen before LevelRenderer enters its entity pass. Keeping
        // the flag set until AFTER_ENTITIES suppresses the dispatcher's separate
        // shadow render as well as any renderer that consults Entity#isInvisible.
        forceCloakedEntitiesInvisible(level, minecraft, camera);
        PoseStack poseStack = event.getPoseStack();
        Matrix4f matrix = poseStack.last().pose();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder builder = tesselator.getBuilder();

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (CamouflageSyncPacket.Zone zone : zones) {
            if (contains(zone, camera)) {
                continue;
            }
            for (FacadeFace face : facadeFor(level, zone)) {
                if (facesCamera(face, camera)) {
                    renderDepthFace(builder, matrix, camera, face);
                }
            }
        }
        tesselator.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true, true, true, true);
    }

    private static void forceCloakedEntitiesInvisible(ClientLevel level, Minecraft minecraft, Vec3 camera) {
        // Recover any stale state first. Normally this map is empty because the
        // previous frame restored it at AFTER_ENTITIES.
        restoreForcedEntityVisibility();

        Entity cameraEntity = minecraft.getCameraEntity();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity == cameraEntity || entity.isRemoved()) {
                continue;
            }
            if (!isInsideZoneSeenFromOutside(entity.getBoundingBox().getCenter(), camera)) {
                continue;
            }

            if (!entity.isInvisible()) {
                forcedInvisibleEntities.put(entity, false);
                entity.setInvisible(true);
            }
        }
    }

    private static boolean isInsideZoneSeenFromOutside(Vec3 point, Vec3 camera) {
        for (CamouflageSyncPacket.Zone zone : zones) {
            if (!contains(zone, camera) && contains(zone, point)) {
                return true;
            }
        }
        return false;
    }

    private static void restoreForcedEntityVisibility() {
        if (forcedInvisibleEntities.isEmpty()) {
            return;
        }
        for (Map.Entry<Entity, Boolean> entry : forcedInvisibleEntities.entrySet()) {
            Entity entity = entry.getKey();
            if (entity != null) {
                entity.setInvisible(entry.getValue());
            }
        }
        forcedInvisibleEntities.clear();
    }

    private static void suppressCloakedParticlesForRender(Minecraft minecraft) {
        restoreSuppressedParticles();
        if (zones.isEmpty() || minecraft.level == null || !dimensionMatches(minecraft)) {
            return;
        }

        Map<ParticleRenderType, Queue<Particle>> queues = particleQueues(minecraft.particleEngine);
        if (queues == null || queues.isEmpty()) {
            return;
        }

        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        for (Queue<Particle> queue : queues.values()) {
            if (queue == null || queue.isEmpty()) {
                continue;
            }
            List<Particle> suppressed = null;
            java.util.Iterator<Particle> iterator = queue.iterator();
            while (iterator.hasNext()) {
                Particle particle = iterator.next();
                if (particle == null || !particle.isAlive()) {
                    continue;
                }
                Vec3 particlePos = particle.getBoundingBox().getCenter();
                if (!isInsideZoneSeenFromOutside(particlePos, camera)) {
                    continue;
                }
                if (suppressed == null) {
                    suppressed = new ArrayList<>();
                }
                suppressed.add(particle);
                iterator.remove();
            }
            if (suppressed != null && !suppressed.isEmpty()) {
                suppressedParticleQueues.put(queue, suppressed);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<ParticleRenderType, Queue<Particle>> particleQueues(ParticleEngine engine) {
        if (!particleReflectionAttempted) {
            particleReflectionAttempted = true;
            particleQueuesField = findField(ParticleEngine.class, "particles", "f_107289_");
        }
        if (particleQueuesField == null) {
            return null;
        }
        try {
            return (Map<ParticleRenderType, Queue<Particle>>) particleQueuesField.get(engine);
        } catch (IllegalAccessException ignored) {
            return null;
        }
    }

    private static Field findField(Class<?> owner, String... names) {
        for (String name : names) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Try the next development/production mapping name.
            }
        }
        return null;
    }

    private static void restoreSuppressedParticles() {
        if (suppressedParticleQueues.isEmpty()) {
            return;
        }
        for (Map.Entry<Queue<Particle>, List<Particle>> entry : suppressedParticleQueues.entrySet()) {
            Queue<Particle> queue = entry.getKey();
            if (queue != null) {
                queue.addAll(entry.getValue());
            }
        }
        suppressedParticleQueues.clear();
    }

    @SubscribeEvent
    public static void hideSelectionOutline(RenderHighlightEvent.Block event) {
        if (shouldHideFromCamera(event.getTarget().getBlockPos())) {
            event.setCanceled(true);
        }
    }

    private static List<FacadeFace> facadeFor(ClientLevel level, CamouflageSyncPacket.Zone zone) {
        return facadeCache.computeIfAbsent(zone, key -> buildFacade(level, key));
    }

    private static List<FacadeFace> buildFacade(ClientLevel level, CamouflageSyncPacket.Zone zone) {
        int minX = (int) Math.floor(zone.minX()) - 1;
        int minY = Math.max(level.getMinBuildHeight(), (int) Math.floor(zone.minY()) - 1);
        int minZ = (int) Math.floor(zone.minZ()) - 1;
        int maxX = (int) Math.ceil(zone.maxX()) + 1;
        int maxY = Math.min(level.getMaxBuildHeight() - 1, (int) Math.ceil(zone.maxY()) + 1);
        int maxZ = (int) Math.ceil(zone.maxZ()) + 1;

        List<FacadeFace> faces = new ArrayList<>();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockPos cell = mutable.immutable();
                    if (!contains(zone, Vec3.atCenterOf(cell))) {
                        continue;
                    }
                    for (Direction direction : Direction.values()) {
                        BlockPos outside = cell.relative(direction);
                        if (!contains(zone, Vec3.atCenterOf(outside))) {
                            faces.add(new FacadeFace(cell, direction));
                        }
                    }
                }
            }
        }
        return List.copyOf(faces);
    }

    private static boolean facesCamera(FacadeFace face, Vec3 camera) {
        Vec3 center = faceCenter(face);
        Direction direction = face.direction();
        Vec3 normal = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        return camera.subtract(center).dot(normal) > -0.08D;
    }

    private static Vec3 faceCenter(FacadeFace face) {
        BlockPos pos = face.cell();
        Direction direction = face.direction();
        return new Vec3(
                pos.getX() + 0.5D + direction.getStepX() * 0.5D,
                pos.getY() + 0.5D + direction.getStepY() * 0.5D,
                pos.getZ() + 0.5D + direction.getStepZ() * 0.5D
        );
    }

    private static void renderDepthFace(BufferBuilder builder, Matrix4f matrix, Vec3 camera, FacadeFace face) {
        BlockPos pos = face.cell();
        Direction direction = face.direction();
        double e = 0.01D;
        double minX = pos.getX();
        double minY = pos.getY();
        double minZ = pos.getZ();
        double maxX = minX + 1.0D;
        double maxY = minY + 1.0D;
        double maxZ = minZ + 1.0D;

        switch (direction) {
            case DOWN -> quad(builder, matrix, camera,
                    minX, minY - e, minZ, minX, minY - e, maxZ,
                    maxX, minY - e, maxZ, maxX, minY - e, minZ);
            case UP -> quad(builder, matrix, camera,
                    minX, maxY + e, minZ, maxX, maxY + e, minZ,
                    maxX, maxY + e, maxZ, minX, maxY + e, maxZ);
            case NORTH -> quad(builder, matrix, camera,
                    minX, minY, minZ - e, maxX, minY, minZ - e,
                    maxX, maxY, minZ - e, minX, maxY, minZ - e);
            case SOUTH -> quad(builder, matrix, camera,
                    minX, minY, maxZ + e, minX, maxY, maxZ + e,
                    maxX, maxY, maxZ + e, maxX, minY, maxZ + e);
            case WEST -> quad(builder, matrix, camera,
                    minX - e, minY, minZ, minX - e, maxY, minZ,
                    minX - e, maxY, maxZ, minX - e, minY, maxZ);
            case EAST -> quad(builder, matrix, camera,
                    maxX + e, minY, minZ, maxX + e, minY, maxZ,
                    maxX + e, maxY, maxZ, maxX + e, maxY, minZ);
        }
    }

    private static void quad(BufferBuilder builder, Matrix4f matrix, Vec3 camera,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             double x3, double y3, double z3,
                             double x4, double y4, double z4) {
        triangle(builder, matrix, camera, x1, y1, z1, x2, y2, z2, x3, y3, z3);
        triangle(builder, matrix, camera, x1, y1, z1, x3, y3, z3, x4, y4, z4);
    }

    private static void triangle(BufferBuilder builder, Matrix4f matrix, Vec3 camera,
                                 double x1, double y1, double z1,
                                 double x2, double y2, double z2,
                                 double x3, double y3, double z3) {
        vertex(builder, matrix, camera, x1, y1, z1);
        vertex(builder, matrix, camera, x2, y2, z2);
        vertex(builder, matrix, camera, x3, y3, z3);
    }

    private static void vertex(BufferBuilder builder, Matrix4f matrix, Vec3 camera,
                               double x, double y, double z) {
        builder.vertex(matrix, (float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z))
                .color(0, 0, 0, 0)
                .endVertex();
    }

    private static boolean dimensionMatches(Minecraft minecraft) {
        return minecraft.level != null
                && minecraft.level.dimension().location().toString().equals(dimension);
    }

    private static boolean contains(CamouflageSyncPacket.Zone zone, Vec3 point) {
        if (point.x < zone.minX() || point.x > zone.maxX()
                || point.y < zone.minY() || point.y > zone.maxY()
                || point.z < zone.minZ() || point.z > zone.maxZ()) {
            return false;
        }

        String shape = zone.shape();
        if ("SPHERE".equals(shape)) {
            double cx = zone.anchor().getX() + 0.5D;
            double cy = zone.anchor().getY() + 0.5D;
            double cz = zone.anchor().getZ() + 0.5D;
            double radius = zone.radius() + 0.5D;
            double dx = point.x - cx;
            double dy = point.y - cy;
            double dz = point.z - cz;
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }
        if ("CUSTOM".equals(shape) && zone.points().size() >= 3) {
            return pointInPolygon(point.x, point.z, zone.points());
        }
        return true;
    }

    private static boolean pointInPolygon(double x, double z, List<BlockPos> points) {
        boolean inside = false;
        for (int i = 0, j = points.size() - 1; i < points.size(); j = i++) {
            double xi = points.get(i).getX() + 0.5D;
            double zi = points.get(i).getZ() + 0.5D;
            double xj = points.get(j).getX() + 0.5D;
            double zj = points.get(j).getZ() + 0.5D;
            boolean intersects = ((zi > z) != (zj > z))
                    && (x < (xj - xi) * (z - zi) / ((zj - zi) == 0.0D ? 0.000001D : (zj - zi)) + xi);
            if (intersects) {
                inside = !inside;
            }
        }
        return inside;
    }

    private record FacadeFace(BlockPos cell, Direction direction) {
    }
}
