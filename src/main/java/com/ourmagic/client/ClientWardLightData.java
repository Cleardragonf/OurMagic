package com.ourmagic.client;

import com.ourmagic.OurMagic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only visual illumination for the Light Ward.
 *
 * The ward deliberately does NOT use Night Vision or the user's gamma setting: both
 * modify the whole lightmap and can brighten/flicker the sky. Instead, while the local
 * player is inside an online Light Ward, we place one invisible vanilla LIGHT block
 * (torch-strength, level 14) in an air cell occupied by/next to the player. The block
 * exists only in this client's copy of the level and follows the player from block to
 * block, producing ordinary block-light on nearby terrain without changing the sky.
 *
 * Outside players never receive the active state, so they never get this client-only
 * light source and therefore see no Light Ward halo. Server lighting, spawning and
 * world block states are never changed by this class.
 */
@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID, value = Dist.CLIENT)
public final class ClientWardLightData {
    /** Torch-strength block light; intentionally not full-bright 15. */
    private static final int WARD_LIGHT_LEVEL = 14;

    private static boolean active;
    private static ClientLevel injectedLevel;
    private static BlockPos injectedPos;
    private static BlockState replacedState;

    private ClientWardLightData() {
    }

    public static void setActive(boolean active) {
        ClientWardLightData.active = active;
        if (!active) {
            clearInjectedLight();
        }
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (minecraft.player == null || level == null) {
            forgetInjectedLight();
            return;
        }

        if (!active) {
            clearInjectedLight();
            return;
        }

        // A dimension/world change invalidates any position stored for the previous
        // ClientLevel. That old ClientLevel is being discarded, so do not write to it.
        if (injectedLevel != null && injectedLevel != level) {
            forgetInjectedLight();
        }

        BlockPos desired = findLightCell(level, minecraft.player.blockPosition());
        if (desired == null) {
            clearInjectedLight();
            return;
        }

        // Nothing to do while the player remains in the same block. If a server chunk
        // update happened to overwrite our local LIGHT block, simply re-inject it.
        if (level == injectedLevel && desired.equals(injectedPos)) {
            BlockState current = level.getBlockState(desired);
            if (isOurInjectedLight(current)) {
                return;
            }
            if (!current.isAir()) {
                forgetInjectedLight();
                return;
            }
            replacedState = current;
            placeClientLight(level, desired);
            return;
        }

        BlockState current = level.getBlockState(desired);
        if (!current.isAir()) {
            clearInjectedLight();
            return;
        }

        // Make-before-break: place the new light first, then remove the old one, so the
        // area is never left without a light source for a lighting update (no flicker
        // while walking from block to block).
        ClientLevel oldLevel = injectedLevel;
        BlockPos oldPos = injectedPos;
        BlockState oldReplaced = replacedState;

        injectedLevel = level;
        injectedPos = desired.immutable();
        replacedState = current;
        placeClientLight(level, injectedPos);

        if (oldLevel == level && oldPos != null && !oldPos.equals(injectedPos)
                && isOurInjectedLight(level.getBlockState(oldPos))) {
            level.setBlock(oldPos, oldReplaced == null ? Blocks.AIR.defaultBlockState() : oldReplaced, 3);
            level.getLightEngine().checkBlock(oldPos);
        }
    }

    /**
     * Prefer the player's feet, then head, then the four horizontal neighbours. This
     * avoids replacing any real client block and still gives the effect a reliable air
     * cell in normal rooms, caves and Air Bubble interiors.
     */
    private static BlockPos findLightCell(ClientLevel level, BlockPos playerPos) {
        BlockPos[] candidates = new BlockPos[] {
                playerPos,
                playerPos.above(),
                playerPos.north(),
                playerPos.south(),
                playerPos.east(),
                playerPos.west(),
                playerPos.above(2)
        };

        for (BlockPos candidate : candidates) {
            if (candidate.equals(injectedPos) && level == injectedLevel) {
                BlockState state = level.getBlockState(candidate);
                if (isOurInjectedLight(state) || state.isAir()) {
                    return candidate;
                }
            } else if (level.getBlockState(candidate).isAir()) {
                return candidate;
            }
        }
        return null;
    }

    private static void placeClientLight(ClientLevel level, BlockPos pos) {
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, WARD_LIGHT_LEVEL);
        level.setBlock(pos, light, 3);
        level.getLightEngine().checkBlock(pos);
    }

    private static void clearInjectedLight() {
        if (injectedLevel == null || injectedPos == null) {
            forgetInjectedLight();
            return;
        }

        // Never overwrite a real server/client update that replaced our synthetic light.
        if (isOurInjectedLight(injectedLevel.getBlockState(injectedPos))) {
            BlockState restore = replacedState == null ? Blocks.AIR.defaultBlockState() : replacedState;
            injectedLevel.setBlock(injectedPos, restore, 3);
            injectedLevel.getLightEngine().checkBlock(injectedPos);
        }
        forgetInjectedLight();
    }

    private static boolean isOurInjectedLight(BlockState state) {
        return state.is(Blocks.LIGHT)
                && state.hasProperty(LightBlock.LEVEL)
                && state.getValue(LightBlock.LEVEL) == WARD_LIGHT_LEVEL;
    }

    private static void forgetInjectedLight() {
        injectedLevel = null;
        injectedPos = null;
        replacedState = null;
    }
}
