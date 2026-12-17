package com.ourmagic.item;

import com.ourmagic.advancement.ModCriteriaTriggers;
import com.ourmagic.magic.SpellInstance;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.network.CraftSpellPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GrimoireItem extends Item {
    private static final String TAG_SPELLS = "OurMagicSpells";
    private static final String TAG_SELECTED = "OurMagicSelected";
    private static final String TAG_MAGIC_CHARGE = "OurMagicCharge";
    public static final int MAX_MAGIC_CHARGE = 1000;
    private static final int SPELLCRAFT_CHARGE_COST = 25;

    public GrimoireItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            if (!player.isShiftKeyDown()) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ourmagic.client.GrimoireScreen.open(stack, hand));
            }
            return InteractionResultHolder.success(stack);
        }

        ItemStack otherHand = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        SpellInstance paperSpell = spellPaper(otherHand);
        if (paperSpell != null) {
            if (addSpell(stack, paperSpell)) {
                if (!player.getAbilities().instabuild) {
                    otherHand.shrink(1);
                }
                if (player instanceof ServerPlayer serverPlayer) {
                    ModCriteriaTriggers.awardSpell(serverPlayer, paperSpell.key());
                }
                player.displayClientMessage(Component.literal("Added " + paperSpell.displayName() + " to grimoire").withStyle(ChatFormatting.AQUA), false);
            } else {
                player.displayClientMessage(Component.literal("That exact spell roll is already in this grimoire.").withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResultHolder.success(stack);
        }

        if (player.isShiftKeyDown()) {
            if (spellCount(stack) <= 0) {
                player.displayClientMessage(Component.literal("This grimoire has no spells.").withStyle(ChatFormatting.GRAY), false);
            } else {
                cycle(stack, 1);
                player.displayClientMessage(Component.literal("Selected " + selectedSpellDisplayName(stack)).withStyle(ChatFormatting.AQUA), true);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        var research=com.ourmagic.magic.GrimoireKnowledge.entries(stack);
        long ingredients=research.stream().filter(k->k.startsWith("spell:") && com.ourmagic.magic.GrimoireKnowledge.stage(stack,k)>=3).count();
        long talismans=com.ourmagic.magic.GrimoireKnowledge.talismans().stream().filter(k->com.ourmagic.magic.GrimoireKnowledge.stage(stack,"talisman:"+k)>=3).count();
        tooltip.add(Component.literal("Discovered spell ingredients: "+ingredients).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Talisman recipes: "+talismans+"/12").withStyle(ChatFormatting.GOLD));
        var destinations=com.ourmagic.magic.GrimoireRealms.entries(stack);
        long portals=destinations.stream().filter(com.ourmagic.magic.GrimoireRealms::isPortal).count();
        tooltip.add(Component.literal("Realm addresses: "+(destinations.size()-portals)+" | Portals: "+portals).withStyle(ChatFormatting.AQUA));
        String target=com.ourmagic.magic.GrimoireKnowledge.target(stack);
        tooltip.add(Component.literal("Active research: "+(target.isEmpty()?"None":target.replace("spell:","").replace("talisman:","").replace('_',' ').replace("@"," / "))).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Right click to browse research").withStyle(ChatFormatting.GRAY));
        if(flag.isAdvanced()){
            for(String spell:com.ourmagic.magic.GrimoireKnowledge.studiedSpells(stack).stream().limit(8).toList())
                tooltip.add(Component.literal(spell.replace('_',' ').replace("@"," / ")).withStyle(ChatFormatting.GRAY));
            for(String name:com.ourmagic.magic.GrimoireKnowledge.talismans()) if(com.ourmagic.magic.GrimoireKnowledge.stage(stack,"talisman:"+name)>=3)
                tooltip.add(Component.literal(name+" talisman").withStyle(ChatFormatting.GOLD));
        }
        int count = spellCount(stack);
        tooltip.add(Component.literal("Stored spell rolls: " + count).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Magic: " + magicCharge(stack) + "/" + MAX_MAGIC_CHARGE).withStyle(magicCharge(stack) > 0 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED));
        if (count > 0) {
            SpellInstance selected = selectedSpellInstance(stack);
            tooltip.add(Component.literal("Selected: " + selectedSpellDisplayName(stack)).withStyle(ChatFormatting.LIGHT_PURPLE));
            if (selected != null) {
                tooltip.add(Component.literal("Mana: " + selected.manaCost()).withStyle(ChatFormatting.BLUE));
                tooltip.add(Component.literal(String.format("Cooldown: %.1fs", selected.cooldownTicks() / 20.0F)).withStyle(ChatFormatting.GOLD));
            }
            tooltip.add(Component.literal("Right click opens spell index and selector").withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.literal("Sneak + right click cycles selected spell").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static boolean addSpell(ItemStack stack, String spellKey) {
        return addSpell(stack, SpellInstance.fixed(spellKey));
    }

    /**
     * Stores an exact spell roll. Multiple instances of the same recipe key are allowed when their
     * rolled/customized stats differ (mana, cooldown, upgrades, name, level, etc.).
     */
    public static boolean addSpell(ItemStack stack, SpellInstance spell) {
        if (SpellRegistry.get(spell.key()) == null || containsExactSpell(stack, spell)) {
            return false;
        }

        ListTag current = spells(stack);
        int previousCount = current.size();
        int previousSelected = selectedIndex(stack);
        current.add(spell.write());
        stack.getOrCreateTag().put(TAG_SPELLS, current);
        stack.setHoverName(Component.literal("Grimoire").withStyle(ChatFormatting.LIGHT_PURPLE));

        // First spell becomes active. Otherwise preserve the user's active roll and keep the root
        // compatibility tags synchronized with that selected instance.
        setSelectedIndex(stack, previousCount == 0 ? 0 : previousSelected);
        return true;
    }

    public static String selectedSpell(ItemStack stack) {
        SpellInstance spell = selectedSpellInstance(stack);
        return spell == null ? "" : spell.key();
    }

    public static int selectedIndex(ItemStack stack) {
        int count = spellCount(stack);
        if (count <= 0) {
            return -1;
        }
        int stored = stack.getOrCreateTag().getInt(TAG_SELECTED);
        return Math.max(0, Math.min(stored, count - 1));
    }

    public static boolean setSelectedIndex(ItemStack stack, int index) {
        ListTag current = spells(stack);
        if (current.isEmpty() || index < 0 || index >= current.size()) {
            return false;
        }
        stack.getOrCreateTag().putInt(TAG_SELECTED, index);
        SpellInstance selected = spellAt(current, index);
        selected.writeTo(stack.getOrCreateTag());
        return true;
    }

    public static SpellInstance selectedSpellInstance(ItemStack stack) {
        int selected = selectedIndex(stack);
        return selected < 0 ? null : spellInstanceAt(stack, selected);
    }

    public static SpellInstance spellInstanceAt(ItemStack stack, int index) {
        ListTag current = spells(stack);
        if (index < 0 || index >= current.size()) {
            return null;
        }
        return spellAt(current, index);
    }

    public static String selectedSpellDisplayName(ItemStack stack) {
        SpellInstance spell = selectedSpellInstance(stack);
        return spell == null ? "" : spell.displayName();
    }

    public static boolean hasSelectedSpell(ItemStack stack) {
        return selectedSpellInstance(stack) != null;
    }

    public static List<String> spellKeys(ItemStack stack) {
        ListTag current = spells(stack);
        java.util.ArrayList<String> keys = new java.util.ArrayList<>();
        for (int i = 0; i < current.size(); i++) {
            keys.add(spellAt(current, i).key());
        }
        return List.copyOf(keys);
    }

    public static List<SpellInstance> spellInstances(ItemStack stack) {
        ListTag current = spells(stack);
        java.util.ArrayList<SpellInstance> instances = new java.util.ArrayList<>();
        for (int i = 0; i < current.size(); i++) {
            instances.add(spellAt(current, i));
        }
        return List.copyOf(instances);
    }

    /** Recipe-key lookup used by Spellcraft knowledge checks. */
    public static boolean containsSpell(ItemStack stack, String spellKey) {
        ListTag current = spells(stack);
        for (int i = 0; i < current.size(); i++) {
            if (spellAt(current, i).key().equals(spellKey)) {
                return true;
            }
        }
        return false;
    }

    /** Exact-instance lookup used when adding rolls to the book. */
    public static boolean containsExactSpell(ItemStack stack, SpellInstance candidate) {
        ListTag current = spells(stack);
        for (int i = 0; i < current.size(); i++) {
            if (spellAt(current, i).equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    public static int spellCount(ItemStack stack) {
        return spells(stack).size();
    }

    public static int magicCharge(ItemStack stack) {
        if (!stack.hasTag() || !stack.getOrCreateTag().contains(TAG_MAGIC_CHARGE)) {
            return MAX_MAGIC_CHARGE;
        }
        return Math.max(0, Math.min(MAX_MAGIC_CHARGE, stack.getOrCreateTag().getInt(TAG_MAGIC_CHARGE)));
    }

    public static boolean hasMagicCharge(ItemStack stack) {
        return magicCharge(stack) > 0;
    }

    public static boolean consumeMagicCharge(ItemStack stack) {
        int charge = magicCharge(stack);
        if (charge <= 0) {
            return false;
        }
        stack.getOrCreateTag().putInt(TAG_MAGIC_CHARGE, Math.max(0, charge - SPELLCRAFT_CHARGE_COST));
        return true;
    }

    public static boolean addMagicCharge(ItemStack stack, int amount) {
        int charge = magicCharge(stack);
        if (charge >= MAX_MAGIC_CHARGE || amount <= 0) {
            return false;
        }
        stack.getOrCreateTag().putInt(TAG_MAGIC_CHARGE, Math.min(MAX_MAGIC_CHARGE, charge + amount));
        return true;
    }

    private static SpellInstance spellPaper(ItemStack stack) {
        if (!stack.is(Items.PAPER) || !stack.hasTag()) {
            return null;
        }

        String key = stack.getOrCreateTag().getString(CraftSpellPacket.TAG_SPELL_KEY);
        return SpellRegistry.get(key) == null ? null : SpellInstance.fromItem(stack);
    }

    private static void cycle(ItemStack stack, int offset) {
        int count = spellCount(stack);
        if (count <= 0) {
            return;
        }
        int current = Math.max(0, selectedIndex(stack));
        int selected = Math.floorMod(current + offset, count);
        setSelectedIndex(stack, selected);
    }

    private static ListTag spells(ItemStack stack) {
        ListTag compound = stack.getOrCreateTag().getList(TAG_SPELLS, 10);
        if (!compound.isEmpty()) {
            return compound;
        }

        // Migrate legacy string-only grimoires to exact SpellInstance compounds.
        ListTag legacy = stack.getOrCreateTag().getList(TAG_SPELLS, 8);
        if (legacy.isEmpty()) {
            return compound;
        }

        ListTag migrated = new ListTag();
        for (int i = 0; i < legacy.size(); i++) {
            migrated.add(SpellInstance.fixed(legacy.getString(i)).write());
        }
        stack.getOrCreateTag().put(TAG_SPELLS, migrated);
        return migrated;
    }

    private static SpellInstance spellAt(ListTag current, int index) {
        if (current.get(index) instanceof CompoundTag tag) {
            return SpellInstance.fromTag(tag);
        }
        return SpellInstance.fixed(current.getString(index));
    }
}
