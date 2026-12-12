package com.ourmagic.block;

import com.ourmagic.block.entity.WardStoneBlockEntity;
import com.ourmagic.magic.energy.MagicEnergyType;
import com.ourmagic.item.WardDiagramItem;
import com.ourmagic.magic.Spell;
import com.ourmagic.magic.SpellInstance;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.network.WardCoreDataPacket;
import com.ourmagic.registry.ModItems;
import com.ourmagic.registry.ModParticles;
import com.ourmagic.util.PlayerTitles;
import com.ourmagic.util.ConnectedBlockNetworkCache;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

public class WardStoneBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.block();
    public WardStoneBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WardStoneBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static boolean isClientCamouflageHidden(BlockGetter level, BlockPos pos) {
        BlockEntity blockEntity = level.getExistingBlockEntity(pos);
        return blockEntity instanceof WardStoneBlockEntity wardStone && wardStone.isClientCamouflageHidden();
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        // Camouflage-hidden Ward Stones remain as real client blocks so their
        // animated BE renderer cannot flicker back in on sync. Suppress only
        // their CLIENT light contribution via a transient BE flag instead.
        if (isClientCamouflageHidden(level, pos)) {
            return 0;
        }
        return super.getLightEmission(state, level, pos);
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        // The hidden Ward Stone must not leave a dark square on the terrain
        // beneath it. To an outside camouflage viewer it is transparent to the
        // client light engine even though the authoritative block still exists.
        if (isClientCamouflageHidden(level, pos)) {
            return 0;
        }
        return super.getLightBlock(state, level, pos);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        if (isClientCamouflageHidden(level, pos)) {
            return true;
        }
        return super.propagatesSkylightDown(state, level, pos);
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        // Minecraft's ambient-occlusion shading is separate from emitted/skylight.
        // Even after a camouflage-hidden Ward Stone stopped blocking skylight, its
        // full collision footprint could still contribute the very dark AO square
        // visible beneath a hidden multiblock. For the outside client, make that
        // logical block shade like air while keeping collision/server state intact.
        if (isClientCamouflageHidden(level, pos)) {
            return 1.0F;
        }
        return super.getShadeBrightness(state, level, pos);
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        // Rendering is suppressed by the BE renderer. Returning an empty
        // occlusion shape for the outside client lets the actual grass/dirt
        // below and adjacent to the Ward Stone render as though the hidden
        // machine were not occupying visual space. Collision stays unchanged.
        if (isClientCamouflageHidden(level, pos)) {
            return Shapes.empty();
        }
        return SHAPE;
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (isClientCamouflageHidden(level, pos)) {
            return Shapes.empty();
        }
        return super.getVisualShape(state, level, pos, context);
    }


    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (isClientCamouflageHidden(level, pos) || random.nextInt(3) != 0) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof WardStoneBlockEntity wardStone)) {
            return;
        }

        var particle = ambientParticleFor(wardStone);
        double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D;
        double y = pos.getY() + 0.78D + random.nextDouble() * 0.35D;
        double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D;
        level.addParticle(particle, x, y, z, (random.nextDouble() - 0.5D) * 0.01D, 0.01D + random.nextDouble() * 0.01D, (random.nextDouble() - 0.5D) * 0.01D);

        if (random.nextInt(7) == 0) {
            level.addParticle(ModParticles.RUNE_GLYPH.get(), pos.getX() + 0.5D, pos.getY() + 1.02D, pos.getZ() + 0.5D, 0.0D, 0.01D, 0.0D);
        }
    }

    private static net.minecraft.core.particles.SimpleParticleType ambientParticleFor(WardStoneBlockEntity wardStone) {
        MagicEnergyType dominant = MagicEnergyType.ARCANE;
        int best = 0;
        for (MagicEnergyType type : MagicEnergyType.values()) {
            int stored = wardStone.magicFlow(type);
            if (stored > best) {
                best = stored;
                dominant = type;
            }
        }
        return switch (dominant) {
            case FIRE -> ModParticles.FIRE_EMBER.get();
            case WATER -> ModParticles.WATER_GLINT.get();
            case EARTH -> ModParticles.EARTH_MOTE.get();
            case LIFE -> ModParticles.LIFE_BLOOM.get();
            case STORM -> ModParticles.STORM_ARC.get();
            case DARK -> ModParticles.DARK_WISP.get();
            case ARCANE -> ModParticles.ARCANE_SPARK.get();
        };
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(state.getBlock())) {
            ConnectedBlockNetworkCache.invalidateAround(level, pos, this);
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModItems.MAGIC_LINKER.get())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return WardDiagramItem.hasWard(stack)
                    ? InteractionResult.SUCCESS
                    : InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        if (!WardDiagramItem.hasWard(stack)) {
            if (serverPlayer.isShiftKeyDown()) {
                if (WorldWards.showOutline(serverLevel, pos)) {
                    PlayerTitles.show(serverPlayer,
                            Component.literal("Ward Territory").withStyle(ChatFormatting.AQUA),
                            Component.literal(WorldWards.describe(serverLevel, pos).orElse("Showing Ward Core territory.")).withStyle(ChatFormatting.GRAY));
                }
            } else {
                WardCoreDataPacket.send(serverPlayer, serverLevel, pos);
            }
            return InteractionResult.CONSUME;
        }

        String spellKey = SpellInstance.fromItem(stack).key();
        Spell spell = SpellRegistry.get(spellKey);
        if (spell == null || !SpellRegistry.payloadParts(spellKey).contains("ward")) {
            PlayerTitles.show(serverPlayer,
                    Component.literal("Invalid Ward Spell").withStyle(ChatFormatting.RED),
                    Component.literal("That paper does not hold a ward spell.").withStyle(ChatFormatting.GRAY));
            return InteractionResult.CONSUME;
        }

        WorldWards.ApplyResult result = WorldWards.apply(serverLevel, pos, serverPlayer, SpellInstance.fromItem(stack));
        if (result.success()) {
            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            PlayerTitles.show(serverPlayer,
                    Component.literal("Ward Module Installed").withStyle(ChatFormatting.AQUA),
                    Component.literal(result.message()).withStyle(ChatFormatting.GRAY));
        } else {
            PlayerTitles.show(serverPlayer,
                    Component.literal("Ward Failed").withStyle(ChatFormatting.RED),
                    Component.literal(result.message()).withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            if (level instanceof ServerLevel serverLevel) {
                WorldWards.destroyCore(serverLevel, pos);
            }
            ConnectedBlockNetworkCache.invalidateAround(level, pos, this);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
