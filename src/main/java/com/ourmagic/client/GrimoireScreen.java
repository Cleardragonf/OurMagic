package com.ourmagic.client;

import com.ourmagic.item.GrimoireItem;
import com.ourmagic.magic.SpellIngredients;
import com.ourmagic.magic.SpellInstance;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.network.GrimoireSelectSpellPacket;
import com.ourmagic.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Responsive Grimoire browser/selector. Stored spell rolls remain distinct, but can be browsed by
 * payload, shape, or exact recipe so large Grimoires remain manageable at every Minecraft GUI scale.
 */
public class GrimoireScreen extends Screen {
    private static final int MAX_PANEL_W = 720;
    private static final int MAX_PANEL_H = 360;
    private static final int SCREEN_MARGIN = 8;
    private static final int INNER_MARGIN = 14;
    private static final int COLUMN_GAP = 10;
    private static final int ROW_H = 18;
    private static final int MIN_VISIBLE_ROWS = 4;
    private static final int MAX_VISIBLE_ROWS = 12;

    private final ItemStack grimoire;
    private final InteractionHand hand;
    private final List<SpellInstance> spells;

    private EditBox searchBox;
    private Button selectButton;
    private final List<Button> modeButtons = new ArrayList<>();

    private GroupMode groupMode = GroupMode.PAYLOAD;
    private String selectedGroupKey = "";
    private int groupScrollOffset;
    private int spellScrollOffset;
    private int previewSourceIndex;
    private int activeSourceIndex;

    // Calculated from Screen.width/height. Those values are already Minecraft GUI-scaled coordinates.
    private int panelW;
    private int panelH;
    private int left;
    private int top;
    private int groupW;
    private int listW;
    private int detailW;
    private int groupX;
    private int spellX;
    private int detailX;
    private int listY;
    private int footerY;
    private int visibleRows;

    public GrimoireScreen(ItemStack grimoire, InteractionHand hand) {
        super(Component.literal("Grimoire"));
        this.grimoire = grimoire.copy();
        this.hand = hand;
        this.spells = GrimoireItem.spellInstances(this.grimoire);
        this.activeSourceIndex = Math.max(0, GrimoireItem.selectedIndex(this.grimoire));
        this.previewSourceIndex = this.activeSourceIndex;
    }

    public static void open(ItemStack grimoire, InteractionHand hand) {
        Minecraft.getInstance().setScreen(new GrimoireScreen(grimoire, hand));
    }

    @Override
    protected void init() {
        calculateLayout();
        modeButtons.clear();

        int tabAvailable = Math.max(180, panelW - INNER_MARGIN * 2);
        int tabGap = 4;
        int tabW = Math.max(42, Math.min(82, (tabAvailable - tabGap * (GroupMode.values().length - 1)) / GroupMode.values().length));
        int tabX = left + INNER_MARGIN;
        for (GroupMode mode : GroupMode.values()) {
            Button button = ArcaneButton.arcane(Component.literal(mode.label), ignored -> setGroupMode(mode))
                    .bounds(tabX, top + 30, tabW, 18)
                    .build();
            modeButtons.add(addRenderableWidget(button));
            tabX += tabW + tabGap;
        }

        int searchW = Math.max(120, groupW + COLUMN_GAP + listW);
        searchBox = new EditBox(font, groupX, top + 54, searchW, 18, Component.literal("Search"));
        searchBox.setHint(Component.literal("Search name, payload, shape, mana..."));
        searchBox.setResponder(value -> {
            spellScrollOffset = 0;
            ensurePreviewVisible();
            clampScrollOffsets();
            updateSelectButton();
        });
        addRenderableWidget(searchBox);

        int buttonW = Math.max(90, Math.min(190, detailW));
        selectButton = addRenderableWidget(ArcaneButton.arcane(Component.literal("Use Selected Spell"), button -> selectPreview())
                .bounds(detailX + Math.max(0, detailW - buttonW), footerY, buttonW, 20).build());

        ensureSelectedGroup();
        ensurePreviewVisible();
        clampScrollOffsets();
        updateModeButtons();
        updateSelectButton();
        setInitialFocus(searchBox);
    }

    private void calculateLayout() {
        int availableW = Math.max(1, width - SCREEN_MARGIN * 2);
        int availableH = Math.max(1, height - SCREEN_MARGIN * 2);
        panelW = Math.min(MAX_PANEL_W, availableW);
        panelH = Math.min(MAX_PANEL_H, availableH);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;

        int innerW = Math.max(1, panelW - INNER_MARGIN * 2);
        int usableColumnsW = Math.max(1, innerW - COLUMN_GAP * 2);

        // Keep a readable detail pane while smoothly shrinking the two browser columns.
        groupW = clamp((int) Math.round(usableColumnsW * 0.22D), 82, 150);
        listW = clamp((int) Math.round(usableColumnsW * 0.34D), 118, 230);
        detailW = usableColumnsW - groupW - listW;

        // Very small Auto-GUI logical widths need the left columns to surrender space first.
        if (detailW < 138) {
            int needed = 138 - detailW;
            int takeList = Math.min(needed, Math.max(0, listW - 100));
            listW -= takeList;
            needed -= takeList;
            int takeGroup = Math.min(needed, Math.max(0, groupW - 72));
            groupW -= takeGroup;
            detailW = usableColumnsW - groupW - listW;
        }

        groupX = left + INNER_MARGIN;
        spellX = groupX + groupW + COLUMN_GAP;
        detailX = spellX + listW + COLUMN_GAP;

        // Search ends at top+72. Headings are at listY-13, leaving a real gap instead of overlap.
        listY = top + 92;
        footerY = top + panelH - 30;
        int listBottom = footerY - 8;
        visibleRows = clamp((listBottom - listY) / ROW_H, MIN_VISIBLE_ROWS, MAX_VISIBLE_ROWS);
        if (listY + visibleRows * ROW_H > listBottom) {
            visibleRows = Math.max(1, (listBottom - listY) / ROW_H);
        }
    }

    private void setGroupMode(GroupMode mode) {
        if (groupMode == mode) {
            return;
        }
        groupMode = mode;
        selectedGroupKey = "";
        groupScrollOffset = 0;
        spellScrollOffset = 0;
        ensureSelectedGroup();
        ensurePreviewVisible();
        clampScrollOffsets();
        updateModeButtons();
        updateSelectButton();
    }

    private void updateModeButtons() {
        for (int i = 0; i < modeButtons.size() && i < GroupMode.values().length; i++) {
            GroupMode mode = GroupMode.values()[i];
            Button button = modeButtons.get(i);
            button.active = mode != groupMode;
            button.setMessage(Component.literal(mode == groupMode ? "[" + mode.label + "]" : mode.label));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);

        ArcaneUi.frame(graphics, left, top, panelW, panelH, 0xFFB77BFF);

        graphics.hLine(left + 10, left + panelW - 10, top + 25, 0xFF8E62C8);

        graphics.drawString(font, fitToWidth("Grimoire Spell Library", Math.max(80, panelW / 2)), left + INNER_MARGIN, top + 10, 0xFFEBD6FF, false);
        String magic = "Magic " + GrimoireItem.magicCharge(grimoire) + "/" + GrimoireItem.MAX_MAGIC_CHARGE;
        graphics.drawString(font, magic, left + panelW - INNER_MARGIN - font.width(magic), top + 10, 0xFFC66CFF, false);

        super.render(graphics, mouseX, mouseY, partialTick);
        renderGroupList(graphics, mouseX, mouseY);
        renderSpellList(graphics, mouseX, mouseY);
        renderSpellDetails(graphics);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, groupX, listY, groupW, visibleRows * ROW_H)) {
            List<GroupEntry> groups = groups();
            int row = ((int) mouseY - listY) / ROW_H;
            int index = groupScrollOffset + row;
            if (index >= 0 && index < groups.size()) {
                selectedGroupKey = groups.get(index).key();
                spellScrollOffset = 0;
                ensurePreviewVisible();
                clampScrollOffsets();
                updateSelectButton();
                return true;
            }
        }

        if (inside(mouseX, mouseY, spellX, listY, listW, visibleRows * ROW_H)) {
            List<IndexedSpell> filtered = filteredSpells();
            int row = ((int) mouseY - listY) / ROW_H;
            int index = spellScrollOffset + row;
            if (index >= 0 && index < filtered.size()) {
                previewSourceIndex = filtered.get(index).sourceIndex();
                updateSelectButton();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int amount = (int) Math.signum(delta);
        if (inside(mouseX, mouseY, groupX, listY, groupW, visibleRows * ROW_H)) {
            int max = Math.max(0, groups().size() - visibleRows);
            groupScrollOffset = clamp(groupScrollOffset - amount, 0, max);
            return true;
        }
        if (inside(mouseX, mouseY, spellX, listY, listW, visibleRows * ROW_H)) {
            int max = Math.max(0, filteredSpells().size() - visibleRows);
            spellScrollOffset = clamp(spellScrollOffset - amount, 0, max);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void selectPreview() {
        if (previewSourceIndex < 0 || previewSourceIndex >= spells.size()) {
            return;
        }
        activeSourceIndex = previewSourceIndex;
        GrimoireItem.setSelectedIndex(grimoire, activeSourceIndex);
        ModNetwork.CHANNEL.sendToServer(new GrimoireSelectSpellPacket(hand, activeSourceIndex));
        updateSelectButton();
    }

    private void updateSelectButton() {
        if (selectButton == null) {
            return;
        }
        boolean valid = previewSourceIndex >= 0 && previewSourceIndex < spells.size();
        selectButton.active = valid && previewSourceIndex != activeSourceIndex;
        String label = previewSourceIndex == activeSourceIndex ? "ACTIVE SPELL" : "Use Selected Spell";
        selectButton.setMessage(Component.literal(fitToWidth(label, Math.max(20, selectButton.getWidth() - 12))));
    }

    private void renderGroupList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<GroupEntry> groups = groups();
        int headingY = listY - 14;
        graphics.drawString(font, fitToWidth(groupMode.heading, groupW - 4), groupX + 2, headingY, 0xFFBFA7D8, false);
        graphics.fill(groupX - 2, listY - 2, groupX + groupW, listY + visibleRows * ROW_H + 2, 0xAA08040D);
        ArcaneUi.border(graphics, groupX - 2, listY - 2, groupW + 2, visibleRows * ROW_H + 4, 0xFF594175);

        for (int row = 0; row < visibleRows; row++) {
            int index = groupScrollOffset + row;
            if (index >= groups.size()) {
                break;
            }
            GroupEntry group = groups.get(index);
            int y = listY + row * ROW_H;
            boolean selected = group.key().equals(selectedGroupKey);
            boolean hovered = inside(mouseX, mouseY, groupX, y, groupW, ROW_H);
            if (selected || hovered) {
                graphics.fill(groupX, y, groupX + groupW - 4, y + ROW_H - 1, selected ? 0x884F2B78 : 0x553A2358);
            }
            int color = selected ? 0xFFFFD84A : 0xFFD7C3E8;
            String count = Integer.toString(group.count());
            int countX = groupX + groupW - 8 - font.width(count);
            int labelW = Math.max(12, countX - (groupX + 3) - 5);
            graphics.drawString(font, fitToWidth(group.label(), labelW), groupX + 3, y + 5, color, false);
            graphics.drawString(font, count, countX, y + 5, 0xFF9B85AD, false);
        }
    }

    private void renderSpellList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<IndexedSpell> filtered = filteredSpells();
        int headingY = listY - 14;
        graphics.drawString(font, fitToWidth(selectedGroupLabel(), listW - 4), spellX + 2, headingY, 0xFFBFA7D8, false);
        graphics.fill(spellX - 2, listY - 2, spellX + listW, listY + visibleRows * ROW_H + 2, 0xAA08040D);

        for (int row = 0; row < visibleRows; row++) {
            int index = spellScrollOffset + row;
            if (index >= filtered.size()) {
                break;
            }
            IndexedSpell entry = filtered.get(index);
            SpellInstance spell = entry.spell();
            int y = listY + row * ROW_H;
            boolean preview = entry.sourceIndex() == previewSourceIndex;
            boolean active = entry.sourceIndex() == activeSourceIndex;
            boolean hovered = inside(mouseX, mouseY, spellX, y, listW, ROW_H);
            if (preview || hovered) {
                graphics.fill(spellX, y, spellX + listW - 4, y + ROW_H - 1, preview ? 0x884F2B78 : 0x553A2358);
            }
            String marker = active ? "> " : "  ";
            int color = active ? 0xFF55E8FF : preview ? 0xFFFFD84A : 0xFFD7C3E8;
            String stats = "M" + spell.manaCost() + " C" + String.format(Locale.ROOT, "%.1f", spell.cooldownTicks() / 20.0F);
            int statsX = spellX + listW - 8 - font.width(stats);
            int nameW = Math.max(16, statsX - (spellX + 3) - 5);
            graphics.drawString(font, marker + fitToWidth(spell.displayName(), Math.max(8, nameW - font.width(marker))), spellX + 3, y + 5, color, false);
            graphics.drawString(font, stats, statsX, y + 5, active ? 0xFF55E8FF : 0xFF9B85AD, false);
        }

        if (filtered.isEmpty()) {
            graphics.drawString(font, fitToWidth("No matching spell rolls", listW - 8), spellX + 4, listY + 6, 0xFFFF7777, false);
        }
    }

    private void renderSpellDetails(GuiGraphics graphics) {
        int boxTop = listY - 10;
        int boxBottom = footerY - 6;
        graphics.fill(detailX - 4, boxTop, detailX + detailW, boxBottom, 0x9908040D);
        ArcaneUi.border(graphics, detailX - 4, boxTop, detailW + 4, boxBottom - boxTop, 0xFF594175);

        SpellInstance spell = spellAtSourceIndex(previewSourceIndex);
        int x = detailX + 4;
        int contentW = Math.max(20, detailW - 12);
        int y = boxTop + 7;
        if (spell == null) {
            graphics.drawString(font, fitToWidth("No spell selected", contentW), x, y, 0xFFFF7777, false);
            return;
        }

        boolean active = previewSourceIndex == activeSourceIndex;
        int boxH = boxBottom - boxTop;
        int requirements = SpellIngredients.requirementsFor(spell.key()).size();

        // Auto GUI Scale can produce a short logical viewport. In that case use a condensed detail
        // card rather than drawing the full desktop card off the bottom of the panel.
        if (boxH < 80) {
            graphics.drawString(font, fitToWidth(spell.displayName(), contentW), x, y,
                    active ? 0xFF55E8FF : 0xFFFFD84A, false);
            y += 13;
            graphics.drawString(font, fitToWidth((SpellRegistry.payloadParts(spell.key()).contains("world_effect") ? com.ourmagic.magic.spell.runtime.WeatherRecipe.name(SpellRegistry.payloadParts(spell.key())) : SpellRegistry.payloadKey(spell.key())) + " / "
                    + titleCase(SpellRegistry.shapeKey(spell.key())), contentW), x, y, 0xFF55E8FF, false);
            y += 13;
            graphics.drawString(font, fitToWidth("M" + spell.manaCost() + "  •  "
                    + String.format(Locale.ROOT, "CD %.2fs", spell.cooldownTicks() / 20.0F), contentW), x, y,
                    0xFF80A8FF, false);
            y += 13;
            graphics.drawString(font, fitToWidth("Lv." + Math.max(1, spell.level()) + "  •  "
                    + requirements + " parts", contentW), x, y, 0xFFC66CFF, false);
            return;
        }

        if (boxH < 145) {
            graphics.drawString(font, fitToWidth(spell.displayName(), contentW), x, y,
                    active ? 0xFF55E8FF : 0xFFFFD84A, false);
            y += 13;
            graphics.drawString(font, fitToWidth(active ? "ACTIVE GRIMOIRE SPELL" : "Previewing stored roll", contentW), x, y,
                    active ? 0xFF55E8FF : 0xFF9B85AD, false);
            y += 14;
            graphics.drawString(font, fitToWidth((SpellRegistry.payloadParts(spell.key()).contains("world_effect") ? com.ourmagic.magic.spell.runtime.WeatherRecipe.name(SpellRegistry.payloadParts(spell.key())) : SpellRegistry.payloadKey(spell.key())) + " / "
                    + titleCase(SpellRegistry.shapeKey(spell.key())), contentW), x, y, 0xFF55E8FF, false);
            y += 14;
            graphics.drawString(font, fitToWidth("Mana " + spell.manaCost() + "  •  "
                    + String.format(Locale.ROOT, "CD %.2fs", spell.cooldownTicks() / 20.0F), contentW), x, y,
                    0xFF80A8FF, false);
            y += 14;
            graphics.drawString(font, fitToWidth("Lv." + Math.max(1, spell.level()) + "  •  "
                    + requirements + " recipe parts", contentW), x, y, 0xFFC66CFF, false);
            return;
        }

        graphics.drawString(font, fitToWidth(spell.displayName(), contentW), x, y, active ? 0xFF55E8FF : 0xFFFFD84A, false);
        y += 13;
        graphics.drawString(font, fitToWidth(active ? "ACTIVE GRIMOIRE SPELL" : "Previewing stored roll", contentW), x, y,
                active ? 0xFF55E8FF : 0xFF9B85AD, false);
        y += 15;

        graphics.drawString(font, fitToWidth(spell.key(), contentW), x, y, 0xFFBFA7D8, false);
        y += 15;
        graphics.drawString(font, fitToWidth(SpellRegistry.payloadParts(spell.key()).contains("world_effect") ? "World Effect: " + com.ourmagic.magic.spell.runtime.WeatherRecipe.name(SpellRegistry.payloadParts(spell.key())) : "Payload: " + SpellRegistry.payloadKey(spell.key()), contentW), x, y, 0xFF55E8FF, false);
        y += 13;
        graphics.drawString(font, fitToWidth("Shape: " + titleCase(SpellRegistry.shapeKey(spell.key())), contentW), x, y, 0xFF67FF61, false);
        y += 17;

        graphics.drawString(font, fitToWidth("Mana: " + spell.manaCost(), contentW), x, y, 0xFF80A8FF, false);
        y += 13;
        graphics.drawString(font, fitToWidth(String.format(Locale.ROOT, "Cooldown: %.2fs", spell.cooldownTicks() / 20.0F), contentW), x, y, 0xFFFFD84A, false);
        y += 13;
        graphics.drawString(font, fitToWidth("Level: " + Math.max(1, spell.level()) + "  •  Recipe parts: " + requirements, contentW), x, y, 0xFFC66CFF, false);
        y += 17;

        // Upgrades consume only the vertical room that actually exists at the current GUI scale.
        int remaining = boxBottom - y - 4;
        if (remaining >= 20) {
            graphics.drawString(font, "Stored upgrades", x, y, 0xFFEBD6FF, false);
            y += 13;
            List<String> upgrades = upgradeSummary(spell);
            if (upgrades.isEmpty()) {
                if (y + 9 <= boxBottom - 3) {
                    graphics.drawString(font, "None", x, y, 0xFF9B85AD, false);
                }
            } else {
                int maxLines = Math.max(0, (boxBottom - y - 3) / 12);
                int count = Math.min(maxLines, upgrades.size());
                for (int i = 0; i < count; i++) {
                    graphics.drawString(font, fitToWidth(upgrades.get(i), contentW), x, y + i * 12, 0xFFD7C3E8, false);
                }
                if (count < upgrades.size() && maxLines > 0) {
                    int moreY = y + (maxLines - 1) * 12;
                    graphics.drawString(font, "+" + (upgrades.size() - count + 1) + " more", x, moreY, 0xFF9B85AD, false);
                }
            }
        }
    }

    private SpellInstance spellAtSourceIndex(int sourceIndex) {
        return sourceIndex < 0 || sourceIndex >= spells.size() ? null : spells.get(sourceIndex);
    }

    private void ensureSelectedGroup() {
        List<GroupEntry> available = groups();
        if (available.isEmpty()) {
            selectedGroupKey = "";
            return;
        }
        if (selectedGroupKey.isEmpty() || available.stream().noneMatch(group -> group.key().equals(selectedGroupKey))) {
            String activeGroup = groupKeyForSpell(spellAtSourceIndex(activeSourceIndex), groupMode);
            selectedGroupKey = available.stream().anyMatch(group -> group.key().equals(activeGroup))
                    ? activeGroup
                    : available.get(0).key();
        }
    }

    private void ensurePreviewVisible() {
        ensureSelectedGroup();
        List<IndexedSpell> visible = filteredSpells();
        if (visible.isEmpty()) {
            previewSourceIndex = -1;
            return;
        }
        if (visible.stream().noneMatch(entry -> entry.sourceIndex() == previewSourceIndex)) {
            previewSourceIndex = visible.get(0).sourceIndex();
        }
    }

    private void clampScrollOffsets() {
        groupScrollOffset = clamp(groupScrollOffset, 0, Math.max(0, groups().size() - visibleRows));
        spellScrollOffset = clamp(spellScrollOffset, 0, Math.max(0, filteredSpells().size() - visibleRows));
    }

    private List<GroupEntry> groups() {
        if (groupMode == GroupMode.ALL) {
            return List.of(new GroupEntry("*", "All Spells", spells.size()));
        }

        Map<String, Set<Integer>> memberships = new LinkedHashMap<>();
        for (int i = 0; i < spells.size(); i++) {
            SpellInstance spell = spells.get(i);
            for (String key : groupKeysForSpell(spell, groupMode)) {
                memberships.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(i);
            }
        }

        return memberships.entrySet().stream()
                .map(entry -> new GroupEntry(entry.getKey(), groupLabel(entry.getKey(), groupMode), entry.getValue().size()))
                .sorted(Comparator.comparing(GroupEntry::label, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private List<IndexedSpell> filteredSpells() {
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<IndexedSpell> filtered = new ArrayList<>();
        for (int i = 0; i < spells.size(); i++) {
            SpellInstance spell = spells.get(i);
            if (!belongsToSelectedGroup(spell)) {
                continue;
            }
            if (query.isEmpty()
                    || spell.displayName().toLowerCase(Locale.ROOT).contains(query)
                    || spell.key().toLowerCase(Locale.ROOT).contains(query)
                    || SpellRegistry.payloadKey(spell.key()).toLowerCase(Locale.ROOT).contains(query)
                    || SpellRegistry.shapeKey(spell.key()).toLowerCase(Locale.ROOT).contains(query)
                    || Integer.toString(spell.manaCost()).contains(query)
                    || String.format(Locale.ROOT, "%.2f", spell.cooldownTicks() / 20.0F).contains(query)) {
                filtered.add(new IndexedSpell(i, spell));
            }
        }
        return filtered;
    }

    private boolean belongsToSelectedGroup(SpellInstance spell) {
        if (groupMode == GroupMode.ALL) {
            return true;
        }
        return groupKeysForSpell(spell, groupMode).contains(selectedGroupKey);
    }

    private String selectedGroupLabel() {
        return groups().stream()
                .filter(group -> group.key().equals(selectedGroupKey))
                .findFirst()
                .map(group -> group.label() + " Rolls")
                .orElse("Spell Rolls");
    }

    private static List<String> groupKeysForSpell(SpellInstance spell, GroupMode mode) {
        if (spell == null) {
            return List.of();
        }
        return switch (mode) {
            case ALL -> List.of("*");
            case PAYLOAD -> SpellRegistry.payloadParts(spell.key()).stream().distinct().toList();
            case SHAPE -> List.of(SpellRegistry.shapeKey(spell.key()));
            case RECIPE -> List.of(spell.key());
        };
    }

    private static String groupKeyForSpell(SpellInstance spell, GroupMode mode) {
        List<String> keys = groupKeysForSpell(spell, mode);
        return keys.isEmpty() ? "" : keys.get(0);
    }

    private static String groupLabel(String key, GroupMode mode) {
        return switch (mode) {
            case ALL -> "All Spells";
            case PAYLOAD -> titleCase(key);
            case SHAPE -> titleCase(key);
            case RECIPE -> titleCase(SpellRegistry.payloadKey(key)) + " / " + titleCase(SpellRegistry.shapeKey(key));
        };
    }

    private static List<String> upgradeSummary(SpellInstance spell) {
        List<String> lines = new ArrayList<>();
        add(lines, "Damage", spell.damage());
        add(lines, "Healing", spell.healing());
        add(lines, "Range", spell.range());
        add(lines, "Radius", spell.radius());
        add(lines, "Duration", spell.duration());
        add(lines, "Chaining", spell.chaining());
        add(lines, "Multistrike", spell.multistrike());
        add(lines, "Summon Attack", spell.summonAttack());
        return lines;
    }

    private static void add(List<String> lines, String name, int value) {
        if (value > 0) {
            lines.add(name + " +" + value);
        }
    }

    private String fitToWidth(String value, int maxPixels) {
        if (value == null || maxPixels <= 0) {
            return "";
        }
        if (font.width(value) <= maxPixels) {
            return value;
        }
        String ellipsis = "...";
        int textWidth = Math.max(0, maxPixels - font.width(ellipsis));
        return font.plainSubstrByWidth(value, textWidth) + ellipsis;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String titleCase(String value) {
        if (value == null || value.isBlank()) {
            return "Unknown";
        }
        StringBuilder builder = new StringBuilder();
        for (String part : value.replace('@', ' ').replace('+', ' ').replace('_', ' ').split("\\s+")) {
            if (part.isBlank()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }
        return builder.toString();
    }

    private enum GroupMode {
        ALL("All", "Library"),
        PAYLOAD("Payloads", "Payload Groups"),
        SHAPE("Shapes", "Shape Groups"),
        RECIPE("Recipes", "Recipe Groups");

        private final String label;
        private final String heading;

        GroupMode(String label, String heading) {
            this.label = label;
            this.heading = heading;
        }
    }

    private record GroupEntry(String key, String label, int count) {
    }

    private record IndexedSpell(int sourceIndex, SpellInstance spell) {
    }
}
