package com.ourmagic.network;

import com.ourmagic.OurMagic;
import com.ourmagic.mana.PlayerMana;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "18";
    private static int packetId;

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(OurMagic.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL_VERSION)
            .clientAcceptedVersions(PROTOCOL_VERSION::equals)
            .serverAcceptedVersions(PROTOCOL_VERSION::equals)
            .simpleChannel();

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(CulinaryQueryPacket.class,packetId++,NetworkDirection.PLAY_TO_SERVER).encoder(CulinaryQueryPacket::encode).decoder(CulinaryQueryPacket::decode).consumerMainThread(CulinaryQueryPacket::handle).add();
        CHANNEL.messageBuilder(CulinaryDataPacket.class,packetId++,NetworkDirection.PLAY_TO_CLIENT).encoder(CulinaryDataPacket::encode).decoder(CulinaryDataPacket::decode).consumerMainThread(CulinaryDataPacket::handle).add();
        CHANNEL.messageBuilder(GrimoireTravelSelectPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GrimoireTravelSelectPacket::encode).decoder(GrimoireTravelSelectPacket::decode)
                .consumerMainThread(GrimoireTravelSelectPacket::handle).add();
        CHANNEL.messageBuilder(GrimoireRealmPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GrimoireRealmPacket::encode).decoder(GrimoireRealmPacket::decode)
                .consumerMainThread(GrimoireRealmPacket::handle).add();
        CHANNEL.messageBuilder(GrimoireJournalPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GrimoireJournalPacket::encode).decoder(GrimoireJournalPacket::decode)
                .consumerMainThread(GrimoireJournalPacket::handle).add();
        CHANNEL.messageBuilder(GrimoireResearchTargetPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GrimoireResearchTargetPacket::encode).decoder(GrimoireResearchTargetPacket::decode)
                .consumerMainThread(GrimoireResearchTargetPacket::handle).add();
        CHANNEL.messageBuilder(RitualMarkingsPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RitualMarkingsPacket::encode).decoder(RitualMarkingsPacket::decode)
                .consumerMainThread(RitualMarkingsPacket::handle).add();
        CHANNEL.messageBuilder(RitualDrawingPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RitualDrawingPacket::encode).decoder(RitualDrawingPacket::decode)
                .consumerMainThread(RitualDrawingPacket::handle).add();
        CHANNEL.messageBuilder(ManaSyncPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ManaSyncPacket::encode)
                .decoder(ManaSyncPacket::decode)
                .consumerMainThread(ManaSyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(UpgradeSpellPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UpgradeSpellPacket::encode)
                .decoder(UpgradeSpellPacket::decode)
                .consumerMainThread(UpgradeSpellPacket::handle)
                .add();
        CHANNEL.messageBuilder(CraftSpellPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CraftSpellPacket::encode)
                .decoder(CraftSpellPacket::decode)
                .consumerMainThread(CraftSpellPacket::handle)
                .add();
        CHANNEL.messageBuilder(CraftWardPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CraftWardPacket::encode)
                .decoder(CraftWardPacket::decode)
                .consumerMainThread(CraftWardPacket::handle)
                .add();
        CHANNEL.messageBuilder(FocusCastPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FocusCastPacket::encode)
                .decoder(FocusCastPacket::decode)
                .consumerMainThread(FocusCastPacket::handle)
                .add();
        CHANNEL.messageBuilder(ChantingPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChantingPacket::encode)
                .decoder(ChantingPacket::decode)
                .consumerMainThread(ChantingPacket::handle)
                .add();
        CHANNEL.messageBuilder(WandSelectSpellPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WandSelectSpellPacket::encode)
                .decoder(WandSelectSpellPacket::decode)
                .consumerMainThread(WandSelectSpellPacket::handle)
                .add();
        CHANNEL.messageBuilder(GrimoireSelectSpellPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GrimoireSelectSpellPacket::encode)
                .decoder(GrimoireSelectSpellPacket::decode)
                .consumerMainThread(GrimoireSelectSpellPacket::handle)
                .add();
        CHANNEL.messageBuilder(PlayerUpgradePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PlayerUpgradePacket::encode)
                .decoder(PlayerUpgradePacket::decode)
                .consumerMainThread(PlayerUpgradePacket::handle)
                .add();
        CHANNEL.messageBuilder(ScryMarksPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ScryMarksPacket::encode)
                .decoder(ScryMarksPacket::decode)
                .consumerMainThread(ScryMarksPacket::handle)
                .add();
        CHANNEL.messageBuilder(ScrySelectPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ScrySelectPacket::encode)
                .decoder(ScrySelectPacket::decode)
                .consumerMainThread(ScrySelectPacket::handle)
                .add();
        CHANNEL.messageBuilder(ScryStatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ScryStatePacket::encode)
                .decoder(ScryStatePacket::decode)
                .consumerMainThread(ScryStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(ScryCommandPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ScryCommandPacket::encode)
                .decoder(ScryCommandPacket::decode)
                .consumerMainThread(ScryCommandPacket::handle)
                .add();
        CHANNEL.messageBuilder(WardCoreDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WardCoreDataPacket::encode)
                .decoder(WardCoreDataPacket::decode)
                .consumerMainThread(WardCoreDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(WardCoreControlPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WardCoreControlPacket::encode)
                .decoder(WardCoreControlPacket::decode)
                .consumerMainThread(WardCoreControlPacket::handle)
                .add();
        CHANNEL.messageBuilder(WardLightStatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WardLightStatePacket::encode)
                .decoder(WardLightStatePacket::decode)
                .consumerMainThread(WardLightStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(CamouflageSyncPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CamouflageSyncPacket::encode)
                .decoder(CamouflageSyncPacket::decode)
                .consumerMainThread(CamouflageSyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(IllusionDecoyPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(IllusionDecoyPacket::encode)
                .decoder(IllusionDecoyPacket::decode)
                .consumerMainThread(IllusionDecoyPacket::handle)
                .add();
        CHANNEL.messageBuilder(StunStatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StunStatePacket::encode)
                .decoder(StunStatePacket::decode)
                .consumerMainThread(StunStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(MagicLinkHudQueryPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MagicLinkHudQueryPacket::encode)
                .decoder(MagicLinkHudQueryPacket::decode)
                .consumerMainThread(MagicLinkHudQueryPacket::handle)
                .add();
        CHANNEL.messageBuilder(MagicLinkHudDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MagicLinkHudDataPacket::encode)
                .decoder(MagicLinkHudDataPacket::decode)
                .consumerMainThread(MagicLinkHudDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(TeleportPortalDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TeleportPortalDataPacket::encode)
                .decoder(TeleportPortalDataPacket::decode)
                .consumerMainThread(TeleportPortalDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(TeleportPortalUpdatePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TeleportPortalUpdatePacket::encode)
                .decoder(TeleportPortalUpdatePacket::decode)
                .consumerMainThread(TeleportPortalUpdatePacket::handle)
                .add();
        CHANNEL.messageBuilder(TeleportPortalBeamPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TeleportPortalBeamPacket::encode)
                .decoder(TeleportPortalBeamPacket::decode)
                .consumerMainThread(TeleportPortalBeamPacket::handle)
                .add();
        CHANNEL.messageBuilder(QuantumStorageExtractPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(QuantumStorageExtractPacket::encode)
                .decoder(QuantumStorageExtractPacket::decode)
                .consumerMainThread(QuantumStorageExtractPacket::handle)
                .add();
        CHANNEL.messageBuilder(QuantumStorageQueryPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(QuantumStorageQueryPacket::encode)
                .decoder(QuantumStorageQueryPacket::decode)
                .consumerMainThread(QuantumStorageQueryPacket::handle)
                .add();
        CHANNEL.messageBuilder(QuantumStorageDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(QuantumStorageDataPacket::encode)
                .decoder(QuantumStorageDataPacket::decode)
                .consumerMainThread(QuantumStorageDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(QuantumStorageInsertPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(QuantumStorageInsertPacket::encode)
                .decoder(QuantumStorageInsertPacket::decode)
                .consumerMainThread(QuantumStorageInsertPacket::handle)
                .add();
        CHANNEL.messageBuilder(ArcaneQuarryControlPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ArcaneQuarryControlPacket::encode)
                .decoder(ArcaneQuarryControlPacket::decode)
                .consumerMainThread(ArcaneQuarryControlPacket::handle)
                .add();
        CHANNEL.messageBuilder(UtilityTransferPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UtilityTransferPacket::encode)
                .decoder(UtilityTransferPacket::decode)
                .consumerMainThread(UtilityTransferPacket::handle)
                .add();
    }

    public static void syncMana(ServerPlayer player, PlayerMana mana) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ManaSyncPacket(mana.mana(), mana.maxMana(), mana.regen(),
                mana.magicLevel(), mana.magicXp(), mana.magicXpToNextLevel(), mana.magicPoints()));
    }

    public static void sendScryMarks(ServerPlayer player, java.util.List<ScryMarksPacket.Entry> entries) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScryMarksPacket(entries));
    }

    public static void syncScryState(ServerPlayer player, boolean active, String targetName, int targetIndex, int targetCount, int ticksRemaining) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScryStatePacket(active, targetName, targetIndex, targetCount, ticksRemaining));
    }

    public static void syncWardLight(ServerPlayer player, boolean active) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WardLightStatePacket(active));
    }

    public static void syncCamouflage(ServerLevel level, java.util.List<CamouflageSyncPacket.Zone> zones) {
        CamouflageSyncPacket packet = new CamouflageSyncPacket(level.dimension().location().toString(), zones);
        for (ServerPlayer player : level.players()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    public static void syncStunState(ServerPlayer player, boolean active) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StunStatePacket(active));
    }

    public static void sendIllusionDecoy(ServerLevel level, Vec3 position, IllusionDecoyPacket packet) {
        double maxDistanceSqr = 128.0D * 128.0D;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(position) <= maxDistanceSqr) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
        }
    }
}
