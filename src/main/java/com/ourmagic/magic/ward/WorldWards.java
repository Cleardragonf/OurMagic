package com.ourmagic.magic.ward;

import com.mojang.authlib.GameProfile;
import com.ourmagic.OurMagic;
import com.ourmagic.block.WardBoundaryBlock;
import com.ourmagic.block.WardBlock;
import com.ourmagic.block.entity.WardCamouflageBlockEntity;
import com.ourmagic.block.entity.WardStoneBlockEntity;
import com.ourmagic.block.entity.MagicBatteryBlockEntity;
import com.ourmagic.magic.Spell;
import com.ourmagic.magic.SpellInstance;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.magic.energy.MagicEnergyType;
import com.ourmagic.magic.spell.payloads.PayloadEffect;
import com.ourmagic.magic.spell.runtime.MagicAllies;
import com.ourmagic.magic.spell.runtime.MagicStatusEffects;
import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import com.ourmagic.mana.PlayerMana;
import com.ourmagic.network.ModNetwork;
import com.ourmagic.network.CamouflageSyncPacket;
import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModItems;
import com.ourmagic.util.PlayerTitles;
import com.ourmagic.wand.WandData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID)
public class WorldWards extends SavedData {
    private static final String DATA_NAME = OurMagic.MOD_ID + "_world_wards";
    private static final int MAX_SPACES = 32768;
    private static final int TRIGGER_COOLDOWN_TICKS = 20;
    private static final int ENVIRONMENT_SCAN_PER_TICK = 256;
    private static final int CAMOUFLAGE_BLEND_RADIUS = 5;
    private static final int CAMOUFLAGE_MAX_RISE = 12;
    private static final int PASSIVE_DRAIN_INTERVAL_TICKS = 20;
    private static final float WARD_LEVEL_COST_STEP = 0.30F;
    private static final float WARD_LEVEL_POWER_STEP = 0.12F;
    private static final Direction[] AIR_BUBBLE_SURFACE_DIRECTIONS = Direction.values();
    private static final String ANTI_EXPLOSION_PAYLOAD = "anti_explosion";
    private static final String ANTI_MAGIC_PAYLOAD = "anti_magic";
    private static final String AIR_BUBBLE_PAYLOAD = "air_bubble";
    private static final String ANTI_GRIEF_PAYLOAD = "anti_grief";
    private static final String ANTI_PROJECTILE_PAYLOAD = "anti_projectile";
    private static final String ANTI_TELEPORT_PAYLOAD = "anti_teleport";
    private static final String ANTI_SUMMON_PAYLOAD = "anti_summon";
    private static final String ITEM_GUARD_PAYLOAD = "item_guard";
    private static final String STORAGE_LOCK_PAYLOAD = "storage_lock";
    private static final String WEATHER_PAYLOAD = "weather";
    private static final Set<String> PASSIVE_WARD_PAYLOADS = Set.of(
            "ward",
            "alarm",
            "anti_decay",
            "anti_explosion",
            "anti_fire",
            "anti_grief",
            "anti_magic",
            "anti_projectile",
            "anti_summon",
            "anti_teleport",
            "anti_water",
            "air",
            "air_bubble",
            "camouflage",
            "cleanse",
            "dark",
            "dispel",
            "entry_filter",
            "fertility",
            "freeze",
            "grow",
            "item_guard",
            "light",
            "lockdown",
            "mana_drain",
            "reflect_projectile",
            "reveal",
            "sanctuary",
            "stasis",
            "storage_lock",
            "temporal",
            "thaw",
            "weakening",
            "weather"
    );
    private static final Set<String> LEVELABLE_ENVIRONMENTAL_PAYLOADS = Set.of(
            "alarm", "anti_decay", "anti_fire", "anti_water", "dark", "fertility", "freeze", "grow",
            "light", "lockdown", "mana_drain", "sanctuary", "stasis", "temporal", "thaw",
            "weakening", "weather"
    );
    private static final String PROJECTILE_REFLECT_TAG = "OurMagicReflectedWard";
    private final Map<Long, UUID> villageShrines = new HashMap<>();
    private final List<ActiveWard> wards = new ArrayList<>();
    private final Map<Long, WardTerritory> territories = new HashMap<>();
    private final Map<Long, Long> perimeterLinks = new HashMap<>();
    private final Set<UUID> playersInLightWards = new HashSet<>();

    /** Supply registered village guardians without draining private player cores. */
    public static boolean supplyVillageGuardian(ServerLevel level, BlockPos barracks, BlockPos guardian, int cost) {
        if (cost <= 0) return false;
        WorldWards data = get(level);
        for (var entry : data.villageShrines.entrySet()) {
            BlockPos anchor = BlockPos.of(entry.getKey());
            WardTerritory territory = data.territories.get(entry.getKey());
            if (territory == null || !entry.getValue().equals(territory.owner)
                    || !territory.spaces.contains(barracks.asLong())
                    || !territory.spaces.contains(guardian.asLong())
                    || !level.hasChunkAt(anchor)) continue;
            var stone = WardStoneBlockEntity.getOrCreate(level, anchor);
            if (stone.isPresent() && stone.get().magicFlow(MagicEnergyType.ARCANE) >= 500 + cost
                    && stone.get().consumeMagicFlow(MagicEnergyType.ARCANE, cost, false)) return true;
        }
        return false;
    }

    public static WorldWards get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(WorldWards::load, WorldWards::new, DATA_NAME);
    }

    /**
     * Reserves an unclaimed core for a settlement. The settlement UUID is
     * independent of individual villagers and persists in the existing owner tag.
     * Does not install modules, supply energy, or overwrite player ownership.
     */
    public static ApplyResult reserveVillageCore(ServerLevel level, BlockPos anchor, UUID settlementId) {
        if (settlementId == null || !level.hasChunkAt(anchor)) {
            return new ApplyResult(false, "Invalid or unloaded village core.");
        }
        var core = WardStoneBlockEntity.findMultiblock(level, anchor);
        if (core.isEmpty()) {
            return new ApplyResult(false, "There is no Ward Stone at that position.");
        }
        WorldWards data = get(level);
        BlockPos master = core.get().master();
        WardTerritory existing = data.territories.get(master.asLong());
        if (existing != null && existing.owner != null && !settlementId.equals(existing.owner)) {
            return new ApplyResult(false, "Ward Core already has an owner.");
        }
        if (data.wards.stream().anyMatch(ward -> core.get().contains(ward.anchor)
                && !settlementId.equals(ward.owner))) {
            return new ApplyResult(false, "Ward Core already has owned modules.");
        }
        data.ensureTerritory(level, master, settlementId);
        return new ApplyResult(true, "Village Ward Core reserved.");
    }

    /**
     * Explicit bootstrap hook for a settlement's standard defensive modules.
     * Repeated calls preserve installed modules and never grant free energy.
     * Call on the server thread after the physical core has been placed.
     */
    /** Configure a village boundary without stealing another core's perimeter stones. */
    public static ApplyResult configureVillageBoundary(ServerLevel level, BlockPos anchor, UUID settlementId, List<BlockPos> points) {
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = data.territories.get(master.asLong());
        if (settlementId == null || territory == null || !settlementId.equals(territory.owner)
                || !settlementId.equals(data.villageShrines.get(master.asLong()))) {
            return new ApplyResult(false, "Not a registered village shrine.");
        }
        if (points.size() < 3 || points.size() > 16 || new HashSet<>(points).size() != points.size()) {
            return new ApplyResult(false, "Provide 3 to 16 distinct perimeter stones.");
        }
        for (BlockPos point : points) {
            if (!level.hasChunkAt(point) || !level.getBlockState(point).is(ModBlocks.WARD_PERIMETER_STONE.get())
                    || Math.abs((long) point.getX() - master.getX()) > 16
                    || Math.abs((long) point.getZ() - master.getZ()) > 16
                    || data.perimeterLinks.getOrDefault(point.asLong(), master.asLong()) != master.asLong()) {
                return new ApplyResult(false, "Invalid or already linked perimeter stone.");
            }
        }
        Map<Long, Long> previous = new HashMap<>(data.perimeterLinks);
        TerritoryShape previousShape = territory.shape;
        boolean previousLegacy = territory.legacyGeometry;
        data.perimeterLinks.entrySet().removeIf(e -> e.getValue() == master.asLong());
        for (BlockPos point : points) data.perimeterLinks.put(point.asLong(), master.asLong());
        territory.shape = TerritoryShape.CUSTOM;
        territory.legacyGeometry = false;
        territory.needsRefresh = true;
        if (!data.refreshTerritory(level, territory)) {
            data.perimeterLinks.clear();
            data.perimeterLinks.putAll(previous);
            territory.shape = previousShape;
            territory.legacyGeometry = previousLegacy;
            territory.needsRefresh = true;
            data.refreshTerritory(level, territory);
            data.rebindModulesToTerritory(master, territory);
            return new ApplyResult(false, "Boundary must surround the core and fit the ward volume limit.");
        }
        data.rebindModulesToTerritory(master, territory);
        data.setDirty();
        return new ApplyResult(true, "Village perimeter linked: " + territory.spaces.size() + " protected blocks.");
    }

    public static ApplyResult enableVillageShrine(ServerLevel level, BlockPos anchor, UUID settlementId) {
        ApplyResult result = reserveVillageCore(level, anchor, settlementId);
        if (!result.success()) return result;
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        data.villageShrines.put(master.asLong(), settlementId);
        data.setDirty();
        return new ApplyResult(true, "Village shrine recharge enabled.");
    }

    private void tickVillageShrines(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) return;
        for (var entry : List.copyOf(villageShrines.entrySet())) {
            BlockPos anchor = BlockPos.of(entry.getKey());
            if (!level.hasChunkAt(anchor)) continue;
            WardTerritory territory = territories.get(entry.getKey());
            if (!level.getBlockState(anchor).is(ModBlocks.WARD_STONE.get())
                    || territory == null || !entry.getValue().equals(territory.owner)) {
                villageShrines.remove(entry.getKey());
                setDirty();
                continue;
            }
            var stone = WardStoneBlockEntity.getOrCreate(level, anchor);
            if (stone.isEmpty() || !normalizeAnchorOrSelf(level, anchor).equals(anchor)) continue;
            // Prototype natural recharge: limited to 20 units per type per second,
            // and never raises a core above the shrine's 2,000-unit reserve.
            for (MagicEnergyType type : MagicEnergyType.values()) {
                int amount = Math.min(20, 2000 - stone.get().magicFlow(type));
                if (amount > 0) stone.get().receiveMagicFlow(type, amount, false);
            }
            boolean hasSanctuary = wards.stream().anyMatch(w -> w.anchor.equals(anchor)
                    && w.spellKey.equals("ward+sanctuary@ward_any"));
            boolean hasWeakening = wards.stream().anyMatch(w -> w.anchor.equals(anchor)
                    && w.spellKey.equals("ward+weakening@ward_hostile"));
            if (!hasSanctuary || !hasWeakening) initializeVillageDefense(level, anchor, entry.getValue());
        }
    }

    public static ApplyResult initializeVillageDefense(ServerLevel level, BlockPos anchor, UUID settlementId) {
        ApplyResult reservation = reserveVillageCore(level, anchor, settlementId);
        if (!reservation.success()) {
            return reservation;
        }
        WorldWards data = get(level);
        var core = WardStoneBlockEntity.findMultiblock(level, anchor).orElseThrow();
        data.migrateWardCore(level, core);
        BlockPos master = core.master();
        WardTerritory territory = data.ensureTerritory(level, master, settlementId);
        if (!settlementId.equals(territory.owner) || !data.refreshTerritory(level, territory)) {
            return new ApplyResult(false, "Village ward territory is invalid.");
        }
        var stone = WardStoneBlockEntity.getOrCreate(level, master).orElseThrow();
        List<ActiveWard> pending = new ArrayList<>();
        for (String key : List.of("ward+sanctuary@ward_any", "ward+weakening@ward_hostile")) {
            Spell spell = SpellRegistry.get(key);
            if (spell == null) {
                return new ApplyResult(false, "Missing village defense spell: " + key);
            }
            if (data.wards.stream().anyMatch(ward -> ward.anchor.equals(master) && ward.spellKey.equals(key))) {
                continue;
            }
            ActiveWard module = new ActiveWard(master.immutable(), settlementId, key,
                    spell.displayName(), territory, new HashSet<>(), true, 1);
            var missing = missingManaRequirement(stone, wardStartupCosts(module, SpellRegistry.payloadParts(key)));
            if (missing.isPresent()) {
                return new ApplyResult(false, "Village core requires " + missing.get() + ".");
            }
            pending.add(module);
        }
        if (data.countWardsAt(master) + pending.size() > stone.wardSlots()) {
            return new ApplyResult(false, "Not enough village ward module slots.");
        }
        data.wards.addAll(pending);
        data.setDirty();
        return new ApplyResult(true, "Village defense modules initialized.");
    }

    public static ApplyResult apply(ServerLevel level, BlockPos anchor, ServerPlayer owner, SpellInstance spell) {
        Spell registered = SpellRegistry.get(spell.key());
        if (registered == null || !SpellRegistry.payloadParts(spell.key()).contains("ward")) {
            return new ApplyResult(false, "That spell is not a ward.");
        }
        if (SpellRegistry.payloadEffectsExcluding(spell.key(), "ward").isEmpty()) {
            return new ApplyResult(false, "Territory wards need a ward spell combined with another effect.");
        }
        Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, anchor);
        if (core.isEmpty()) {
            return new ApplyResult(false, "There is no Ward Stone at that position.");
        }

        WorldWards data = get(level);
        data.migrateWardCore(level, core.get());
        BlockPos masterAnchor = core.get().master();
        Optional<WardStoneBlockEntity> wardStone = WardStoneBlockEntity.getOrCreate(level, masterAnchor);
        if (wardStone.isEmpty()) {
            return new ApplyResult(false, "There is no Ward Stone at that position.");
        }

        WardTerritory territory = data.ensureTerritory(level, masterAnchor, owner.getUUID());
        if (!data.canManage(level, territory, owner)) {
            return new ApplyResult(false, "This Ward Core belongs to another player.");
        }
        if (!data.refreshTerritory(level, territory)) {
            return new ApplyResult(false, territory.shape == TerritoryShape.CUSTOM
                    ? "Custom territory needs at least three linked Ward Perimeter Stones surrounding the Ward Core."
                    : "The configured ward territory is too large or invalid.");
        }

        int wardSlots = wardStone.get().wardSlots();
        int activeAtAnchor = data.countWardsAt(masterAnchor);
        List<String> payloadKeys = SpellRegistry.payloadParts(spell.key());
        int existingLevel = data.wards.stream()
                .filter(ward -> ward.anchor.equals(masterAnchor) && ward.spellKey.equals(spell.key()))
                .mapToInt(ward -> ward.level)
                .findFirst()
                .orElse(1);
        ActiveWard appliedWard = new ActiveWard(masterAnchor.immutable(), owner.getUUID(), spell.key(), spell.displayName(), territory, new HashSet<>(), true, existingLevel);
        Map<MagicEnergyType, Integer> startupCosts = wardStartupCosts(appliedWard, payloadKeys);
        Optional<String> missingRequirement = missingManaRequirement(wardStone.get(), startupCosts);
        if (missingRequirement.isPresent()) {
            return new ApplyResult(false, "This ward requires at least " + missingRequirement.get() + " in the Ward Core.");
        }
        for (int i = 0; i < data.wards.size(); i++) {
            ActiveWard ward = data.wards.get(i);
            if (!ward.anchor.equals(masterAnchor) || !ward.spellKey.equals(spell.key())) {
                continue;
            }
            if (usesGeneratedShell(ward.spellKey)) {
                removeWardInfrastructure(level, ward);
            }
            data.wards.set(i, appliedWard);
            data.setDirty();
            return new ApplyResult(true, "Updated " + spell.displayName() + " module across " + territory.spaces.size()
                    + " territory blocks. Modules: " + activeAtAnchor + "/" + wardSlots + ". " + costSummary(appliedWard, payloadKeys));
        }
        if (activeAtAnchor >= wardSlots) {
            return new ApplyResult(false, "This Ward Core has " + wardSlots + " module slots and they are full. Add another touching Ward Stone for +1 slot and more range/capacity.");
        }
        data.wards.add(appliedWard);
        data.setDirty();
        return new ApplyResult(true, "Installed " + spell.displayName() + " as a " + WardRules.categoryFor(spell.key()).toLowerCase(java.util.Locale.ROOT)
                + " module across " + territory.spaces.size() + " territory blocks. Modules: " + (activeAtAnchor + 1) + "/" + wardSlots + ". " + costSummary(appliedWard, payloadKeys));
    }

    public static boolean clear(ServerLevel level, BlockPos anchor) {
        WorldWards data = get(level);
        BlockPos masterAnchor = data.normalizeAnchorOrSelf(level, anchor);
        boolean removed = data.wards.removeIf(ward -> {
            boolean matched = ward.anchor.equals(masterAnchor);
            if (matched && usesGeneratedShell(ward.spellKey)) {
                removeWardInfrastructure(level, ward);
            }
            return matched;
        });
        if (removed) {
            data.setDirty();
            data.syncCamouflageState(level, true);
        }
        return removed;
    }

    /**
     * Removes all persistent state owned by this exact Ward Core anchor. This is
     * used when the physical anchor block is broken. The /ward clear-style path
     * above intentionally removes modules only and preserves the core's shape,
     * radius and tuner links.
     */
    public static boolean destroyCore(ServerLevel level, BlockPos anchor) {
        WorldWards data = get(level);
        long anchorKey = anchor.asLong();
        WardTerritory territory = data.territories.get(anchorKey);
        boolean ownsPersistentCore = territory != null || data.wards.stream().anyMatch(ward -> ward.anchor.equals(anchor));
        if (!ownsPersistentCore) {
            return false;
        }

        List<ActiveWard> removedModules = data.wards.stream()
                .filter(ward -> ward.anchor.equals(anchor))
                .toList();
        for (ActiveWard ward : removedModules) {
            if (usesGeneratedShell(ward.spellKey)) {
                removeWardInfrastructure(level, ward);
            }
        }
        data.wards.removeIf(ward -> ward.anchor.equals(anchor));
        data.territories.remove(anchorKey);
        data.villageShrines.remove(anchorKey);
        data.perimeterLinks.entrySet().removeIf(entry -> entry.getValue() == anchorKey);
        data.setDirty();
        data.syncCamouflageState(level, true);
        return true;
    }

    public static ApplyResult linkPerimeter(ServerLevel level, BlockPos anchor, BlockPos perimeter) {
        Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, anchor);
        if (core.isEmpty()) {
            return new ApplyResult(false, "There is no Ward Stone at " + anchor.toShortString() + ".");
        }
        WorldWards data = get(level);
        data.migrateWardCore(level, core.get());
        BlockPos masterAnchor = core.get().master();
        if (!level.getBlockState(perimeter).is(ModBlocks.WARD_PERIMETER_STONE.get()) && !data.perimeterLinks.containsKey(perimeter.asLong())) {
            return new ApplyResult(false, "There is no Ward Perimeter Stone at " + perimeter.toShortString() + ".");
        }

        Long previousAnchor = data.perimeterLinks.get(perimeter.asLong());
        if (previousAnchor != null && previousAnchor != masterAnchor.asLong()) {
            BlockPos previousMaster = data.normalizeAnchorOrSelf(level, BlockPos.of(previousAnchor));
            data.wards.stream()
                    .filter(ward -> ward.anchor.equals(previousMaster) && usesGeneratedShell(ward.spellKey))
                    .forEach(ward -> removeWardInfrastructure(level, ward));
        }
        data.perimeterLinks.put(perimeter.asLong(), masterAnchor.asLong());
        WardTerritory linkedTerritory = data.territories.get(masterAnchor.asLong());
        if (linkedTerritory != null) {
            linkedTerritory.legacyGeometry = false;
            linkedTerritory.needsRefresh = true;
        }
        if (previousAnchor != null && previousAnchor != masterAnchor.asLong()) {
            data.refreshActiveWardVolume(level, data.normalizeAnchorOrSelf(level, BlockPos.of(previousAnchor)));
        }
        data.refreshActiveWardVolume(level, masterAnchor);
        data.setDirty();
        WardTerritory territory = data.ensureTerritory(level, masterAnchor, null);
        if (territory.shape != TerritoryShape.CUSTOM) {
            return new ApplyResult(true, "Linked perimeter stone to Ward Core. It will be used when the core is switched to Custom territory mode.");
        }
        Optional<ComputedArea> area = computeArea(level, masterAnchor);
        String suffix = area.map(computedArea -> " Custom territory: " + computedArea.spaces().size() + " blocks.")
                .orElse(" Add at least three linked perimeter stones surrounding the core.");
        return new ApplyResult(true, "Linked perimeter stone to Ward Core." + suffix);
    }

    public static boolean unlinkPerimeter(ServerLevel level, BlockPos perimeter) {
        WorldWards data = get(level);
        Long anchor = data.perimeterLinks.get(perimeter.asLong());
        boolean removed = anchor != null;
        if (removed) {
            BlockPos masterAnchor = data.normalizeAnchorOrSelf(level, BlockPos.of(anchor));
            data.wards.stream()
                    .filter(ward -> ward.anchor.equals(masterAnchor) && usesGeneratedShell(ward.spellKey))
                    .forEach(ward -> removeWardInfrastructure(level, ward));
            data.perimeterLinks.remove(perimeter.asLong());
            WardTerritory territory = data.territories.get(masterAnchor.asLong());
            if (territory != null) {
                territory.legacyGeometry = false;
                territory.needsRefresh = true;
            }
            data.refreshActiveWardVolume(level, masterAnchor);
            data.setDirty();
        }
        return removed;
    }

    public static Optional<String> describe(ServerLevel level, BlockPos anchor) {
        WorldWards data = get(level);
        BlockPos masterAnchor = data.normalizeAnchorOrSelf(level, anchor);
        Optional<WardStoneBlockEntity> stone = WardStoneBlockEntity.getOrCreate(level, masterAnchor);
        if (stone.isEmpty()) {
            return Optional.empty();
        }
        WardTerritory territory = data.ensureTerritory(level, masterAnchor, null);
        data.refreshTerritory(level, territory);
        List<ActiveWard> anchoredWards = data.wards.stream().filter(ward -> ward.anchor.equals(masterAnchor)).toList();
        Map<MagicEnergyType, Integer> passiveCosts = aggregateWardCosts(anchoredWards, true);
        Map<MagicEnergyType, Integer> activeCosts = aggregateWardCosts(anchoredWards, false);
        String names = anchoredWards.isEmpty() ? "none" : anchoredWards.stream()
                .map(ward -> ward.displayName + " Lv." + ward.level + (ward.enabled ? "" : " [off]")).collect(java.util.stream.Collectors.joining(", "));
        return Optional.of("Ward Core " + territory.shape.name().toLowerCase(java.util.Locale.ROOT) + " r" + territory.radius
                + (territory.valid ? " / " + territory.spaces.size() + " blocks" : " / incomplete")
                + ", Mana " + stone.get().magicFlow() + "/" + stone.get().magicFlowCapacity() + " total"
                + ", " + stone.get().multiblockSize() + " stones, " + anchoredWards.size() + "/" + stone.get().wardSlots()
                + " modules, passive " + formatManaCosts(passiveCosts, "/s")
                + ", active up to " + formatManaCosts(activeCosts, "/use") + ": " + names);
    }

    public static Optional<HudSummary> hudSummary(ServerLevel level, BlockPos target, Optional<BlockPos> selectedAnchor) {
        WorldWards data = get(level);
        boolean wardStone = level.getBlockState(target).is(ModBlocks.WARD_STONE.get());
        boolean perimeterStone = level.getBlockState(target).is(ModBlocks.WARD_PERIMETER_STONE.get());
        Long linkedAnchor = data.perimeterLinks.get(target.asLong());

        if (wardStone) {
            Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, target);
            if (core.isEmpty()) {
                return Optional.empty();
            }
            data.migrateWardCore(level, core.get());
            BlockPos master = core.get().master();
            int active = data.countWardsAt(master);
            List<String> lines = new ArrayList<>();
            WardTerritory territory = data.ensureTerritory(level, master, null);
            data.refreshTerritory(level, territory);
            Optional<WardStoneBlockEntity> stone = WardStoneBlockEntity.getOrCreate(level, master);
            lines.add("Territory: " + territory.shape.name().toLowerCase(java.util.Locale.ROOT)
                    + " r" + territory.radius + (territory.valid ? " / " + territory.spaces.size() + " blocks" : " / incomplete"));
            stone.ifPresent(coreStone -> lines.add("Core: " + coreStone.multiblockSize() + " stones / " + active + "/" + coreStone.wardSlots() + " modules"));
            List<String> names = data.wardNamesAt(master);
            if (names.isEmpty()) {
                lines.add("Modules: none");
            } else {
                names.stream().limit(4).forEach(name -> lines.add("- " + name));
            }
            return Optional.of(new HudSummary("Ward Core", List.copyOf(lines), Optional.of(master)));
        }

        if (perimeterStone || linkedAnchor != null) {
            List<String> lines = new ArrayList<>();
            if (linkedAnchor == null) {
                lines.add("Linked: no");
            } else {
                BlockPos anchor = data.normalizeAnchorOrSelf(level, BlockPos.of(linkedAnchor));
                lines.add("Linked: " + anchor.toShortString());
                WardTerritory territory = data.territories.get(anchor.asLong());
                if (territory != null && territory.shape == TerritoryShape.CUSTOM) {
                    data.refreshTerritory(level, territory);
                    lines.add(territory.valid ? "Custom territory: " + territory.spaces.size() + " blocks" : "Custom territory: incomplete");
                } else {
                    lines.add("Saved for Custom territory mode");
                }
            }
            selectedAnchor.ifPresent(anchor -> {
                BlockPos normalized = data.normalizeAnchorOrSelf(level, anchor);
                lines.add("Selected: " + normalized.toShortString());
                boolean linkedToSelected = linkedAnchor != null && data.normalizeAnchorOrSelf(level, BlockPos.of(linkedAnchor)).equals(normalized);
                lines.add(linkedToSelected ? "Sneak-click to unlink" : "Click to link selected core");
            });
            return Optional.of(new HudSummary("Ward Perimeter", List.copyOf(lines), linkedAnchor == null ? selectedAnchor : Optional.of(BlockPos.of(linkedAnchor))));
        }

        if (selectedAnchor.isPresent()) {
            BlockPos anchor = data.normalizeAnchorOrSelf(level, selectedAnchor.get());
            Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, anchor);
            if (core.isEmpty()) {
                return Optional.of(new HudSummary("Ward Tuner", List.of("Stored Ward Stone is missing", "Click a Ward Stone to bind"), Optional.empty()));
            }
            BlockPos master = core.get().master();
            WardTerritory territory = data.ensureTerritory(level, master, null);
            data.refreshTerritory(level, territory);
            List<String> lines = new ArrayList<>();
            lines.add("Selected: " + master.toShortString());
            lines.add("Shape: " + territory.shape.name().toLowerCase(java.util.Locale.ROOT) + " / radius " + territory.radius);
            lines.add("Perimeters: " + linkedPerimeters(level, master).size() + " linked (Custom mode)");
            lines.add(territory.valid ? "Territory: " + territory.spaces.size() + " blocks" : "Territory: incomplete");
            lines.add("Click Ward Perimeter Stone to link");
            return Optional.of(new HudSummary("Ward Tuner", List.copyOf(lines), Optional.of(core.get().master())));
        }

        return Optional.empty();
    }

    public static Optional<HudSummary> magicFlowHudSummary(ServerLevel level, BlockPos target) {
        WorldWards data = get(level);
        Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, target);
        if (core.isEmpty()) {
            return Optional.empty();
        }
        data.migrateWardCore(level, core.get());
        BlockPos master = core.get().master();
        Optional<WardStoneBlockEntity> wardStoneEntity = WardStoneBlockEntity.getOrCreate(level, master);
        if (wardStoneEntity.isEmpty()) {
            return Optional.empty();
        }

        List<ActiveWard> activeWards = data.wards.stream()
                .filter(ward -> ward.anchor.equals(master))
                .toList();
        List<String> lines = new ArrayList<>();
        WardStoneBlockEntity wardStone = wardStoneEntity.get();
        for (MagicEnergyType type : MagicEnergyType.values()) {
            lines.add(progressLine(type.displayName() + " Mana", wardStone.magicFlow(type), wardStone.magicFlowCapacity(type)));
        }
        lines.add("Core: " + wardStone.multiblockSize() + " stones, " + activeWards.size() + "/" + wardStone.wardSlots() + " modules");

        if (activeWards.isEmpty()) {
            lines.add("No active ward drain");
            return Optional.of(new HudSummary("Ward Mana", List.copyOf(lines), Optional.empty()));
        }

        Map<MagicEnergyType, Integer> totalPassive = aggregateWardCosts(activeWards, true);
        Map<MagicEnergyType, Integer> totalActive = aggregateWardCosts(activeWards, false);
        lines.add("Passive: " + formatManaCosts(totalPassive, "/s"));
        lines.add("Active: up to " + formatManaCosts(totalActive, "/use"));
        return Optional.of(new HudSummary("Ward Mana", List.copyOf(lines), Optional.empty()));
    }

    public static boolean showOutline(ServerLevel level, BlockPos anchor) {
        WorldWards data = get(level);
        BlockPos masterAnchor = data.normalizeAnchorOrSelf(level, anchor);
        if (!level.getBlockState(masterAnchor).is(ModBlocks.WARD_STONE.get())) {
            return false;
        }
        WardTerritory territory = data.ensureTerritory(level, masterAnchor, null);
        if (!data.refreshTerritory(level, territory)) {
            return false;
        }
        drawTerritoryOutline(level, territory);
        return true;
    }

    public static ApplyResult setBiome(ServerLevel level, BlockPos anchor, ResourceLocation biomeId) {
        WorldWards data = get(level);
        BlockPos masterAnchor = data.normalizeAnchorOrSelf(level, anchor);
        if (!level.getBlockState(masterAnchor).is(ModBlocks.WARD_STONE.get())) {
            return new ApplyResult(false, "There is no Ward Core at that position.");
        }
        WardTerritory territory = data.ensureTerritory(level, masterAnchor, null);
        if (!data.refreshTerritory(level, territory) || territory.spaces.isEmpty()) {
            return new ApplyResult(false, "The Ward Core does not currently have a valid territory.");
        }

        ResourceKey<Biome> biomeKey = ResourceKey.create(Registries.BIOME, biomeId);
        Optional<Holder.Reference<Biome>> biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(biomeKey);
        if (biome.isEmpty()) {
            return new ApplyResult(false, "Unknown biome: " + biomeId);
        }

        int changed = setBiomeInSpaces(level, territory.spaces, biome.get());
        return new ApplyResult(changed > 0, "Changed " + changed + " biome cells inside the Ward Core territory to " + biomeId + ".");
    }

    public static Optional<CoreSnapshot> coreSnapshot(ServerLevel level, BlockPos anchor) {
        Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, anchor);
        if (core.isEmpty()) {
            return Optional.empty();
        }
        WorldWards data = get(level);
        data.migrateWardCore(level, core.get());
        BlockPos master = core.get().master();
        WardTerritory territory = data.ensureTerritory(level, master, null);
        data.refreshTerritory(level, territory);
        Optional<WardStoneBlockEntity> stone = WardStoneBlockEntity.getOrCreate(level, master);
        if (stone.isEmpty()) {
            return Optional.empty();
        }

        List<EnergySummary> energy = new ArrayList<>();
        for (MagicEnergyType type : MagicEnergyType.values()) {
            energy.add(new EnergySummary(type.displayName(), stone.get().magicFlow(type), stone.get().magicFlowCapacity(type)));
        }
        List<ModuleSummary> modules = new ArrayList<>();
        List<ActiveWard> anchored = data.wards.stream().filter(ward -> ward.anchor.equals(master)).toList();
        for (int i = 0; i < anchored.size(); i++) {
            ActiveWard ward = anchored.get(i);
            List<String> payloads = SpellRegistry.payloadParts(ward.spellKey);
            modules.add(new ModuleSummary(i, ward.displayName, ward.spellKey, WardRules.categoryFor(ward.spellKey), ward.enabled,
                    formatManaCosts(passiveWardCostsPerSecond(ward, payloads), "/s"),
                    formatManaCosts(activeWardCosts(ward, payloads), "/use"), ward.level, moduleMaxLevel(ward.spellKey)));
        }
        return Optional.of(new CoreSnapshot(master, territory.shape, territory.radius, stone.get().maxWardRadius(), territory.valid,
                territory.spaces.size(), linkedPerimeters(level, master).size(), stone.get().multiblockSize(), stone.get().wardSlots(),
                List.copyOf(energy), List.copyOf(modules)));
    }

    public static ApplyResult cycleTerritoryShape(ServerLevel level, BlockPos anchor, ServerPlayer player) {
        return configureTerritory(level, anchor, player, true, 0);
    }

    public static ApplyResult changeTerritoryRadius(ServerLevel level, BlockPos anchor, ServerPlayer player, int delta) {
        return configureTerritory(level, anchor, player, false, delta);
    }

    private static ApplyResult configureTerritory(ServerLevel level, BlockPos anchor, ServerPlayer player, boolean cycleShape, int radiusDelta) {
        Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, anchor);
        if (core.isEmpty()) {
            return new ApplyResult(false, "Ward Core not found.");
        }
        WorldWards data = get(level);
        data.migrateWardCore(level, core.get());
        BlockPos master = core.get().master();
        WardTerritory territory = data.ensureTerritory(level, master, player.getUUID());
        if (!data.canManage(level, territory, player)) {
            return new ApplyResult(false, "You do not control this Ward Core.");
        }
        for (ActiveWard ward : data.wards) {
            if (ward.anchor.equals(master) && usesGeneratedShell(ward.spellKey)) {
                removeWardInfrastructure(level, ward);
            }
        }
        if (cycleShape || radiusDelta != 0) {
            territory.legacyGeometry = false;
            territory.needsRefresh = true;
        }
        if (cycleShape) {
            territory.shape = territory.shape.next();
            territory.needsRefresh = true;
        }
        int maxRadius = WardStoneBlockEntity.getOrCreate(level, master).map(WardStoneBlockEntity::maxWardRadius).orElse(8);
        int newRadius = Math.max(1, Math.min(maxRadius, territory.radius + radiusDelta));
        if (newRadius != territory.radius) {
            territory.radius = newRadius;
            territory.needsRefresh = true;
        }
        boolean valid = data.refreshTerritory(level, territory);
        if (!valid && territory.shape == TerritoryShape.CUSTOM) {
            territory.clearGeometry();
        }
        data.rebindModulesToTerritory(master, territory);
        data.setDirty();
        if (!valid) {
            return new ApplyResult(true, "Custom mode selected. Link at least three perimeter stones around the core to activate it.");
        }
        return new ApplyResult(true, "Territory set to " + territory.shape.name().toLowerCase(java.util.Locale.ROOT)
                + " radius " + territory.radius + " (" + territory.spaces.size() + " blocks).");
    }

    public static ApplyResult toggleModule(ServerLevel level, BlockPos anchor, ServerPlayer player, int moduleIndex) {
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = data.ensureTerritory(level, master, player.getUUID());
        if (!data.canManage(level, territory, player)) {
            return new ApplyResult(false, "You do not control this Ward Core.");
        }
        List<ActiveWard> anchored = data.wards.stream().filter(ward -> ward.anchor.equals(master)).toList();
        if (moduleIndex < 0 || moduleIndex >= anchored.size()) {
            return new ApplyResult(false, "Ward module not found.");
        }
        ActiveWard ward = anchored.get(moduleIndex);
        ward.enabled = !ward.enabled;
        if (!ward.enabled && usesGeneratedShell(ward.spellKey)) {
            removeWardInfrastructure(level, ward);
        }
        data.setDirty();
        if (SpellRegistry.payloadParts(ward.spellKey).contains("camouflage")) {
            data.syncCamouflageState(level, true);
        }
        return new ApplyResult(true, ward.displayName + (ward.enabled ? " enabled." : " disabled."));
    }

    public static ApplyResult changeModuleLevel(ServerLevel level, BlockPos anchor, ServerPlayer player, int moduleIndex, int delta) {
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = data.ensureTerritory(level, master, player.getUUID());
        if (!data.canManage(level, territory, player)) {
            return new ApplyResult(false, "You do not control this Ward Core.");
        }
        List<ActiveWard> anchored = data.wards.stream().filter(ward -> ward.anchor.equals(master)).toList();
        if (moduleIndex < 0 || moduleIndex >= anchored.size()) {
            return new ApplyResult(false, "Ward module not found.");
        }
        ActiveWard ward = anchored.get(moduleIndex);
        int maxLevel = moduleMaxLevel(ward.spellKey);
        long requested = (long) ward.level + delta;
        int nextLevel = (int) Math.max(1L, Math.min((long) maxLevel, requested));
        if (nextLevel == ward.level) {
            return new ApplyResult(false, ward.displayName + " is already Lv." + ward.level + ".");
        }

        int previousLevel = ward.level;
        ward.level = nextLevel;
        if (nextLevel > previousLevel) {
            Optional<WardStoneBlockEntity> wardStone = WardStoneBlockEntity.getOrCreate(level, master);
            Optional<String> missing = wardStone.flatMap(stone -> missingMagicFlowCapacityRequirement(stone,
                    wardCapacityRequirementCosts(ward, SpellRegistry.payloadParts(ward.spellKey))));
            if (missing.isPresent()) {
                ward.level = previousLevel;
                return new ApplyResult(false, "Lv." + nextLevel + " requires at least " + missing.get() + " in the Ward Core.");
            }
        }
        data.setDirty();
        List<String> payloads = SpellRegistry.payloadParts(ward.spellKey);
        return new ApplyResult(true, ward.displayName + " set to Lv." + ward.level + ". "
                + "Passive: " + formatManaCosts(passiveWardCostsPerSecond(ward, payloads), "/s")
                + "; Active: " + formatManaCosts(activeWardCosts(ward, payloads), "/use") + ".");
    }

    public static ApplyResult removeModule(ServerLevel level, BlockPos anchor, ServerPlayer player, int moduleIndex) {
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = data.ensureTerritory(level, master, player.getUUID());
        if (!data.canManage(level, territory, player)) {
            return new ApplyResult(false, "You do not control this Ward Core.");
        }
        List<ActiveWard> anchored = data.wards.stream().filter(ward -> ward.anchor.equals(master)).toList();
        if (moduleIndex < 0 || moduleIndex >= anchored.size()) {
            return new ApplyResult(false, "Ward module not found.");
        }
        ActiveWard ward = anchored.get(moduleIndex);
        if (usesGeneratedShell(ward.spellKey)) {
            removeWardInfrastructure(level, ward);
        }
        data.wards.remove(ward);
        data.setDirty();
        if (SpellRegistry.payloadParts(ward.spellKey).contains("camouflage")) {
            data.syncCamouflageState(level, true);
        }
        return new ApplyResult(true, "Removed " + ward.displayName + " from the Ward Core.");
    }

    /**
     * Toggles a block in the Camouflage Ward's explicit hidden-block list.
     * Entity visibility remains automatic for the entire territory; blocks are
     * deliberately opt-in so owners can choose exactly what vanishes to viewers
     * outside the ward without generating a visible fake shell.
     */
    public static ApplyResult toggleCamouflageHiddenBlock(ServerLevel level, BlockPos anchor, ServerPlayer player, BlockPos target) {
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = data.ensureTerritory(level, master, player.getUUID());
        if (!data.canManage(level, territory, player)) {
            return new ApplyResult(false, "You do not control this Ward Core.");
        }
        if (!data.refreshTerritory(level, territory) || !territory.valid) {
            return new ApplyResult(false, "The Ward Core does not currently have a valid territory.");
        }
        boolean camouflageInstalled = data.wards.stream()
                .anyMatch(ward -> ward.anchor.equals(master)
                        && ward.enabled
                        && ward.camouflageInitialized
                        && SpellRegistry.payloadParts(ward.spellKey).contains("camouflage"));
        if (!camouflageInstalled) {
            return new ApplyResult(false, "Install and enable a Camouflage ward module on this Ward Core first.");
        }
        if (!territory.spaces.contains(target.asLong())) {
            return new ApplyResult(false, "That block is outside this Ward Core territory.");
        }
        if (level.getBlockState(target).isAir()) {
            return new ApplyResult(false, "Air does not need to be hidden.");
        }

        CamouflageSelection selection = camouflageSelection(level, target);
        for (long member : selection.blocks()) {
            if (!territory.spaces.contains(member)) {
                return new ApplyResult(false, selection.label() + " crosses outside this Ward Core territory. "
                        + "Move/expand the territory so the entire multiblock can be camouflaged as one machine.");
            }
        }

        // Multiblocks are a single logical camouflage target. If every member is
        // already hidden, clicking ANY member reveals the entire machine. If only
        // some members were hidden by an older build/manual selection, clicking a
        // member heals that partial state by hiding the whole machine together.
        boolean allHidden = selection.blocks().stream().allMatch(territory.camouflageHiddenBlocks::contains);
        boolean hidden = !allHidden;
        if (hidden) {
            territory.camouflageHiddenBlocks.addAll(selection.blocks());
        } else {
            territory.camouflageHiddenBlocks.removeAll(selection.blocks());
        }

        data.setDirty();
        // Selection changes should be visible immediately instead of waiting for
        // the normal periodic camouflage refresh.
        data.syncCamouflageState(level, true);

        String targetDescription = selection.blocks().size() > 1
                ? selection.label() + " (" + selection.blocks().size() + " blocks)"
                : target.toShortString();
        return new ApplyResult(true, (hidden ? "Hidden " : "Revealed ") + targetDescription
                + " for outside viewers. Selected blocks: " + territory.camouflageHiddenBlocks.size() + ".");
    }


    /**
     * Resolves blocks that OurMagic treats as one connected machine so Camouflage
     * selection follows machine identity rather than requiring access to every
     * physical member. Normal blocks remain a one-position selection.
     */
    private static CamouflageSelection camouflageSelection(ServerLevel level, BlockPos target) {
        BlockState state = level.getBlockState(target);
        if (state.is(ModBlocks.WARD_STONE.get())) {
            Optional<WardStoneBlockEntity.WardMultiblock> network = WardStoneBlockEntity.findMultiblock(level, target);
            if (network.isPresent()) {
                return new CamouflageSelection(Set.copyOf(network.get().stones()), "Ward Core multiblock");
            }
        }
        if (state.is(ModBlocks.MAGIC_BATTERY.get())) {
            Optional<MagicBatteryBlockEntity.BatteryMultiblock> network = MagicBatteryBlockEntity.findMultiblock(level, target);
            if (network.isPresent()) {
                return new CamouflageSelection(Set.copyOf(network.get().blocks()), "Magic Battery multiblock");
            }
        }
        return new CamouflageSelection(Set.of(target.asLong()), state.getBlock().getName().getString());
    }

    private record CamouflageSelection(Set<Long> blocks, String label) {
    }

    public static int camouflageHiddenBlockCount(ServerLevel level, BlockPos anchor) {
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = data.territories.get(master.asLong());
        return territory == null ? 0 : territory.camouflageHiddenBlocks.size();
    }

    private boolean canManage(ServerLevel level, WardTerritory territory, ServerPlayer player) {
        return territory.owner == null || territory.owner.equals(player.getUUID()) || player.hasPermissions(2)
                || MagicAllies.isAlly(level, territory.owner, player);
    }

    private void rebindModulesToTerritory(BlockPos anchor, WardTerritory territory) {
        for (int i = 0; i < wards.size(); i++) {
            ActiveWard ward = wards.get(i);
            if (ward.anchor.equals(anchor)) {
                ActiveWard reboundWard = new ActiveWard(anchor, ward.owner, ward.spellKey, ward.displayName, territory, new HashSet<>(ward.camouflageSpaces), ward.enabled, ward.level);
                reboundWard.camouflageInitialized = ward.camouflageInitialized;
                wards.set(i, reboundWard);
            }
        }
    }

    public record CoreSnapshot(BlockPos anchor, TerritoryShape shape, int radius, int maxRadius, boolean valid, int spaces,
                               int perimeterCount, int stoneCount, int slots, List<EnergySummary> energy, List<ModuleSummary> modules) {
    }

    public record EnergySummary(String name, int stored, int capacity) {
    }

    public record ModuleSummary(int index, String name, String spellKey, String category, boolean enabled, String passiveCost, String activeCost, int level, int maxLevel) {
    }

    public static int count(ServerLevel level) {
        return get(level).wards.size();
    }

    private BlockPos normalizeAnchorOrSelf(ServerLevel level, BlockPos anchor) {
        Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, anchor);
        if (core.isEmpty()) {
            return anchor;
        }
        migrateWardCore(level, core.get());
        return core.get().master();
    }

    private void migrateWardCore(ServerLevel level, WardStoneBlockEntity.WardMultiblock core) {
        long masterKey = core.master().asLong();
        boolean changed = false;
        WardTerritory masterTerritory = territories.get(masterKey);

        for (int i = 0; i < wards.size(); i++) {
            ActiveWard ward = wards.get(i);
            if (!core.contains(ward.anchor)) {
                continue;
            }
            if (masterTerritory == null) {
                masterTerritory = ward.territory;
                territories.remove(ward.anchor.asLong());
                masterTerritory.anchor = core.master().immutable();
                territories.put(masterKey, masterTerritory);
                changed = true;
            }
            if (ward.anchor.asLong() != masterKey || ward.territory != masterTerritory) {
                ActiveWard migratedWard = new ActiveWard(core.master(), ward.owner, ward.spellKey, ward.displayName, masterTerritory, new HashSet<>(ward.camouflageSpaces), ward.enabled, ward.level);
                migratedWard.camouflageInitialized = ward.camouflageInitialized;
                wards.set(i, migratedWard);
                changed = true;
            }
        }

        for (Map.Entry<Long, Long> link : List.copyOf(perimeterLinks.entrySet())) {
            if (link.getValue() != masterKey && core.stones().contains(link.getValue())) {
                perimeterLinks.put(link.getKey(), masterKey);
                changed = true;
            }
        }

        WardStoneBlockEntity.getOrCreate(level, core.master());
        if (masterTerritory != null) {
            refreshTerritory(level, masterTerritory);
        }
        if (changed) {
            setDirty();
        }
    }

    private int countWardsAt(BlockPos anchor) {
        int count = 0;
        for (ActiveWard ward : wards) {
            if (ward.anchor.equals(anchor)) {
                count++;
            }
        }
        return count;
    }

    private List<String> wardNamesAt(BlockPos anchor) {
        return wards.stream()
                .filter(ward -> ward.anchor.equals(anchor))
                .map(ward -> ward.displayName + " Lv." + ward.level)
                .toList();
    }

    private static String progressLine(String label, int value, int max) {
        return "@bar|" + label + "|" + Math.max(0, value) + "|" + Math.max(1, max);
    }

    private static String wardCostBreakdown(ActiveWard ward, List<String> payloadKeys) {
        List<String> parts = new ArrayList<>();
        for (String payloadKey : payloadKeys) {
            if (payloadKey.equals("ward")) {
                continue;
            }
            parts.add(payloadKey + " [" + WardManaCosts.displayTypes(payloadKey) + "] passive "
                    + WardManaCosts.displayPassive(payloadKey) + ", active " + WardManaCosts.displayActive(payloadKey));
        }
        return String.join(", ", parts);
    }

    private static String compactHudLine(String line, int maxLength) {
        if (line.length() <= maxLength) {
            return line;
        }
        return line.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    public static boolean isLightWardAt(ServerLevel level, BlockPos pos) {
        WorldWards data = get(level);
        return data.wards.stream()
                .anyMatch(ward -> ward.contains(pos)
                        && SpellRegistry.payloadParts(ward.spellKey).contains("light")
                        && data.isWardOnline(level, ward));
    }

    public static boolean isExplosionProtected(ServerLevel level, BlockPos pos) {
        return get(level).consumePayloadAt(level, ANTI_EXPLOSION_PAYLOAD, pos);
    }

    public static boolean blocksCreation(ServerLevel level, BlockPos pos, ServerPlayer player) {
        return hasRestrictedWardAt(level, ANTI_GRIEF_PAYLOAD, pos, player)
                || hiddenBlockBehindCamouflage(level, player.blockPosition(), pos)
                || isMagicSuppressedAt(level, pos);
    }

    public static boolean isMagicSuppressedAt(ServerLevel level, BlockPos pos) {
        return get(level).consumePayloadAt(level, ANTI_MAGIC_PAYLOAD, pos);
    }

    private static boolean consumePayloadAt(ServerLevel level, String payloadKey, BlockPos pos) {
        return get(level).consumePayloadAtInternal(level, payloadKey, pos);
    }

    private boolean consumePayloadAtInternal(ServerLevel level, String payloadKey, BlockPos pos) {
        Optional<ActiveWard> ward = matchingPayloadWard(level, payloadKey, pos);
        return ward.isPresent() && consumeWardActiveCost(level, ward.get(), SpellRegistry.payloadParts(ward.get().spellKey));
    }

    private Optional<ActiveWard> matchingPayloadWard(ServerLevel level, String payloadKey, BlockPos pos) {
        for (ActiveWard ward : wards) {
            if (!ward.contains(pos)) {
                continue;
            }
            List<String> payloads = SpellRegistry.payloadParts(ward.spellKey);
            if (payloads.contains(payloadKey) && isWardOnline(level, ward, payloads)) {
                return Optional.of(ward);
            }
        }
        return Optional.empty();
    }

    private static boolean hasRestrictedWardAt(ServerLevel level, String payloadKey, BlockPos pos, Entity actor) {
        WorldWards data = get(level);
        for (ActiveWard ward : data.wards) {
            if (!ward.contains(pos) || data.isOwnerOrAlly(level, ward, actor)) {
                continue;
            }
            List<String> payloads = SpellRegistry.payloadParts(ward.spellKey);
            if (payloads.contains(payloadKey)
                    && data.isWardOnline(level, ward, payloads)
                    && data.consumeWardActiveCost(level, ward, payloads)) {
                return true;
            }
        }
        return false;
    }

    private boolean isOwnerOrAlly(ServerLevel level, ActiveWard ward, Entity actor) {
        if (actor == null) {
            return false;
        }
        if (actor.getUUID().equals(ward.owner)) {
            return true;
        }
        return MagicAllies.isAlly(level, ward.owner, actor);
    }

    private boolean consumeWardPassiveCost(ServerLevel level, ActiveWard ward, List<String> payloadKeys) {
        if (!ward.enabled) {
            return false;
        }
        Optional<WardStoneBlockEntity> wardStone = WardStoneBlockEntity.getOrCreate(level, ward.anchor);
        if (wardStone.isEmpty() || !hasMagicFlowCosts(wardStone.get(), passiveWardCostsPerSecond(ward, payloadKeys))) {
            return false;
        }
        return level.getGameTime() % PASSIVE_DRAIN_INTERVAL_TICKS != 0
                || consumeMagicFlowCosts(wardStone.get(), passiveWardCostsPerSecond(ward, payloadKeys));
    }

    private boolean consumeWardActiveCost(ServerLevel level, ActiveWard ward, List<String> payloadKeys) {
        if (!ward.enabled) {
            return false;
        }
        return WardStoneBlockEntity.getOrCreate(level, ward.anchor)
                .map(wardStone -> consumeMagicFlowCosts(wardStone, activeWardCosts(ward, payloadKeys)))
                .orElse(false);
    }

    private boolean isWardOnline(ServerLevel level, ActiveWard ward) {
        return isWardOnline(level, ward, SpellRegistry.payloadParts(ward.spellKey));
    }

    private boolean isWardOnline(ServerLevel level, ActiveWard ward, List<String> payloadKeys) {
        if (!ward.enabled) {
            return false;
        }
        return WardStoneBlockEntity.getOrCreate(level, ward.anchor)
                .map(wardStone -> hasMagicFlowCosts(wardStone, passiveWardCostsPerSecond(ward, payloadKeys)))
                .orElse(false);
    }

    private static int passiveWardCostPerSecond(ActiveWard ward, List<String> payloadKeys) {
        return passiveWardCostsPerSecond(ward, payloadKeys).values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int activeWardCost(ActiveWard ward, List<String> payloadKeys) {
        return activeWardCosts(ward, payloadKeys).values().stream().mapToInt(Integer::intValue).sum();
    }

    private static String costSummary(ActiveWard ward, List<String> payloadKeys) {
        Map<MagicEnergyType, Integer> passive = passiveWardCostsPerSecond(ward, payloadKeys);
        Map<MagicEnergyType, Integer> active = activeWardCosts(ward, payloadKeys);
        return "Lv." + ward.level + " mana: passive " + formatManaCosts(passive, "/s")
                + "; active " + formatManaCosts(active, "/use") + ".";
    }

    private static Map<MagicEnergyType, Integer> passiveWardCostsPerSecond(ActiveWard ward, List<String> payloadKeys) {
        Map<MagicEnergyType, Integer> costs = new java.util.EnumMap<>(MagicEnergyType.class);
        for (String payloadKey : payloadKeys) {
            if (!payloadKey.equals("ward")) {
                addManaCosts(costs, WardManaCosts.passive(payloadKey));
            }
        }
        return scaleWardCosts(costs, ward.level);
    }

    private static Map<MagicEnergyType, Integer> activeWardCosts(ActiveWard ward, List<String> payloadKeys) {
        Map<MagicEnergyType, Integer> costs = new java.util.EnumMap<>(MagicEnergyType.class);
        for (String payloadKey : payloadKeys) {
            if (!payloadKey.equals("ward")) {
                addManaCosts(costs, WardManaCosts.active(payloadKey));
            }
        }
        return scaleWardCosts(costs, ward.level);
    }

    private static Map<MagicEnergyType, Integer> wardStartupCosts(ActiveWard ward, List<String> payloadKeys) {
        return maximumManaCosts(passiveWardCostsPerSecond(ward, payloadKeys), activeWardCosts(ward, payloadKeys));
    }

    private static Map<MagicEnergyType, Integer> wardCapacityRequirementCosts(ActiveWard ward, List<String> payloadKeys) {
        return wardStartupCosts(ward, payloadKeys);
    }

    private static Map<MagicEnergyType, Integer> maximumManaCosts(Map<MagicEnergyType, Integer> first,
                                                                   Map<MagicEnergyType, Integer> second) {
        Map<MagicEnergyType, Integer> result = new java.util.EnumMap<>(MagicEnergyType.class);
        first.forEach(result::put);
        second.forEach((type, amount) -> result.merge(type, amount, (current, incoming) -> Math.max(current, incoming)));
        return result;
    }

    private static Map<MagicEnergyType, Integer> aggregateWardCosts(List<ActiveWard> wards, boolean passive) {
        Map<MagicEnergyType, Integer> totals = new java.util.EnumMap<>(MagicEnergyType.class);
        for (ActiveWard ward : wards) {
            if (!ward.enabled) {
                continue;
            }
            List<String> payloads = SpellRegistry.payloadParts(ward.spellKey);
            addManaCosts(totals, passive ? passiveWardCostsPerSecond(ward, payloads) : activeWardCosts(ward, payloads));
        }
        return totals;
    }

    private static Map<MagicEnergyType, Integer> scaleWardCosts(Map<MagicEnergyType, Integer> baseCosts, int level) {
        if (level <= 1 || baseCosts.isEmpty()) {
            return baseCosts;
        }
        double multiplier = 1.0D + (Math.max(1, level) - 1.0D) * WARD_LEVEL_COST_STEP;
        Map<MagicEnergyType, Integer> scaled = new java.util.EnumMap<>(MagicEnergyType.class);
        baseCosts.forEach((type, amount) -> {
            long scaledAmount = Math.round(amount * multiplier);
            scaled.put(type, (int) Math.max(1L, Math.min(Integer.MAX_VALUE, scaledAmount)));
        });
        return scaled;
    }

    private static float wardPower(int level) {
        // No gameplay level cap. Power uses diminishing returns so very high ward levels remain
        // meaningful without becoming linearly explosive; elemental mana cost continues to rise linearly.
        return 1.0F + WARD_LEVEL_POWER_STEP * (float) Math.sqrt(Math.max(0, level - 1));
    }

    private static void addManaCosts(Map<MagicEnergyType, Integer> costs, Map<MagicEnergyType, Integer> additions) {
        additions.forEach((type, amount) -> {
            if (amount > 0) {
                costs.merge(type, amount, Integer::sum);
            }
        });
    }

    private static boolean hasMagicFlowCosts(WardStoneBlockEntity wardStone, Map<MagicEnergyType, Integer> costs) {
        for (Map.Entry<MagicEnergyType, Integer> cost : costs.entrySet()) {
            if (!wardStone.hasMagicFlow(cost.getKey(), cost.getValue())) {
                return false;
            }
        }
        return true;
    }

    private static boolean consumeMagicFlowCosts(WardStoneBlockEntity wardStone, Map<MagicEnergyType, Integer> costs) {
        if (!hasMagicFlowCosts(wardStone, costs)) {
            return false;
        }
        for (Map.Entry<MagicEnergyType, Integer> cost : costs.entrySet()) {
            wardStone.consumeMagicFlow(cost.getKey(), cost.getValue(), false);
        }
        return true;
    }

    private static int moduleMaxLevel(String spellKey) {
        return isScalableWardRecipe(spellKey) ? Integer.MAX_VALUE : 1;
    }

    public static boolean isScalableWardRecipe(String spellKey) {
        List<String> payloads = SpellRegistry.payloadParts(spellKey);
        if (payloads.stream().anyMatch(LEVELABLE_ENVIRONMENTAL_PAYLOADS::contains)) {
            return true;
        }
        return !SpellRegistry.payloadEffectsExcluding(spellKey, PASSIVE_WARD_PAYLOADS).isEmpty();
    }

    public static int baseWardPassiveCost(String payloadKey) {
        return WardManaCosts.passiveTotal(payloadKey);
    }

    public static int baseWardActiveCost(String payloadKey) {
        return WardManaCosts.activeTotal(payloadKey);
    }

    public static String baseWardPassiveCostText(String payloadKey) {
        return WardManaCosts.displayPassive(payloadKey);
    }

    public static String baseWardActiveCostText(String payloadKey) {
        return WardManaCosts.displayActive(payloadKey);
    }

    public static String wardManaTypesForCatalog(String payloadKey) {
        return WardManaCosts.displayTypes(payloadKey);
    }

    public static MagicEnergyType wardMagicTypeForCatalog(String payloadKey) {
        return WardManaCosts.primaryType(payloadKey);
    }

    private static Optional<String> missingMagicFlowCapacityRequirement(WardStoneBlockEntity wardStone, Map<MagicEnergyType, Integer> costs) {
        return costs.entrySet().stream()
                .filter(cost -> wardStone.magicFlowCapacity(cost.getKey()) < cost.getValue())
                .map(cost -> cost.getValue() + " " + cost.getKey().displayName() + " Mana capacity")
                .findFirst();
    }

    private static Optional<String> missingManaRequirement(WardStoneBlockEntity wardStone, Map<MagicEnergyType, Integer> costs) {
        return costs.entrySet().stream()
                .filter(cost -> !wardStone.hasMagicFlow(cost.getKey(), cost.getValue()))
                .map(cost -> cost.getValue() + " " + cost.getKey().displayName() + " Mana")
                .findFirst();
    }

    private static String formatManaCosts(Map<MagicEnergyType, Integer> costs, String suffix) {
        if (costs.isEmpty()) {
            return "none";
        }
        return costs.entrySet().stream()
                .map(cost -> cost.getValue() + " " + cost.getKey().displayName())
                .collect(java.util.stream.Collectors.joining(" + ")) + suffix;
    }

    private static Optional<ComputedArea> computeArea(ServerLevel level, BlockPos anchor) {
        WorldWards data = get(level);
        BlockPos master = data.normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = data.ensureTerritory(level, master, null);
        return data.refreshTerritory(level, territory)
                ? Optional.of(new ComputedArea(territory.spaces, territory.bounds))
                : Optional.empty();
    }

    private WardTerritory ensureTerritory(ServerLevel level, BlockPos anchor, UUID owner) {
        BlockPos master = WardStoneBlockEntity.findMultiblock(level, anchor).map(WardStoneBlockEntity.WardMultiblock::master).orElse(anchor);
        WardTerritory territory = territories.get(master.asLong());
        int defaultRadius = WardStoneBlockEntity.getOrCreate(level, master).map(WardStoneBlockEntity::defaultWardRadius).orElse(8);
        if (territory == null) {
            territory = new WardTerritory(master.immutable(), TerritoryShape.SPHERE, defaultRadius, owner);
            territories.put(master.asLong(), territory);
            setDirty();
        } else if (territory.owner == null && owner != null) {
            territory.owner = owner;
            setDirty();
        }
        return territory;
    }

    private boolean refreshTerritory(ServerLevel level, WardTerritory territory) {
        int maxRadius = WardStoneBlockEntity.getOrCreate(level, territory.anchor).map(WardStoneBlockEntity::maxWardRadius).orElse(8);
        int clampedRadius = Math.max(1, Math.min(territory.radius, maxRadius));
        if (clampedRadius != territory.radius) {
            territory.radius = clampedRadius;
            territory.needsRefresh = true;
        }
        if (!territory.needsRefresh) {
            return territory.valid;
        }

        Optional<ComputedArea> area = switch (territory.shape) {
            case SPHERE -> computeRadiusArea(level, territory.anchor, territory.radius, true);
            case CUBE -> computeRadiusArea(level, territory.anchor, territory.radius, false);
            case CUSTOM -> computeCustomArea(level, territory.anchor, territory.radius);
        };
        territory.needsRefresh = false;
        if (area.isEmpty()) {
            territory.clearGeometry();
            rebindModulesToTerritory(territory.anchor, territory);
            return false;
        }
        territory.update(area.get());
        territory.camouflageHiddenBlocks.removeIf(packed -> !territory.spaces.contains(packed));
        territory.valid = true;
        rebindModulesToTerritory(territory.anchor, territory);
        return true;
    }

    private static Optional<ComputedArea> computeRadiusArea(ServerLevel level, BlockPos anchor, int radius, boolean sphere) {
        int minY = Math.max(level.getMinBuildHeight(), anchor.getY() - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, anchor.getY() + radius);
        Set<Long> spaces = new HashSet<>();
        double radiusSq = (radius + 0.5D) * (radius + 0.5D);
        for (int x = anchor.getX() - radius; x <= anchor.getX() + radius; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = anchor.getZ() - radius; z <= anchor.getZ() + radius; z++) {
                    if (sphere) {
                        double dx = x + 0.5D - (anchor.getX() + 0.5D);
                        double dy = y + 0.5D - (anchor.getY() + 0.5D);
                        double dz = z + 0.5D - (anchor.getZ() + 0.5D);
                        if (dx * dx + dy * dy + dz * dz > radiusSq) {
                            continue;
                        }
                    }
                    if (spaces.size() >= MAX_SPACES) {
                        return Optional.empty();
                    }
                    spaces.add(BlockPos.asLong(x, y, z));
                }
            }
        }
        if (spaces.isEmpty()) {
            return Optional.empty();
        }
        AABB bounds = new AABB(anchor.getX() - radius, minY, anchor.getZ() - radius,
                anchor.getX() + radius + 1.0D, maxY + 1.0D, anchor.getZ() + radius + 1.0D);
        return Optional.of(new ComputedArea(Set.copyOf(spaces), bounds));
    }

    private static Optional<ComputedArea> computeCustomArea(ServerLevel level, BlockPos anchor, int verticalRadius) {
        List<BlockPos> points = customBoundaryPoints(level, anchor);
        if (points.size() < 3 || !pointInPolygon(anchor.getX() + 0.5D, anchor.getZ() + 0.5D, points)) {
            return Optional.empty();
        }
        int minX = points.stream().mapToInt(BlockPos::getX).min().orElse(anchor.getX());
        int maxX = points.stream().mapToInt(BlockPos::getX).max().orElse(anchor.getX());
        int minZ = points.stream().mapToInt(BlockPos::getZ).min().orElse(anchor.getZ());
        int maxZ = points.stream().mapToInt(BlockPos::getZ).max().orElse(anchor.getZ());
        int minY = Math.max(level.getMinBuildHeight(), anchor.getY() - verticalRadius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, anchor.getY() + verticalRadius);
        Set<Long> spaces = new HashSet<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!pointInPolygon(x + 0.5D, z + 0.5D, points)) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    if (spaces.size() >= MAX_SPACES) {
                        return Optional.empty();
                    }
                    spaces.add(BlockPos.asLong(x, y, z));
                }
            }
        }
        if (spaces.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new ComputedArea(Set.copyOf(spaces), new AABB(minX, minY, minZ, maxX + 1.0D, maxY + 1.0D, maxZ + 1.0D)));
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

    private void refreshActiveWardVolume(ServerLevel level, BlockPos anchor) {
        anchor = normalizeAnchorOrSelf(level, anchor);
        WardTerritory territory = ensureTerritory(level, anchor, null);
        territory.needsRefresh = true;
        for (ActiveWard ward : wards) {
            if (ward.anchor.equals(anchor) && usesGeneratedShell(ward.spellKey)) {
                removeWardInfrastructure(level, ward);
            }
        }
        if (refreshTerritory(level, territory)) {
            for (int i = 0; i < wards.size(); i++) {
                ActiveWard ward = wards.get(i);
                if (ward.anchor.equals(anchor)) {
                    wards.set(i, new ActiveWard(ward.anchor, ward.owner, ward.spellKey, ward.displayName, territory, new HashSet<>(), ward.enabled, ward.level));
                }
            }
            setDirty();
        }
    }

    private static Set<Long> linkedPerimeters(ServerLevel level, BlockPos anchor) {
        long anchorKey = anchor.asLong();
        Set<Long> linked = new HashSet<>();
        WorldWards data = get(level);
        data.perimeterLinks.forEach((perimeter, linkedAnchor) -> {
            if (linkedAnchor == anchorKey) {
                linked.add(perimeter);
            }
        });
        return linked;
    }

    private static List<BlockPos> customBoundaryPoints(ServerLevel level, BlockPos anchor) {
        return linkedPerimeters(level, anchor).stream().map(BlockPos::of)
                .filter(pos -> level.getBlockState(pos).is(ModBlocks.WARD_PERIMETER_STONE.get()) || get(level).isCamouflagedPerimeter(anchor, pos))
                .sorted(Comparator.comparingDouble(pos -> Math.atan2(pos.getZ() - anchor.getZ(), pos.getX() - anchor.getX())))
                .toList();
    }

    public static boolean isLinkedPerimeter(ServerLevel level, BlockPos perimeter) {
        return get(level).perimeterLinks.containsKey(perimeter.asLong());
    }

    public record HudSummary(String title, List<String> lines, Optional<BlockPos> outlineAnchor) {
    }

    private boolean isCamouflagedPerimeter(BlockPos anchor, BlockPos perimeter) {
        return wards.stream()
                .filter(ward -> ward.anchor.equals(anchor))
                .anyMatch(ward -> ward.camouflageSpaces.contains(perimeter.asLong()));
    }

    private static boolean usesGeneratedShell(String spellKey) {
        List<String> payloads = SpellRegistry.payloadParts(spellKey);
        return payloads.contains("light") || payloads.contains("camouflage") || payloads.contains(AIR_BUBBLE_PAYLOAD);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            get(level).tick(level);
        }
    }

    @SubscribeEvent
    public static void spawnPlacement(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getLevel() instanceof ServerLevel level && consumePayloadAt(level, ANTI_SUMMON_PAYLOAD, event.getPos())) {
            event.setResult(Event.Result.DENY);
            return;
        }
        if (event.getEntityType().getCategory() != MobCategory.MONSTER || !isDaylightControlledSpawn(event.getSpawnType())) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel level && isLightWardAt(level, event.getPos())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void finalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getLevel() instanceof ServerLevel level && consumePayloadAt(level, ANTI_SUMMON_PAYLOAD, BlockPos.containing(event.getX(), event.getY(), event.getZ()))) {
            event.setSpawnCancelled(true);
            return;
        }
        if (event.getEntity().getType().getCategory() != MobCategory.MONSTER || !isDaylightControlledSpawn(event.getSpawnType())) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel level && isLightWardAt(level, BlockPos.containing(event.getX(), event.getY(), event.getZ()))) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void blockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && (hasRestrictedWardAt(level, ANTI_GRIEF_PAYLOAD, event.getPos(), event.getPlayer())
                || hiddenBlockBehindCamouflage(level, event.getPlayer().blockPosition(), event.getPos()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void blockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && hasRestrictedWardAt(level, ANTI_GRIEF_PAYLOAD, event.getPos(), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void blockMultiPlace(BlockEvent.EntityMultiPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getReplacedBlockSnapshots().stream().anyMatch(snapshot -> hasRestrictedWardAt(level, ANTI_GRIEF_PAYLOAD, snapshot.getPos(), event.getEntity()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        Player player = event.getEntity();
        boolean storageLocked = level.getBlockEntity(pos) instanceof Container && hasRestrictedWardAt(level, STORAGE_LOCK_PAYLOAD, pos, player);
        boolean griefLocked = hasRestrictedWardAt(level, ANTI_GRIEF_PAYLOAD, pos, player)
                || hasRestrictedWardAt(level, ANTI_GRIEF_PAYLOAD, pos.relative(event.getFace() == null ? Direction.UP : event.getFace()), player);
        boolean camouflaged = hiddenBlockBehindCamouflage(level, player.blockPosition(), pos);
        if (storageLocked || griefLocked || camouflaged) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void fluidSource(BlockEvent.CreateFluidSourceEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && get(level).matchingPayloadWard(level, AIR_BUBBLE_PAYLOAD, event.getPos()).isPresent()) {
            // Air Bubble is a maintained passive environment, not an active trigger.
            // Do not charge an active mana use every time vanilla water considers
            // creating another source block inside the protected pocket.
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void itemPickup(EntityItemPickupEvent event) {
        ItemEntity item = event.getItem();
        if (item.level() instanceof ServerLevel level && hasRestrictedWardAt(level, ITEM_GUARD_PAYLOAD, item.blockPosition(), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void mobGriefing(EntityMobGriefingEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level
                && (consumePayloadAt(level, ANTI_GRIEF_PAYLOAD, event.getEntity().blockPosition())
                || consumePayloadAt(level, "anti_decay", event.getEntity().blockPosition()))) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void teleport(EntityTeleportEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos from = event.getEntity().blockPosition();
        BlockPos to = BlockPos.containing(event.getTarget());
        if (consumePayloadAt(level, ANTI_TELEPORT_PAYLOAD, from) || consumePayloadAt(level, ANTI_TELEPORT_PAYLOAD, to)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void entityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.loadedFromDisk()) {
            return;
        }
        Entity entity = event.getEntity();
        BlockPos pos = entity.blockPosition();
        if (entity instanceof LightningBolt && consumePayloadAt(level, WEATHER_PAYLOAD, pos)) {
            event.setCanceled(true);
            return;
        }
        if (entity instanceof Projectile && consumePayloadAt(level, ANTI_PROJECTILE_PAYLOAD, pos)) {
            event.setCanceled(true);
            return;
        }
        if (entity instanceof Mob && consumePayloadAt(level, ANTI_SUMMON_PAYLOAD, pos)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void explosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        event.getAffectedBlocks().removeIf(pos -> isExplosionProtected(level, pos));
        event.getAffectedEntities().removeIf(entity -> isExplosionProtected(level, entity.blockPosition()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void camouflageTargetVisibility(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewTarget();
        LivingEntity observer = event.getEntity();
        if (target == null || !(observer.level() instanceof ServerLevel level)) {
            return;
        }
        if (!hiddenBehindCamouflage(level, observer.blockPosition(), target.blockPosition())) {
            return;
        }
        event.setNewTarget(null);
        if (event.isCancelable()) {
            event.setCanceled(true);
        }
        if (observer instanceof Mob mob) {
            mob.setTarget(null);
        }
    }

    @SubscribeEvent
    public static void livingAttack(LivingAttackEvent event) {
        if (!isExplosionDamage(event.getSource()) || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (isExplosionProtected(level, event.getEntity().blockPosition())) {
            event.setCanceled(true);
        }
    }

    private static boolean isExplosionDamage(DamageSource source) {
        return source.is(DamageTypes.EXPLOSION)
                || source.is(DamageTypes.PLAYER_EXPLOSION)
                || source.is(DamageTypes.BAD_RESPAWN_POINT);
    }

    private static boolean isDaylightControlledSpawn(MobSpawnType spawnType) {
        return spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.PATROL || spawnType == MobSpawnType.REINFORCEMENT;
    }

    private void tick(ServerLevel level) {
        tickVillageShrines(level);
        if (wards.isEmpty()) {
            syncCamouflageState(level);
            return;
        }

        boolean changed = false;
        for (WardTerritory territory : List.copyOf(territories.values())) {
            refreshTerritory(level, territory);
        }
        Set<ServerPlayer> currentLightPlayers = new HashSet<>();
        Map<Long, Integer> activeSlotsUsed = new HashMap<>();
        Iterator<ActiveWard> iterator = wards.iterator();
        while (iterator.hasNext()) {
            ActiveWard ward = iterator.next();
            if (!level.getBlockState(ward.anchor).is(ModBlocks.WARD_STONE.get())) {
                if (usesGeneratedShell(ward.spellKey)) {
                    removeWardInfrastructure(level, ward);
                }
                iterator.remove();
                changed = true;
                continue;
            }

            Optional<WardStoneBlockEntity.WardMultiblock> core = WardStoneBlockEntity.findMultiblock(level, ward.anchor);
            int wardSlots = WardStoneBlockEntity.getOrCreate(level, ward.anchor).map(WardStoneBlockEntity::wardSlots).orElse(4);
            long slotKey = core.map(wardMultiblock -> wardMultiblock.master().asLong()).orElse(ward.anchor.asLong());
            int usedSlots = activeSlotsUsed.getOrDefault(slotKey, 0);
            if (usedSlots >= wardSlots) {
                if (usesGeneratedShell(ward.spellKey)) {
                    removeWardInfrastructure(level, ward);
                }
                continue;
            }
            activeSlotsUsed.put(slotKey, usedSlots + 1);

            if (!ward.enabled) {
                if (usesGeneratedShell(ward.spellKey)) {
                    removeWardInfrastructure(level, ward);
                }
                continue;
            }

            List<String> payloadKeys = SpellRegistry.payloadParts(ward.spellKey);
            if (!consumeWardPassiveCost(level, ward, payloadKeys)) {
                if (usesGeneratedShell(ward.spellKey)) {
                    removeWardInfrastructure(level, ward);
                }
                continue;
            }
            applyEnvironmentalEffects(level, ward, payloadKeys, currentLightPlayers);
            ward.tickCooldowns();
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ward.owner);
            ServerPlayer caster = owner != null ? owner : FakePlayerFactory.get(level, new GameProfile(ward.owner, "WardCore"));

            List<PayloadEffect> payloads = SpellRegistry.payloadEffectsExcluding(ward.spellKey, PASSIVE_WARD_PAYLOADS);
            if (payloads.isEmpty()) {
                continue;
            }

            TargetRule targetRule = TargetRule.fromShape(SpellRegistry.shapeKey(ward.spellKey));
            List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, ward.bounds, entity -> entity.isAlive() && ward.contains(entity.blockPosition()) && targetRule.matches(level, ward.owner, entity));
            for (LivingEntity entity : candidates) {
                if (ward.cooldown(entity) > 0) {
                    continue;
                }
                Spell spell = SpellRegistry.get(ward.spellKey);
                if (spell == null) {
                    continue;
                }
                WandData.WandSpellData wardSpell = new WandData.WandSpellData(ward.spellKey, ward.displayName, spell.manaCost(), spell.cooldownTicks())
                        .withLevel(ward.level);
                WandData data = new WandData("ward_stone", "Ward Stone", wardPower(ward.level), List.of(wardSpell), 0, 0);
                SpellContext context = new SpellContext(level, caster, new ItemStack(ModItems.WARD_STONE.get()), data, spell).withoutBeams().asAreaCast(ward.anchor.getCenter());
                SpellTarget target = SpellTarget.living(entity);
                boolean applied = false;
                if (!consumeWardActiveCost(level, ward, payloadKeys)) {
                    continue;
                }
                for (PayloadEffect payload : payloads) {
                    applied |= payload.apply(context, target);
                }
                if (applied) {
                    ward.setCooldown(entity, TRIGGER_COOLDOWN_TICKS);
                }
            }
        }
        if (changed) {
            setDirty();
        }
        syncLightWardState(level, currentLightPlayers);
        syncCamouflageState(level);
    }

    private void syncCamouflageState(ServerLevel level) {
        syncCamouflageState(level, false);
    }

    private void syncCamouflageState(ServerLevel level, boolean force) {
        // Block selections can carry block-state / block-entity snapshots, so this
        // packet is intentionally slower than the old geometry-only heartbeat.
        // Selection edits call this method with force=true for immediate feedback.
        if (!force && level.getGameTime() % 40L != 0L) {
            return;
        }
        List<CamouflageSyncPacket.Zone> zones = new ArrayList<>();
        Set<Long> seenAnchors = new HashSet<>();
        for (ActiveWard ward : wards) {
            if (!ward.enabled || !ward.camouflageInitialized
                    || !SpellRegistry.payloadParts(ward.spellKey).contains("camouflage")
                    || !ward.territory.valid || !seenAnchors.add(ward.anchor.asLong())) {
                continue;
            }
            WardTerritory territory = ward.territory;
            String shape = territory.legacyGeometry ? "LEGACY" : territory.shape.name();
            List<BlockPos> points = territory.shape == TerritoryShape.CUSTOM && !territory.legacyGeometry
                    ? customBoundaryPoints(level, territory.anchor)
                    : List.of();
            AABB bounds = territory.bounds;

            List<CamouflageSyncPacket.HiddenBlock> hiddenBlocks = new ArrayList<>();
            for (long packed : territory.camouflageHiddenBlocks) {
                BlockPos hiddenPos = BlockPos.of(packed);
                if (!level.hasChunkAt(hiddenPos)) {
                    continue;
                }
                BlockState state = level.getBlockState(hiddenPos);
                if (state.isAir()) {
                    continue;
                }
                BlockEntity blockEntity = level.getBlockEntity(hiddenPos);
                CompoundTag blockEntityTag = blockEntity == null ? null : blockEntity.getUpdateTag();
                hiddenBlocks.add(new CamouflageSyncPacket.HiddenBlock(hiddenPos, Block.getId(state), blockEntityTag));
            }

            zones.add(new CamouflageSyncPacket.Zone(territory.anchor, shape, territory.radius,
                    bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ,
                    points, hiddenBlocks));
        }
        ModNetwork.syncCamouflage(level, zones);
    }

    private void syncLightWardState(ServerLevel level, Set<ServerPlayer> currentLightPlayers) {
        Set<UUID> currentIds = new HashSet<>();
        for (ServerPlayer player : currentLightPlayers) {
            currentIds.add(player.getUUID());
            if (!playersInLightWards.contains(player.getUUID())) {
                ModNetwork.syncWardLight(player, true);
            }
        }

        playersInLightWards.removeIf(playerId -> {
            if (currentIds.contains(playerId)) {
                return false;
            }
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
            if (player != null) {
                ModNetwork.syncWardLight(player, false);
            }
            return true;
        });
        playersInLightWards.addAll(currentIds);
    }

    private static void applyEnvironmentalEffects(ServerLevel level, ActiveWard ward, List<String> payloadKeys, Set<ServerPlayer> currentLightPlayers) {
        boolean antiFire = payloadKeys.contains("anti_fire");
        boolean airBubble = payloadKeys.contains(AIR_BUBBLE_PAYLOAD);
        // Air Bubble no longer behaves like a perpetual Anti-Water scan. It creates
        // a sealed shell and displaces the water once. Anti-Water/Air keep their
        // normal rolling environmental scan behavior.
        boolean antiWater = payloadKeys.contains("anti_water") || payloadKeys.contains("air");
        boolean light = payloadKeys.contains("light");
        boolean dark = payloadKeys.contains("dark");
        boolean temporal = payloadKeys.contains("temporal");
        boolean stasis = payloadKeys.contains("stasis");
        boolean fertility = payloadKeys.contains("fertility");
        boolean camouflage = payloadKeys.contains("camouflage");
        boolean alarm = payloadKeys.contains("alarm");
        boolean antiDecay = payloadKeys.contains("anti_decay");
        boolean antiProjectile = payloadKeys.contains(ANTI_PROJECTILE_PAYLOAD);
        boolean cleanse = payloadKeys.contains("cleanse");
        boolean dispel = payloadKeys.contains("dispel");
        boolean entryFilter = payloadKeys.contains("entry_filter");
        boolean freeze = payloadKeys.contains("freeze");
        boolean grow = payloadKeys.contains("grow");
        boolean lockdown = payloadKeys.contains("lockdown");
        boolean manaDrain = payloadKeys.contains("mana_drain");
        boolean reflectProjectile = payloadKeys.contains("reflect_projectile");
        boolean reveal = payloadKeys.contains("reveal");
        boolean sanctuary = payloadKeys.contains("sanctuary");
        boolean thaw = payloadKeys.contains("thaw");
        boolean weakening = payloadKeys.contains("weakening");
        boolean weather = payloadKeys.contains(WEATHER_PAYLOAD);
        if (!antiFire && !antiWater && !airBubble && !light && !dark && !temporal && !stasis && !fertility && !camouflage
                && !alarm && !antiDecay && !antiProjectile && !cleanse && !dispel && !entryFilter && !freeze
                && !grow && !lockdown && !manaDrain && !reflectProjectile && !reveal && !sanctuary && !thaw
                && !weakening && !weather) {
            return;
        }

        if (airBubble) {
            initializeStableAirBubble(level, ward);
        }
        if (light) {
            initializeContainedLightWard(level, ward);
        }
        if (camouflage) {
            initializeStableCamouflage(level, ward);
        }
        if (antiProjectile || reflectProjectile || dispel) {
            handleProjectiles(level, ward, antiProjectile || dispel, reflectProjectile);
        }

        boolean needsBlockScan = antiFire || antiWater || light || fertility || antiDecay || freeze || grow || thaw || weather;
        if (needsBlockScan) {
            for (BlockPos pos : ward.nextScanBatch(ENVIRONMENT_SCAN_PER_TICK * environmentThroughputMultiplier(ward.level))) {
                BlockState state = level.getBlockState(pos);
            if (antiWater && clearWater(level, pos, state)) {
                continue;
            }
            if (freeze && freezeBlock(level, pos, state)) {
                continue;
            }
            if (thaw && thawBlock(level, pos, state)) {
                continue;
            }
            if ((antiDecay || weather) && preserveEnvironment(level, pos, state, antiDecay, weather)) {
                continue;
            }
            if (antiFire) {
                if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    continue;
                }
                if (state.is(Blocks.LAVA)) {
                    level.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), 3);
                    continue;
                }
            }
            if ((fertility || light || grow) && level.getGameTime() % Math.max(1, growthInterval(light, fertility, grow) / environmentThroughputMultiplier(ward.level)) == 0 && state.getBlock() instanceof BonemealableBlock growable && growable.isValidBonemealTarget(level, pos, state, false)) {
                growable.performBonemeal(level, level.random, pos, state);
            }
        }

        }

        // Light Ward viewer membership must be evaluated EVERY tick. The full entity scan
        // below is throttled to once per 10 ticks; if membership were only gathered there,
        // the player set would be empty on the other 9 ticks and syncLightWardState would
        // send inactive/active packets back and forth, making the ward light flicker.
        if (light) {
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && ward.contains(player.blockPosition())) {
                    currentLightPlayers.add(player);
                }
            }
        }

        boolean needsFastEntityTick = entryFilter || lockdown;
        if (!needsFastEntityTick && level.getGameTime() % 10 != 0) {
            return;
        }

        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, ward.bounds, entity -> entity.isAlive() && ward.contains(entity.blockPosition()));
        for (LivingEntity entity : entities) {
            if (antiFire) {
                entity.clearFire();
            }
            boolean targeted = wardTargetsEntity(level, ward, entity);
            boolean alarmReady = alarm && targeted && ward.alarmCooldown(entity) <= 0;
            boolean needsActiveEntityCharge = alarmReady
                    || entryFilter && targeted
                    || lockdown && targeted
                    || light && entity.getType().getCategory() == MobCategory.MONSTER && entity.isInvertedHealAndHarm()
                    || dark
                    || reveal
                    || cleanse
                    || dispel
                    || sanctuary
                    || weakening && targeted
                    || manaDrain && targeted && entity instanceof ServerPlayer && level.getGameTime() % 20 == 0
                    || temporal
                    || stasis;
            if (needsActiveEntityCharge && !get(level).consumeWardActiveCost(level, ward, payloadKeys)) {
                continue;
            }
            if (alarmReady) {
                notifyWardAlarm(level, ward, entity);
                ward.setAlarmCooldown(entity, Math.max(60, 200 - Math.min(140, Math.max(0, ward.level - 1) * 15)));
            }
            if (entryFilter && targeted) {
                ejectFromWard(ward, entity);
                continue;
            }
            if (lockdown && targeted) {
                ward.lockdownEntities.add(entity.getUUID());
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, Math.min(4, 1 + (ward.level - 1) / 3), true, false));
            }
            if (antiWater || payloadKeys.contains("air") || airBubble) {
                entity.setAirSupply(entity.getMaxAirSupply());
                entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false));
            }
            if (light && entity instanceof ServerPlayer player) {
                currentLightPlayers.add(player);
            }
            if (light && entity.getType().getCategory() == MobCategory.MONSTER && entity.isInvertedHealAndHarm()) {
                entity.setSecondsOnFire(6 + Math.max(1, Math.round(2.0F * (float) Math.sqrt(Math.max(1, ward.level)))));
            }
            if (dark) {
                entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, Math.min(3, (ward.level - 1) / 3), true, false));
            }
            if (reveal) {
                entity.removeEffect(MobEffects.INVISIBILITY);
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, true, false));
            }
            if (cleanse) {
                cleanseEntity(entity);
            }
            if (dispel) {
                MagicStatusEffects.nullify(entity);
            }
            if (sanctuary) {
                applySanctuary(level, ward, entity);
            }
            if (weakening && targeted) {
                int weakeningAmplifier = Math.min(10, (int) Math.floor(Math.sqrt(Math.max(0, ward.level - 1))));
                entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, weakeningAmplifier, true, false));
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, weakeningAmplifier, true, false));
            }
            if (manaDrain && targeted && entity instanceof ServerPlayer player && level.getGameTime() % 20 == 0) {
                PlayerMana mana = PlayerMana.get(player);
                int drain = Math.max(1, 1 + Math.round(2.0F * (float) Math.sqrt(Math.max(0, ward.level - 1))));
                mana.spend(Math.min(drain, mana.mana()));
                ModNetwork.syncMana(player, mana);
            }
            if (temporal) {
                int temporalAmplifier = Math.min(3, (ward.level - 1) / 3);
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, temporalAmplifier, true, false));
                entity.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 80, temporalAmplifier, true, false));
            }
            if (stasis) {
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, Math.min(5, 2 + (ward.level - 1) / 2), true, false));
                entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 80, Math.min(4, 1 + (ward.level - 1) / 3), true, false));
            }
        }
        if (lockdown) {
            enforceLockdown(level, ward);
        }
    }

    private static int environmentThroughputMultiplier(int level) {
        // Higher levels keep improving environmental work, but only logarithmically to protect
        // server tick time. Lv.1=1x, Lv.4=3x, Lv.16=5x, Lv.256=9x, etc.
        int normalized = Math.max(1, level);
        return Math.max(1, 1 + (31 - Integer.numberOfLeadingZeros(normalized)));
    }

    private static boolean clearWater(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getFluidState().is(FluidTags.WATER)) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            level.setBlock(pos, state.setValue(BlockStateProperties.WATERLOGGED, false), 3);
        } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        return true;
    }

    private static boolean freezeBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getFluidState().is(FluidTags.WATER)) {
            level.setBlock(pos, Blocks.ICE.defaultBlockState(), 3);
            return true;
        }
        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            return true;
        }
        return false;
    }

    private static boolean thawBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.FROSTED_ICE)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            return true;
        }
        if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            return true;
        }
        return false;
    }

    private static boolean preserveEnvironment(ServerLevel level, BlockPos pos, BlockState state, boolean antiDecay, boolean weather) {
        if (antiDecay && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT)) {
            level.setBlock(pos, state.setValue(LeavesBlock.PERSISTENT, true), 3);
            return true;
        }
        if (antiDecay && state.hasProperty(FarmBlock.MOISTURE) && state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
            level.setBlock(pos, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), 3);
            return true;
        }
        if (weather && (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            return true;
        }
        return false;
    }

    private static void cleanseEntity(LivingEntity entity) {
        MagicStatusEffects.cleanse(entity);
    }

    private static void applySanctuary(ServerLevel level, ActiveWard ward, LivingEntity entity) {
        if (entity instanceof ServerPlayer player && get(level).isOwnerOrAlly(level, ward, player)) {
            if (level.getGameTime() % 40 == 0) {
                player.heal(1.0F + 0.75F * (float) Math.sqrt(Math.max(0, ward.level - 1)));
            }
            return;
        }
        if (entity.getType().getCategory() == MobCategory.MONSTER) {
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, Math.min(4, 1 + (ward.level - 1) / 3), true, false));
            ejectFromWard(ward, entity);
        }
    }

    private static boolean wardTargetsEntity(ServerLevel level, ActiveWard ward, LivingEntity entity) {
        TargetRule targetRule = TargetRule.fromShape(SpellRegistry.shapeKey(ward.spellKey));
        return targetRule.matches(level, ward.owner, entity);
    }

    private static void ejectFromWard(ActiveWard ward, LivingEntity entity) {
        Vec3 center = ward.bounds.getCenter();
        Vec3 delta = entity.position().subtract(center);
        double ax = Math.abs(delta.x);
        double ay = Math.abs(delta.y);
        double az = Math.abs(delta.z);
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();
        if (ax >= ay && ax >= az) {
            x = delta.x >= 0.0D ? ward.bounds.maxX + 0.35D : ward.bounds.minX - 0.35D;
        } else if (az >= ax && az >= ay) {
            z = delta.z >= 0.0D ? ward.bounds.maxZ + 0.35D : ward.bounds.minZ - 0.35D;
        } else {
            y = delta.y >= 0.0D ? ward.bounds.maxY + 0.35D : ward.bounds.minY - 0.35D;
        }
        entity.teleportTo(x, y, z);
        Vec3 push = entity.position().subtract(center).normalize().scale(0.45D);
        entity.setDeltaMovement(push.x, Math.max(0.08D, push.y), push.z);
        entity.hurtMarked = true;
    }

    private static void handleProjectiles(ServerLevel level, ActiveWard ward, boolean discard, boolean reflect) {
        List<Projectile> projectiles = level.getEntitiesOfClass(Projectile.class, ward.bounds.inflate(1.0D), projectile -> projectile.isAlive() && ward.contains(projectile.blockPosition()));
        for (Projectile projectile : projectiles) {
            if (reflect) {
                reflectProjectile(ward, projectile);
            } else if (discard) {
                projectile.discard();
            }
        }
    }

    private static void reflectProjectile(ActiveWard ward, Projectile projectile) {
        long anchor = projectile.getPersistentData().getLong(PROJECTILE_REFLECT_TAG);
        if (anchor == ward.anchor.asLong()) {
            return;
        }
        projectile.getPersistentData().putLong(PROJECTILE_REFLECT_TAG, ward.anchor.asLong());
        Vec3 center = ward.bounds.getCenter();
        Vec3 away = projectile.position().subtract(center).normalize();
        if (away.lengthSqr() < 0.01D) {
            away = new Vec3(0.0D, 0.1D, 1.0D);
        }
        double speed = Math.max(0.8D, projectile.getDeltaMovement().length());
        projectile.setDeltaMovement(away.scale(speed));
        projectile.hurtMarked = true;
    }

    private static void notifyWardAlarm(ServerLevel level, ActiveWard ward, LivingEntity entity) {
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ward.owner);
        if (owner == null) {
            return;
        }
        PlayerTitles.show(owner,
                Component.literal("Ward Alarm").withStyle(ChatFormatting.GOLD),
                Component.literal(entity.getDisplayName().getString() + " entered " + ward.anchor.toShortString()).withStyle(ChatFormatting.YELLOW),
                5, 35, 10);
        level.sendParticles(ParticleTypes.NOTE, ward.anchor.getX() + 0.5D, ward.anchor.getY() + 1.2D, ward.anchor.getZ() + 0.5D, 8, 0.35D, 0.35D, 0.35D, 0.0D);
    }

    private static void enforceLockdown(ServerLevel level, ActiveWard ward) {
        if (ward.lockdownEntities.isEmpty()) {
            return;
        }
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, ward.bounds.inflate(4.0D), entity -> entity.isAlive() && ward.lockdownEntities.contains(entity.getUUID()));
        for (LivingEntity entity : nearby) {
            if (!ward.contains(entity.blockPosition())) {
                Vec3 center = ward.bounds.getCenter();
                entity.teleportTo(center.x, Math.max(ward.bounds.minY + 1.0D, center.y), center.z);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.hurtMarked = true;
            }
        }
        ward.lockdownEntities.removeIf(entityId -> nearby.stream().noneMatch(entity -> entity.getUUID().equals(entityId)));
    }

    private static void removeWardInfrastructure(ServerLevel level, ActiveWard ward) {
        List<String> payloads = SpellRegistry.payloadParts(ward.spellKey);
        boolean hasLight = payloads.contains("light");
        boolean hasAirBubble = payloads.contains(AIR_BUBBLE_PAYLOAD);
        boolean hasCamouflage = payloads.contains("camouflage");

        // Light Ward no longer owns world infrastructure. Clean up legacy generated
        // light blocks once, then avoid rescanning the entire territory every tick when
        // a light-only ward is disabled or underpowered.
        if (hasLight && !ward.containedLightInitialized) {
            initializeContainedLightWard(level, ward);
        }
        if (hasLight && !hasAirBubble && !hasCamouflage) {
            return;
        }

        // Once an Air Bubble has already been torn down, do not rescan the entire
        // territory on every powerless/disabled tick just to discover there is
        // nothing left to clean up. Other generated infrastructure still gets its
        // normal cleanup path.
        if (hasAirBubble && !ward.airBubbleInitialized && !hasLight && !hasCamouflage && ward.camouflageSpaces.isEmpty()) {
            return;
        }
        if (hasCamouflage && !ward.camouflageInitialized && !hasLight && !hasAirBubble && ward.camouflageSpaces.isEmpty()) {
            return;
        }

        for (long space : ward.spaces) {
            BlockPos pos = BlockPos.of(space);
            if (level.getBlockState(pos).is(ModBlocks.WARD.get()) || level.getBlockState(pos).is(ModBlocks.WARD_BOUNDARY.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        for (long camouflageSpace : Set.copyOf(ward.camouflageSpaces)) {
            restoreCamouflagePosition(level, ward, BlockPos.of(camouflageSpace));
        }
        ward.camouflageSpaces.clear();
        ward.airBubbleInitialized = false;
        ward.camouflageInitialized = false;
    }

    /**
     * Light wards are viewer-contained rather than world-light blocks. Vanilla block
     * light propagates beyond an arbitrary ward shape, which makes the ward visible
     * outside its territory. Players inside already receive the client light state via
     * {@link #syncLightWardState}; this one-time cleanup removes legacy generated light
     * blocks so no physical block-light can leak across the boundary.
     */
    private static void initializeContainedLightWard(ServerLevel level, ActiveWard ward) {
        if (ward.containedLightInitialized) {
            return;
        }

        for (long space : ward.spaces) {
            BlockPos pos = BlockPos.of(space);
            BlockState state = level.getBlockState(pos);
            // `ourmagic:ward` is the old invisible level-15 light source. Remove only
            // that block; Ward Boundary belongs to systems such as Air Bubble and may
            // be shared by another module on the same core.
            if (state.is(ModBlocks.WARD.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        ward.containedLightInitialized = true;
    }

    /**
     * Creates the Air Bubble infrastructure once. The shell is based on the actual
     * territory topology (Sphere/Cube/Custom), not merely the territory AABB.
     *
     * The important ordering is shell first, water second: once every exposed ward
     * surface is sealed, the interior can be dewatered without vanilla fluid flow
     * continuously racing the ward and causing block-update churn.
     */
    private static void initializeStableAirBubble(ServerLevel level, ActiveWard ward) {
        if (ward.airBubbleInitialized || ward.spaces.isEmpty()) {
            return;
        }

        BlockState boundaryState = ModBlocks.WARD_BOUNDARY.get()
                .defaultBlockState()
                .setValue(WardBoundaryBlock.WATER_TEXTURED, true);

        Set<Long> shellSpaces = new HashSet<>();
        for (long space : ward.spaces) {
            BlockPos pos = BlockPos.of(space);
            if (isAirBubbleSurfacePosition(ward, pos)) {
                shellSpaces.add(space);
            }
        }

        // Pass 1: seal every exposed face of the real territory. Existing solid
        // terrain/buildings are preserved and themselves form part of the seal.
        for (long space : shellSpaces) {
            BlockPos pos = BlockPos.of(space);
            BlockState state = level.getBlockState(pos);

            if (state.hasProperty(BlockStateProperties.WATERLOGGED)
                    && state.getValue(BlockStateProperties.WATERLOGGED)) {
                state = state.setValue(BlockStateProperties.WATERLOGGED, false);
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }

            if (state.is(ModBlocks.WARD_BOUNDARY.get())) {
                if (!state.equals(boundaryState)) {
                    level.setBlock(pos, boundaryState, Block.UPDATE_CLIENTS);
                }
                continue;
            }

            if (state.isAir()
                    || state.is(ModBlocks.WARD.get())
                    || state.getFluidState().is(FluidTags.WATER)) {
                level.setBlock(pos, boundaryState, Block.UPDATE_CLIENTS);
            }
        }

        // Pass 2: with the shell closed, displace only water from the interior.
        // Solid blocks are never excavated; submerged structures are simply dried.
        for (long space : ward.spaces) {
            if (shellSpaces.contains(space)) {
                continue;
            }
            BlockPos pos = BlockPos.of(space);
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(BlockStateProperties.WATERLOGGED)
                    && state.getValue(BlockStateProperties.WATERLOGGED)) {
                level.setBlock(pos, state.setValue(BlockStateProperties.WATERLOGGED, false), Block.UPDATE_CLIENTS);
            } else if (state.getFluidState().is(FluidTags.WATER)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        ward.airBubbleInitialized = true;
    }

    /** A topology-aware surface test that works for Sphere, Cube and Custom wards. */
    private static boolean isAirBubbleSurfacePosition(ActiveWard ward, BlockPos pos) {
        if (!ward.contains(pos)) {
            return false;
        }
        for (Direction direction : AIR_BUBBLE_SURFACE_DIRECTIONS) {
            if (!ward.contains(pos.relative(direction))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Initializes Camouflage without creating any server-side facade. Old
     * placeholder blocks from pre-1.3.12 worlds are restored once; current
     * camouflage is entirely client-side. Entities are hidden by territory and
     * blocks are hidden only when the owner explicitly selects them.
     */
    private static void initializeStableCamouflage(ServerLevel level, ActiveWard ward) {
        if (ward.spaces.isEmpty()) {
            return;
        }

        // 1.3.12+: Camouflage is a render/information barrier, not a world-block
        // facade. Restore every placeholder made by older versions exactly once.
        if (!ward.camouflageSpaces.isEmpty()) {
            for (long packed : Set.copyOf(ward.camouflageSpaces)) {
                restoreCamouflagePosition(level, ward, BlockPos.of(packed));
            }
            ward.camouflageSpaces.clear();
        }

        if (ward.camouflageInitialized) {
            return;
        }

        ward.camouflageInitialized = true;
        clearExistingCrossBoundaryTargets(level, ward);
        WorldWards data = get(level);
        data.setDirty();
        data.syncCamouflageState(level, true);
    }

    private static Set<Long> camouflageShellTargets(ServerLevel level, ActiveWard ward) {
        Set<Long> targets = new HashSet<>();
        for (long space : ward.spaces) {
            BlockPos pos = BlockPos.of(space);
            if (!isBoundaryPosition(ward, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (isCamouflageOverlaySafe(state, ward, pos)) {
                targets.add(space);
                continue;
            }
            if (isFullyOccluding(level, pos, state)) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                BlockPos outside = pos.relative(direction);
                if (ward.contains(outside)) {
                    continue;
                }
                BlockState outsideState = level.getBlockState(outside);
                if (isCamouflageOverlaySafe(outsideState, ward, outside)) {
                    targets.add(outside.asLong());
                }
            }
        }
        targets.addAll(linkedPerimeters(level, ward.anchor));
        return targets;
    }

    private static boolean isFullyOccluding(ServerLevel level, BlockPos pos, BlockState state) {
        return state.canOcclude() && Block.isShapeFullBlock(state.getOcclusionShape(level, pos));
    }

    private static boolean isCamouflageOverlaySafe(BlockState state, ActiveWard ward, BlockPos pos) {
        if (state.hasBlockEntity() && !state.is(ModBlocks.WARD_CAMOUFLAGE.get())) {
            return false;
        }
        if (state.is(ModBlocks.WARD_STONE.get())) {
            return false;
        }
        return state.isAir()
                || !state.getFluidState().isEmpty()
                || state.is(ModBlocks.WARD.get())
                || state.is(ModBlocks.WARD_BOUNDARY.get())
                || state.is(ModBlocks.WARD_CAMOUFLAGE.get())
                || state.is(ModBlocks.WARD_PERIMETER_STONE.get())
                || ward.camouflageSpaces.contains(pos.asLong());
    }

    private static void clearExistingCrossBoundaryTargets(ServerLevel level, ActiveWard ward) {
        AABB search = ward.bounds.inflate(64.0D);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, search, Mob::isAlive)) {
            LivingEntity target = mob.getTarget();
            if (target != null && !ward.contains(mob.blockPosition()) && ward.contains(target.blockPosition())) {
                mob.setTarget(null);
            }
            LivingEntity revenge = mob.getLastHurtByMob();
            if (revenge != null && !ward.contains(mob.blockPosition()) && ward.contains(revenge.blockPosition())) {
                mob.setLastHurtByMob(null);
            }
        }
    }

    /**
     * True when an outside viewer must not be shown a particle/energy transfer
     * associated with either endpoint. Used by Magic Flow visualization so a
     * visible trail cannot point straight at a camouflaged Ward Core.
     */
    public static boolean hideParticleTransferFrom(ServerLevel level, BlockPos observer, BlockPos from, BlockPos to) {
        for (ActiveWard ward : get(level).wards) {
            if (!ward.enabled || !ward.camouflageInitialized
                    || !SpellRegistry.payloadParts(ward.spellKey).contains("camouflage")) {
                continue;
            }
            if (!ward.contains(observer) && (ward.contains(from) || ward.contains(to))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Generic server-side visibility test for a visual effect originating inside
     * a Camouflage territory. This complements the client particle render filter:
     * effects with spread can otherwise briefly escape across the boundary before
     * their particle centers are inside the hidden volume.
     */
    public static boolean hideParticleEffectFrom(ServerLevel level, BlockPos observer, BlockPos effectPosition) {
        return hiddenBehindCamouflage(level, observer, effectPosition)
                || hiddenBlockBehindCamouflage(level, observer, effectPosition);
    }

    private static boolean hiddenBehindCamouflage(ServerLevel level, BlockPos observer, BlockPos target) {
        // Entity / AI visibility remains automatic for the entire territory.
        for (ActiveWard ward : get(level).wards) {
            if (!ward.enabled || !ward.camouflageInitialized || !SpellRegistry.payloadParts(ward.spellKey).contains("camouflage")) {
                continue;
            }
            if (ward.contains(target) && !ward.contains(observer)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hiddenBlockBehindCamouflage(ServerLevel level, BlockPos observer, BlockPos target) {
        // Block visibility is explicitly selected by the Ward owner. This keeps
        // camouflage predictable and avoids generated shells/projection domes.
        WorldWards data = get(level);
        for (ActiveWard ward : data.wards) {
            if (!ward.enabled || !ward.camouflageInitialized || !SpellRegistry.payloadParts(ward.spellKey).contains("camouflage")) {
                continue;
            }
            if (!ward.contains(observer)
                    && ward.territory.camouflageHiddenBlocks.contains(target.asLong())) {
                return true;
            }
        }
        return false;
    }

    private static void addCamouflageTerrainBlendTargets(ServerLevel level, ActiveWard ward, Set<Long> targets) {
        int minX = (int) Math.floor(ward.bounds.minX);
        int minZ = (int) Math.floor(ward.bounds.minZ);
        int maxX = (int) Math.ceil(ward.bounds.maxX) - 1;
        int maxY = (int) Math.ceil(ward.bounds.maxY) - 1;
        int maxZ = (int) Math.ceil(ward.bounds.maxZ) - 1;

        for (int x = minX - CAMOUFLAGE_BLEND_RADIUS; x <= maxX + CAMOUFLAGE_BLEND_RADIUS; x++) {
            for (int z = minZ - CAMOUFLAGE_BLEND_RADIUS; z <= maxZ + CAMOUFLAGE_BLEND_RADIUS; z++) {
                int distance = distanceOutsideFootprint(x, z, minX, minZ, maxX, maxZ);
                if (distance > CAMOUFLAGE_BLEND_RADIUS) {
                    continue;
                }

                if (distance == 0) {
                    addCamouflageTopRelief(level, ward, targets, x, maxY, z);
                    continue;
                }

                int surfaceY = naturalSurfaceY(level, ward, x, z);
                if (surfaceY == Integer.MIN_VALUE) {
                    continue;
                }

                int edgeY = Math.min(maxY, surfaceY + CAMOUFLAGE_MAX_RISE);
                if (edgeY <= surfaceY) {
                    continue;
                }

                double blend = (CAMOUFLAGE_BLEND_RADIUS + 1 - distance) / (double) (CAMOUFLAGE_BLEND_RADIUS + 1);
                int relief = Math.floorMod(camouflageNoise(new BlockPos(x, edgeY, z), 71), 3) - 1;
                int targetY = surfaceY + (int) Math.round((edgeY - surfaceY) * blend) + relief;
                targetY = Math.max(surfaceY, Math.min(edgeY, targetY));
                for (int y = surfaceY + 1; y <= targetY; y++) {
                    addCamouflageTarget(level, ward, targets, new BlockPos(x, y, z));
                }
            }
        }
    }

    private static int distanceOutsideFootprint(int x, int z, int minX, int minZ, int maxX, int maxZ) {
        int dx = x < minX ? minX - x : x > maxX ? x - maxX : 0;
        int dz = z < minZ ? minZ - z : z > maxZ ? z - maxZ : 0;
        return Math.max(dx, dz);
    }

    private static void addCamouflageTopRelief(ServerLevel level, ActiveWard ward, Set<Long> targets, int x, int topY, int z) {
        int height = camouflageTopRelief(new BlockPos(x, topY, z));
        for (int y = 1; y <= height; y++) {
            addCamouflageTarget(level, ward, targets, new BlockPos(x, topY + y, z));
        }
    }

    private static void addCamouflageTarget(ServerLevel level, ActiveWard ward, Set<Long> targets, BlockPos pos) {
        if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight() || ward.contains(pos)) {
            return;
        }
        targets.add(pos.asLong());
    }

    private static int naturalSurfaceY(ServerLevel level, ActiveWard ward, int x, int z) {
        int startY = Math.min(level.getMaxBuildHeight() - 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + CAMOUFLAGE_MAX_RISE);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, startY, z);
        for (int y = startY; y >= level.getMinBuildHeight(); y--) {
            pos.setY(y);
            BlockState state = level.getBlockState(pos);
            if (isNaturalTerrainSurface(state, ward, pos)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isNaturalTerrainSurface(BlockState state, ActiveWard ward, BlockPos pos) {
        return !ward.camouflageSpaces.contains(pos.asLong())
                && !state.isAir()
                && state.getFluidState().isEmpty()
                && !state.is(ModBlocks.WARD.get())
                && !state.is(ModBlocks.WARD_STONE.get())
                && !state.is(ModBlocks.WARD_PERIMETER_STONE.get())
                && !state.is(ModBlocks.WARD_CAMOUFLAGE.get())
                && !state.is(ModBlocks.WARD_BOUNDARY.get());
    }

    private static int camouflageTopRelief(BlockPos pos) {
        int noise = Math.floorMod(camouflageNoise(pos, 43), 13);
        if (noise == 0) {
            return 3;
        }
        if (noise <= 3) {
            return 2;
        }
        return noise <= 7 ? 1 : 0;
    }

    private static int camouflageNoise(BlockPos pos, int salt) {
        long value = pos.asLong() ^ (long) salt * 0x9E3779B97F4A7C15L;
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (int) value;
    }

    private static boolean isCamouflageReplaceable(BlockState state, ActiveWard ward, BlockPos pos) {
        if (state.is(ModBlocks.WARD_STONE.get())) {
            return false;
        }
        return state.isAir()
                || state.is(ModBlocks.WARD.get())
                || state.is(ModBlocks.WARD_BOUNDARY.get())
                || state.is(ModBlocks.WARD_CAMOUFLAGE.get())
                || state.is(ModBlocks.WARD_PERIMETER_STONE.get())
                || ward.camouflageSpaces.contains(pos.asLong());
    }

    private static void setCamouflagePlaceholder(ServerLevel level, BlockPos pos, BlockState mimicState) {
        BlockState placeholder = ModBlocks.WARD_CAMOUFLAGE.get().defaultBlockState();
        BlockState original = level.getBlockState(pos);
        boolean alreadyCamouflage = original.is(ModBlocks.WARD_CAMOUFLAGE.get());
        if (!alreadyCamouflage) {
            level.setBlock(pos, placeholder, 3);
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof WardCamouflageBlockEntity camouflageBlockEntity) {
            if (!alreadyCamouflage) {
                camouflageBlockEntity.rememberOriginalState(original);
            }
            camouflageBlockEntity.setMimicState(mimicState);
        }
    }

    private static void restoreCamouflagePosition(ServerLevel level, ActiveWard ward, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof WardCamouflageBlockEntity camouflageBlockEntity && camouflageBlockEntity.hasOriginalState()) {
            level.setBlock(pos, camouflageBlockEntity.originalState(), 3);
            return;
        }
        if (isLinkedPerimeterForWard(level, ward, pos)) {
            level.setBlock(pos, ModBlocks.WARD_PERIMETER_STONE.get().defaultBlockState(), 3);
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    private static boolean isLinkedPerimeterForWard(ServerLevel level, ActiveWard ward, BlockPos pos) {
        Long anchor = get(level).perimeterLinks.get(pos.asLong());
        return anchor != null && anchor == ward.anchor.asLong();
    }

    private static Optional<BlockState> camouflageStateFor(ServerLevel level, ActiveWard ward, BlockPos pos) {
        List<Direction> outwardDirections = outwardDirections(ward, pos);
        Optional<BlockState> faceState = firstCamouflageState(level, pos, outwardDirections);
        if (faceState.isPresent()) {
            return Optional.of(stableCamouflageState(level, ward, pos, faceState.get()));
        }

        CamouflageCandidate best = null;
        for (int radius = 1; radius <= 4; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.max(Math.abs(dx), Math.abs(dy)), Math.abs(dz)) != radius) {
                            continue;
                        }
                        BlockPos samplePos = pos.offset(dx, dy, dz);
                        BlockState sample = level.getBlockState(samplePos);
                        if (!isUsableCamouflageState(sample)) {
                            continue;
                        }
                        int score = camouflageScore(ward, pos, samplePos, outwardDirections);
                        if (best == null || score < best.score()) {
                            best = new CamouflageCandidate(sample, score);
                        }
                    }
                }
            }
            if (best != null && best.score() < 1000) {
                break;
            }
        }
        return best == null
                ? fallbackCamouflageStateFor(level, ward, pos)
                : Optional.of(stableCamouflageState(level, ward, pos, best.state()));
    }

    private static Optional<BlockState> fallbackCamouflageStateFor(ServerLevel level, ActiveWard ward, BlockPos pos) {
        CamouflageCandidate best = null;
        int minY = Math.max(level.getMinBuildHeight(), pos.getY() - CAMOUFLAGE_MAX_RISE - 12);
        for (int radius = 0; radius <= CAMOUFLAGE_BLEND_RADIUS + 4; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    for (int y = pos.getY(); y >= minY; y--) {
                        BlockPos samplePos = new BlockPos(pos.getX() + dx, y, pos.getZ() + dz);
                        BlockState sample = level.getBlockState(samplePos);
                        if (!isUsableCamouflageState(sample)) {
                            continue;
                        }
                        int score = dx * dx + dz * dz + (pos.getY() - y) * 3 + (ward.contains(samplePos) ? 900 : 0);
                        if (best == null || score < best.score()) {
                            best = new CamouflageCandidate(sample, score);
                        }
                    }
                }
            }
            if (best != null) {
                return Optional.of(stableCamouflageState(level, ward, pos, best.state()));
            }
        }
        return Optional.of(Blocks.STONE.defaultBlockState());
    }

    private static Optional<BlockState> firstCamouflageState(ServerLevel level, BlockPos pos, List<Direction> outwardDirections) {
        Iterable<Direction> directions = outwardDirections.isEmpty() ? List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP) : outwardDirections;
        for (Direction direction : directions) {
            BlockPos.MutableBlockPos samplePos = pos.relative(direction).mutable();
            for (int i = 0; i < 4; i++) {
                BlockState sample = level.getBlockState(samplePos);
                if (isUsableCamouflageState(sample)) {
                    return Optional.of(sample);
                }
                samplePos.move(direction);
            }
        }
        return Optional.empty();
    }

    private static int camouflageScore(ActiveWard ward, BlockPos target, BlockPos sample, List<Direction> outwardDirections) {
        int dx = sample.getX() - target.getX();
        int dy = sample.getY() - target.getY();
        int dz = sample.getZ() - target.getZ();
        int score = (dx * dx + dy * dy + dz * dz) * 12 + Math.abs(dy) * 9;
        boolean outsideWard = !ward.contains(sample);
        score += outsideWard ? 0 : 900;
        if (!outwardDirections.isEmpty() && isInOutwardDirection(target, sample, outwardDirections)) {
            score -= 160;
        }
        if (dy == 0) {
            score -= 40;
        }
        return score;
    }

    private static BlockState stableCamouflageState(ServerLevel level, ActiveWard ward, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof FallingBlock) || hasCamouflageSupport(level, ward, pos)) {
            return state;
        }
        if (state.is(Blocks.SAND)) {
            return Blocks.SANDSTONE.defaultBlockState();
        }
        if (state.is(Blocks.RED_SAND)) {
            return Blocks.RED_SANDSTONE.defaultBlockState();
        }
        if (state.is(Blocks.GRAVEL)) {
            return Blocks.STONE.defaultBlockState();
        }
        return Blocks.STONE.defaultBlockState();
    }

    private static boolean hasCamouflageSupport(ServerLevel level, ActiveWard ward, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        return belowState.isFaceSturdy(level, below, Direction.UP) || ward.camouflageSpaces.contains(below.asLong());
    }

    private static boolean isInOutwardDirection(BlockPos target, BlockPos sample, List<Direction> outwardDirections) {
        int dx = sample.getX() - target.getX();
        int dy = sample.getY() - target.getY();
        int dz = sample.getZ() - target.getZ();
        for (Direction direction : outwardDirections) {
            if (direction.getAxis() == Direction.Axis.X && Integer.signum(dx) == direction.getStepX()) {
                return true;
            }
            if (direction.getAxis() == Direction.Axis.Y && Integer.signum(dy) == direction.getStepY()) {
                return true;
            }
            if (direction.getAxis() == Direction.Axis.Z && Integer.signum(dz) == direction.getStepZ()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUsableCamouflageState(BlockState state) {
        return !state.isAir()
                && state.getFluidState().isEmpty()
                && !state.hasBlockEntity()
                && !state.is(ModBlocks.WARD.get())
                && !state.is(ModBlocks.WARD_STONE.get())
                && !state.is(ModBlocks.WARD_PERIMETER_STONE.get())
                && !state.is(ModBlocks.WARD_CAMOUFLAGE.get())
                && !state.is(ModBlocks.WARD_BOUNDARY.get())
                && (state.canOcclude() || state.getBlock() instanceof LeavesBlock);
    }

    private static List<Direction> outwardDirections(ActiveWard ward, BlockPos pos) {
        List<Direction> directions = new ArrayList<>(3);
        if (ward.contains(pos)) {
            for (Direction direction : Direction.values()) {
                if (!ward.contains(pos.relative(direction))) {
                    directions.add(direction);
                }
            }
            return directions;
        }
        for (Direction direction : Direction.values()) {
            if (ward.contains(pos.relative(direction))) {
                directions.add(direction.getOpposite());
            }
        }
        return directions;
    }

    private static boolean isBoundaryPosition(ActiveWard ward, BlockPos pos) {
        if (!ward.contains(pos)) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            if (!ward.contains(pos.relative(direction))) {
                return true;
            }
        }
        return false;
    }

    private static boolean shouldPlaceWardInterior(ActiveWard ward, BlockPos pos) {
        if (isBoundaryPosition(ward, pos)) {
            return false;
        }
        return ward.spaces.contains(pos.asLong());
    }

    private static int growthInterval(boolean light, boolean fertility, boolean grow) {
        if (grow && light) {
            return 2;
        }
        if (grow || light && fertility) {
            return 4;
        }
        return fertility ? 8 : 16;
    }

    private static void drawTerritoryOutline(ServerLevel level, WardTerritory territory) {
        if (territory.shape == TerritoryShape.CUSTOM) {
            List<BlockPos> points = customBoundaryPoints(level, territory.anchor);
            if (points.size() >= 3) {
                double lowY = territory.bounds.minY;
                double highY = territory.bounds.maxY;
                for (int i = 0; i < points.size(); i++) {
                    BlockPos current = points.get(i);
                    BlockPos next = points.get((i + 1) % points.size());
                    double x1 = current.getX() + 0.5D;
                    double z1 = current.getZ() + 0.5D;
                    double x2 = next.getX() + 0.5D;
                    double z2 = next.getZ() + 0.5D;
                    drawLine(level, x1, lowY, z1, x2, lowY, z2);
                    drawLine(level, x1, highY, z1, x2, highY, z2);
                    drawLine(level, x1, lowY, z1, x1, highY, z1);
                }
                return;
            }
        }
        if (territory.shape == TerritoryShape.SPHERE) {
            Vec3 center = territory.anchor.getCenter();
            double radius = territory.radius + 0.5D;
            drawCircle(level, center.x, center.y, center.z, radius, 0);
            drawCircle(level, center.x, center.y, center.z, radius, 1);
            drawCircle(level, center.x, center.y, center.z, radius, 2);
            return;
        }
        drawOutline(level, territory.bounds);
    }

    private static void drawCircle(ServerLevel level, double cx, double cy, double cz, double radius, int plane) {
        int steps = Math.max(24, (int) Math.ceil(radius * 8.0D));
        double previousX = plane == 2 ? cx : cx + radius;
        double previousY = plane == 0 ? cy : (plane == 1 ? cy : cy + radius);
        double previousZ = plane == 1 ? cz : cz;
        for (int i = 1; i <= steps; i++) {
            double angle = Math.PI * 2.0D * i / steps;
            double a = Math.cos(angle) * radius;
            double b = Math.sin(angle) * radius;
            double x;
            double y;
            double z;
            if (plane == 0) { // XZ
                x = cx + a;
                y = cy;
                z = cz + b;
            } else if (plane == 1) { // XY
                x = cx + a;
                y = cy + b;
                z = cz;
            } else { // YZ
                x = cx;
                y = cy + a;
                z = cz + b;
            }
            drawLine(level, previousX, previousY, previousZ, x, y, z);
            previousX = x;
            previousY = y;
            previousZ = z;
        }
    }

    private static void drawOutline(ServerLevel level, AABB bounds) {
        double minX = bounds.minX;
        double minY = bounds.minY;
        double minZ = bounds.minZ;
        double maxX = bounds.maxX;
        double maxY = bounds.maxY;
        double maxZ = bounds.maxZ;
        drawLine(level, minX, minY, minZ, maxX, minY, minZ);
        drawLine(level, minX, minY, maxZ, maxX, minY, maxZ);
        drawLine(level, minX, maxY, minZ, maxX, maxY, minZ);
        drawLine(level, minX, maxY, maxZ, maxX, maxY, maxZ);
        drawLine(level, minX, minY, minZ, minX, minY, maxZ);
        drawLine(level, maxX, minY, minZ, maxX, minY, maxZ);
        drawLine(level, minX, maxY, minZ, minX, maxY, maxZ);
        drawLine(level, maxX, maxY, minZ, maxX, maxY, maxZ);
        drawLine(level, minX, minY, minZ, minX, maxY, minZ);
        drawLine(level, maxX, minY, minZ, maxX, maxY, minZ);
        drawLine(level, minX, minY, maxZ, minX, maxY, maxZ);
        drawLine(level, maxX, minY, maxZ, maxX, maxY, maxZ);
    }

    private static void drawLine(ServerLevel level, double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz)));
        for (int i = 0; i <= steps; i++) {
            double progress = i / (double) steps;
            level.sendParticles(ParticleTypes.END_ROD, x1 + dx * progress, y1 + dy * progress, z1 + dz * progress, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static int setBiomeInSpaces(ServerLevel level, Set<Long> spaces, Holder<Biome> biome) {
        // Biomes are stored at quart (4x4x4) resolution. Convert only blocks that are
        // actually inside the territory so Sphere/Custom wards never spill into the
        // rectangular AABB around them.
        Set<Long> quartCells = new HashSet<>();
        for (long packed : spaces) {
            BlockPos pos = BlockPos.of(packed);
            quartCells.add(BlockPos.asLong(
                    Math.floorDiv(pos.getX(), 4),
                    Math.floorDiv(pos.getY(), 4),
                    Math.floorDiv(pos.getZ(), 4)));
        }

        int changed = 0;
        Set<ChunkAccess> touchedChunks = new HashSet<>();
        for (long packedQuart : quartCells) {
            BlockPos quart = BlockPos.of(packedQuart);
            int quartX = quart.getX();
            int quartY = quart.getY();
            int quartZ = quart.getZ();
            LevelChunk chunk = level.getChunk(QuartPos.toSection(quartX), QuartPos.toSection(quartZ));
            int sectionIndex = level.getSectionIndex(QuartPos.toBlock(quartY));
            if (sectionIndex < 0 || sectionIndex >= chunk.getSections().length) {
                continue;
            }

            LevelChunkSection section = chunk.getSection(sectionIndex);
            if (section.getBiomes() instanceof PalettedContainer<Holder<Biome>> biomes) {
                biomes.set(quartX & 3, quartY & 3, quartZ & 3, biome);
                touchedChunks.add(chunk);
                changed++;
            }
        }

        for (ChunkAccess chunk : touchedChunks) {
            chunk.setUnsaved(true);
        }
        level.getChunkSource().chunkMap.resendBiomesForChunks(List.copyOf(touchedChunks));
        return changed;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag territoryTags = new ListTag();
        for (WardTerritory territory : territories.values()) {
            CompoundTag territoryTag = new CompoundTag();
            territoryTag.putLong("Anchor", territory.anchor.asLong());
            territoryTag.putString("Shape", territory.shape.name());
            territoryTag.putInt("Radius", territory.radius);
            if (territory.owner != null) {
                territoryTag.putUUID("Owner", territory.owner);
            }
            if (territory.legacyGeometry && !territory.spaces.isEmpty()) {
                territoryTag.putLongArray("LegacySpaces", territory.spaces.stream().mapToLong(Long::longValue).toArray());
            }
            if (!territory.camouflageHiddenBlocks.isEmpty()) {
                territoryTag.putLongArray("CamouflageHiddenBlocks", territory.camouflageHiddenBlocks.stream().mapToLong(Long::longValue).toArray());
            }
            territoryTags.add(territoryTag);
        }
        tag.put("Territories", territoryTags);

        ListTag wardTags = new ListTag();
        for (ActiveWard ward : wards) {
            CompoundTag wardTag = new CompoundTag();
            wardTag.putLong("Anchor", ward.anchor.asLong());
            wardTag.putUUID("Owner", ward.owner);
            wardTag.putString("Spell", ward.spellKey);
            wardTag.putString("Name", ward.displayName);
            wardTag.putBoolean("Enabled", ward.enabled);
            wardTag.putInt("Level", ward.level);
            wardTag.putLongArray("Camouflage", ward.camouflageSpaces.stream().mapToLong(Long::longValue).toArray());
            wardTag.putBoolean("CamouflageInitialized", ward.camouflageInitialized);
            wardTags.add(wardTag);
        }
        tag.put("Wards", wardTags);

        ListTag linkTags = new ListTag();
        perimeterLinks.forEach((perimeter, anchor) -> {
            CompoundTag linkTag = new CompoundTag();
            linkTag.putLong("Perimeter", perimeter);
            linkTag.putLong("Anchor", anchor);
            linkTags.add(linkTag);
        });
        tag.put("PerimeterLinks", linkTags);
        ListTag shrineTags = new ListTag();
        villageShrines.forEach((anchor, owner) -> {
            CompoundTag shrine = new CompoundTag();
            shrine.putLong("Anchor", anchor);
            shrine.putUUID("Owner", owner);
            shrineTags.add(shrine);
        });
        tag.put("VillageShrines", shrineTags);
        return tag;
    }

    private static WorldWards load(CompoundTag tag) {
        WorldWards data = new WorldWards();

        ListTag territoryTags = tag.getList("Territories", 10);
        for (int i = 0; i < territoryTags.size(); i++) {
            CompoundTag territoryTag = territoryTags.getCompound(i);
            BlockPos anchor = BlockPos.of(territoryTag.getLong("Anchor"));
            TerritoryShape shape;
            try {
                shape = TerritoryShape.valueOf(territoryTag.getString("Shape"));
            } catch (IllegalArgumentException ignored) {
                shape = TerritoryShape.SPHERE;
            }
            UUID owner = territoryTag.hasUUID("Owner") ? territoryTag.getUUID("Owner") : null;
            WardTerritory territory = new WardTerritory(anchor, shape, Math.max(1, territoryTag.getInt("Radius")), owner);
            long[] legacySpaces = territoryTag.getLongArray("LegacySpaces");
            if (legacySpaces.length > 0) {
                territory.restoreLegacyGeometry(legacySpaces);
            }
            for (long hidden : territoryTag.getLongArray("CamouflageHiddenBlocks")) {
                territory.camouflageHiddenBlocks.add(hidden);
            }
            data.territories.put(anchor.asLong(), territory);
        }

        ListTag wardTags = tag.getList("Wards", 10);
        for (int i = 0; i < wardTags.size(); i++) {
            CompoundTag wardTag = wardTags.getCompound(i);
            BlockPos anchor = BlockPos.of(wardTag.getLong("Anchor"));
            if (!wardTag.hasUUID("Owner")) {
                continue;
            }
            UUID owner = wardTag.getUUID("Owner");
            WardTerritory territory = data.territories.get(anchor.asLong());

            // Legacy migration: older saves duplicated the full block volume inside every ward entry.
            if (territory == null) {
                territory = new WardTerritory(anchor, TerritoryShape.CUSTOM, 8, owner);
                long[] spaceArray = wardTag.contains("Spaces") ? wardTag.getLongArray("Spaces") : wardTag.getLongArray("Cells");
                if (spaceArray.length > 0) {
                    territory.restoreLegacyGeometry(spaceArray);
                }
                data.territories.put(anchor.asLong(), territory);
            } else if (territory.owner == null) {
                territory.owner = owner;
            }

            Set<Long> camouflageSpaces = new HashSet<>();
            for (long camouflage : wardTag.getLongArray("Camouflage")) {
                camouflageSpaces.add(camouflage);
            }
            boolean enabled = !wardTag.contains("Enabled") || wardTag.getBoolean("Enabled");
            int level = wardTag.contains("Level") ? Math.max(1, wardTag.getInt("Level")) : 1;
            ActiveWard loadedWard = new ActiveWard(anchor, owner, wardTag.getString("Spell"), wardTag.getString("Name"), territory, camouflageSpaces, enabled, level);
            loadedWard.camouflageInitialized = wardTag.getBoolean("CamouflageInitialized");
            data.wards.add(loadedWard);
        }

        ListTag shrineTags = tag.getList("VillageShrines", 10);
        for (int i = 0; i < shrineTags.size(); i++) {
            CompoundTag shrine = shrineTags.getCompound(i);
            if (shrine.hasUUID("Owner")) data.villageShrines.put(shrine.getLong("Anchor"), shrine.getUUID("Owner"));
        }
        ListTag linkTags = tag.getList("PerimeterLinks", 10);
        for (int i = 0; i < linkTags.size(); i++) {
            CompoundTag linkTag = linkTags.getCompound(i);
            data.perimeterLinks.put(linkTag.getLong("Perimeter"), linkTag.getLong("Anchor"));
        }
        return data;
    }

    public record ApplyResult(boolean success, String message) {
    }

    private record ComputedArea(Set<Long> spaces, AABB bounds) {
    }

    private record CamouflageCandidate(BlockState state, int score) {
    }

    private record TargetRule(TargetMode mode, String parameter) {
        private static TargetRule fromShape(String shape) {
            if (shape.startsWith("ward_player_")) {
                return new TargetRule(TargetMode.PLAYER_NAME, shape.substring("ward_player_".length()));
            }
            if (shape.startsWith("ward_mob_")) {
                return new TargetRule(TargetMode.ENTITY_TYPE, shape.substring("ward_mob_".length()));
            }
            if (shape.startsWith("ward_entity_type_")) {
                return new TargetRule(TargetMode.ENTITY_TYPE, shape.substring("ward_entity_type_".length()));
            }
            if (shape.startsWith("ward_entity_")) {
                return new TargetRule(TargetMode.ENTITY_TYPE, shape.substring("ward_entity_".length()));
            }
            TargetMode mode = switch (shape) {
                case "ward_non_allied" -> TargetMode.NON_ALLIED;
                case "ward_hostile" -> TargetMode.HOSTILE;
                case "ward_players" -> TargetMode.PLAYERS;
                case "ward_allies" -> TargetMode.ALLIES;
                case "ward_mobs" -> TargetMode.MOBS;
                case "ward_monsters" -> TargetMode.MONSTERS;
                case "ward_passive" -> TargetMode.PASSIVE;
                case "ward_animals" -> TargetMode.ANIMALS;
                case "ward_any" -> TargetMode.ANY;
                default -> TargetMode.NON_ALLIED;
            };
            return new TargetRule(mode, "");
        }

        private boolean matches(ServerLevel level, UUID ownerId, LivingEntity entity) {
            boolean owner = entity.getUUID().equals(ownerId);
            boolean ally = MagicAllies.isAlly(level, ownerId, entity);
            return switch (mode) {
                case NON_ALLIED -> !owner && !ally;
                case HOSTILE -> !owner && !ally && entity.getType().getCategory() == MobCategory.MONSTER;
                case PLAYERS -> entity instanceof ServerPlayer && !owner && !ally;
                case ALLIES -> ally;
                case MOBS -> entity instanceof Mob && !owner && !ally;
                case MONSTERS -> !owner && !ally && entity.getType().getCategory() == MobCategory.MONSTER;
                case PASSIVE -> !owner && !ally && isPassiveCategory(entity.getType().getCategory());
                case ANIMALS -> !owner && !ally && isAnimalCategory(entity.getType().getCategory());
                case PLAYER_NAME -> entity instanceof ServerPlayer player && player.getGameProfile().getName().equalsIgnoreCase(parameter);
                case ENTITY_TYPE -> entityTypeMatches(entity, parameter);
                case ANY -> !owner;
            };
        }

        private static boolean isPassiveCategory(MobCategory category) {
            return category != MobCategory.MONSTER;
        }

        private static boolean isAnimalCategory(MobCategory category) {
            return switch (category) {
                case CREATURE, WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS, AMBIENT -> true;
                default -> false;
            };
        }

        private static boolean entityTypeMatches(LivingEntity entity, String parameter) {
            ResourceLocation targetType = ResourceLocation.tryParse(parameter.contains(":") ? parameter : "minecraft:" + parameter);
            return targetType != null && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(targetType);
        }
    }

    private enum TargetMode {
        NON_ALLIED,
        HOSTILE,
        PLAYERS,
        ALLIES,
        MOBS,
        MONSTERS,
        PASSIVE,
        ANIMALS,
        PLAYER_NAME,
        ENTITY_TYPE,
        ANY
    }

    public enum TerritoryShape {
        SPHERE,
        CUBE,
        CUSTOM;

        public TerritoryShape next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private static final class WardTerritory {
        private BlockPos anchor;
        private TerritoryShape shape;
        private int radius;
        private UUID owner;
        private Set<Long> spaces = Set.of();
        private List<Long> spaceList = List.of();
        private AABB bounds;
        private boolean valid;
        private boolean needsRefresh = true;
        private boolean legacyGeometry;
        private final Set<Long> camouflageHiddenBlocks = new HashSet<>();

        private WardTerritory(BlockPos anchor, TerritoryShape shape, int radius, UUID owner) {
            this.anchor = anchor.immutable();
            this.shape = shape;
            this.radius = radius;
            this.owner = owner;
            this.bounds = new AABB(anchor);
        }

        private void update(ComputedArea area) {
            this.spaces = area.spaces();
            this.spaceList = List.copyOf(area.spaces());
            this.bounds = area.bounds();
        }

        private void clearGeometry() {
            this.spaces = Set.of();
            this.spaceList = List.of();
            this.bounds = new AABB(anchor);
            this.valid = false;
        }

        private void restoreLegacyGeometry(long[] packedSpaces) {
            Set<Long> restored = new HashSet<>();
            int minX = Integer.MAX_VALUE;
            int minY = Integer.MAX_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int maxY = Integer.MIN_VALUE;
            int maxZ = Integer.MIN_VALUE;
            for (long packed : packedSpaces) {
                BlockPos pos = BlockPos.of(packed);
                restored.add(packed);
                minX = Math.min(minX, pos.getX());
                minY = Math.min(minY, pos.getY());
                minZ = Math.min(minZ, pos.getZ());
                maxX = Math.max(maxX, pos.getX());
                maxY = Math.max(maxY, pos.getY());
                maxZ = Math.max(maxZ, pos.getZ());
            }
            if (restored.isEmpty()) {
                return;
            }
            update(new ComputedArea(Set.copyOf(restored), new AABB(minX, minY, minZ, maxX + 1.0D, maxY + 1.0D, maxZ + 1.0D)));
            this.valid = true;
            this.needsRefresh = false;
            this.legacyGeometry = true;
        }
    }

    private static final class ActiveWard {
        private final BlockPos anchor;
        private final UUID owner;
        private final String spellKey;
        private final String displayName;
        private final WardTerritory territory;
        private final Set<Long> spaces;
        private final List<Long> spaceList;
        private final AABB bounds;
        private final Set<Long> camouflageSpaces;
        private boolean enabled;
        private int level;
        private final Set<UUID> lockdownEntities = new HashSet<>();
        private final Map<UUID, Integer> cooldowns = new HashMap<>();
        private final Map<UUID, Integer> alarmCooldowns = new HashMap<>();
        private int scanCursor;
        // Runtime-only. World blocks persist naturally, so after a server restart the
        // ward performs one inexpensive integrity/carve pass and then remains stable.
        private boolean airBubbleInitialized;
        private boolean camouflageInitialized;
        // Runtime-only migration flag. Light Ward illumination is client-contained;
        // legacy generated light blocks are removed once after load/creation.
        private boolean containedLightInitialized;

        private ActiveWard(BlockPos anchor, UUID owner, String spellKey, String displayName, WardTerritory territory, Set<Long> camouflageSpaces, boolean enabled, int level) {
            this.anchor = anchor;
            this.owner = owner;
            this.spellKey = spellKey;
            this.displayName = displayName;
            this.territory = territory;
            this.spaces = territory.spaces;
            this.spaceList = territory.spaceList;
            this.bounds = territory.bounds;
            this.camouflageSpaces = new HashSet<>(camouflageSpaces);
            this.enabled = enabled;
            this.level = Math.max(1, level);
        }

        private boolean contains(BlockPos pos) {
            return spaces.contains(pos.asLong());
        }

        private int cooldown(LivingEntity entity) {
            return cooldowns.getOrDefault(entity.getUUID(), 0);
        }

        private void setCooldown(LivingEntity entity, int ticks) {
            cooldowns.put(entity.getUUID(), ticks);
        }

        private int alarmCooldown(LivingEntity entity) {
            return alarmCooldowns.getOrDefault(entity.getUUID(), 0);
        }

        private void setAlarmCooldown(LivingEntity entity, int ticks) {
            alarmCooldowns.put(entity.getUUID(), ticks);
        }

        private List<BlockPos> nextScanBatch(int limit) {
            if (spaceList.isEmpty()) {
                return List.of();
            }
            List<BlockPos> batch = new ArrayList<>(Math.min(limit, spaceList.size()));
            int count = Math.min(limit, spaceList.size());
            for (int i = 0; i < count; i++) {
                long space = spaceList.get(scanCursor);
                batch.add(BlockPos.of(space));
                scanCursor = (scanCursor + 1) % spaceList.size();
            }
            return batch;
        }

        private void tickCooldowns() {
            cooldowns.entrySet().removeIf(entry -> {
                int next = entry.getValue() - 1;
                if (next <= 0) {
                    return true;
                }
                entry.setValue(next);
                return false;
            });
            alarmCooldowns.entrySet().removeIf(entry -> {
                int next = entry.getValue() - 1;
                if (next <= 0) {
                    return true;
                }
                entry.setValue(next);
                return false;
            });
        }
    }
}
