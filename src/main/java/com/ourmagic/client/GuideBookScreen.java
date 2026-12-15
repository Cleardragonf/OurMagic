package com.ourmagic.client;

import com.ourmagic.client.GuideBookContent.Chapter;
import com.ourmagic.client.GuideBookContent.Page;
import com.ourmagic.client.GuideBookContent.Visual;
import com.ourmagic.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class GuideBookScreen extends ResponsiveScreen {
    private static final int WIDTH = 580;
    private static final int HEIGHT = 320;
    private static final int RESPONSIVE_WIDTH = WIDTH + 64;
    private static final int BOOK_PAD_X = 32;
    private static final int PAGE_W = 258;
    private static final int PAGE_H = 292;
    private static final int LEFT_PAGE_X = 18;
    private static final int RIGHT_PAGE_X = 304;
    private static final int PAGE_Y = 14;
    private static final int CONTENT_Y = 23;
    private static final int INK = 0xFF180D1B;
    private static final int MUTED_INK = 0xFF4A3652;
    private static final int GOLD = 0xFF6F430E;
    private static final int PURPLE = 0xFF5B147F;
    private static final int HEADER_BG = 0x22FFFFFF;
    private static final List<Chapter> CHAPTERS = GuideBookContent.CHAPTERS;
    private static final int TEXT_TOP = 46;
    private static final int TEXT_AREA_H = PAGE_H - 48 - TEXT_TOP;
    private static final int TEXT_X = 24;
    private static final int TEXT_W = 212;
    private static final int LINE_H = 10;
    private static final int GAP_H = 5;
    private static final int CHAPTER_ROW_H = 26;

    private int chapter;
    private int page;
    private int chapterScroll;
    private List<Component> hoveredTooltip = List.of();
    private List<List<Sheet>> sheets = List.of();

    private GuideBookScreen() {
        super(Component.literal("OurMagic Guide"), RESPONSIVE_WIDTH, HEIGHT);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideBookScreen());
    }

    @Override
    protected void init() {
        super.init();
        buildSheets();
        rebuildButtons();
    }

    private void rebuildButtons() {
        clearWidgets();
        clampPage();
        ensureChapterVisible();
        int left = bookLeft();
        int top = layoutTop();
        int count = Math.max(1, CHAPTERS.size());
        int spacing = Math.min(32, (HEIGHT - 28) / count);
        int tabHeight = Math.min(20, spacing - 1);
        for (int i = 0; i < CHAPTERS.size(); i++) {
            int index = i;
            BookmarkButton tab = new BookmarkButton(left - 28, top + 14 + i * spacing, tabHeight, index, b -> {
                chapter = index;
                page = 0;
                rebuildButtons();
            });
            tab.setTooltip(Tooltip.create(Component.literal(CHAPTERS.get(index).title())));
            addRenderableWidget(tab);
        }

        addRenderableWidget(new PageArrowButton(left + 44, top + HEIGHT - 25, false, b -> {
            previousPage();
            rebuildButtons();
        }));
        addRenderableWidget(new PageArrowButton(left + WIDTH - 66, top + HEIGHT - 25, true, b -> {
            nextPage();
            rebuildButtons();
        }));
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Close"), b -> onClose())
                .bounds(left + WIDTH / 2 - 32, top + HEIGHT - 27, 64, 20)
                .build());
    }

    private void clampPage() {
        if (sheets.isEmpty()) {
            return;
        }
        chapter = Math.max(0, Math.min(chapter, sheets.size() - 1));
        page = Math.max(0, Math.min(page, sheets.get(chapter).size() - 1));
    }

    private void ensureChapterVisible() {
        int visible = visibleChapterRows();
        if (chapter < chapterScroll) {
            chapterScroll = chapter;
        } else if (chapter >= chapterScroll + visible) {
            chapterScroll = chapter - visible + 1;
        }
        clampChapterScroll();
    }

    /**
     * Wraps every guide page to the real font width and splits long topics across several book pages,
     * so no text is ever cut off at the bottom of a page.
     */
    private void buildSheets() {
        List<List<Sheet>> all = new ArrayList<>();
        for (Chapter c : CHAPTERS) {
            List<Sheet> list = new ArrayList<>();
            for (Page p : c.pages()) {
                List<Row> rows = layoutRows(p);
                int firstCap = TEXT_AREA_H - visualHeight(p.visual());
                List<List<Row>> parts = new ArrayList<>();
                List<Row> current = new ArrayList<>();
                int used = 0;
                int cap = firstCap;
                for (Row row : rows) {
                    if (row.text() == null) {
                        if (!current.isEmpty() && used + row.height() <= cap) {
                            current.add(row);
                            used += row.height();
                        }
                        continue;
                    }
                    int needed = row.heading() ? row.height() * 2 : row.height();
                    if (used + needed > cap && !current.isEmpty()) {
                        trimTrailingGap(current);
                        parts.add(current);
                        current = new ArrayList<>();
                        used = 0;
                        cap = TEXT_AREA_H;
                    }
                    current.add(row);
                    used += row.height();
                }
                trimTrailingGap(current);
                if (!current.isEmpty() || parts.isEmpty()) {
                    parts.add(current);
                }
                for (int i = 0; i < parts.size(); i++) {
                    list.add(new Sheet(p, i, parts.size(), List.copyOf(parts.get(i))));
                }
            }
            all.add(list);
        }
        sheets = all;
    }

    private static void trimTrailingGap(List<Row> rows) {
        while (!rows.isEmpty() && rows.get(rows.size() - 1).text() == null) {
            rows.remove(rows.size() - 1);
        }
    }

    private List<Row> layoutRows(Page p) {
        List<Row> rows = new ArrayList<>();
        for (String raw : p.lines()) {
            Component text;
            int color = INK;
            boolean heading = false;
            if (raw.startsWith("# ")) {
                text = Component.literal(raw.substring(2)).withStyle(ChatFormatting.BOLD);
                color = PURPLE;
                heading = true;
            } else if (raw.startsWith("! ")) {
                text = Component.literal(raw.substring(2));
                color = GOLD;
            } else {
                text = Component.literal("- " + raw);
            }
            for (FormattedCharSequence wrapped : font.split(text, TEXT_W)) {
                rows.add(new Row(wrapped, color, LINE_H, heading));
            }
            if (!heading) {
                rows.add(new Row(null, 0, GAP_H, false));
            }
        }
        return rows;
    }

    private static int visualHeight(Visual visual) {
        return switch (visual) {
            case WAND_SHAPELESS, WAND_COMBINE, WAND_MODIFIER -> 43;
            case WAND_GRID -> 67;
            case MODIFIER_ITEMS -> 72;
            case SPELLCRAFT_UI -> 135;
            case SPELLCRAFT_RECIPE, SPELLCRAFT_OUTPUTS, SHAPE_MAP -> 94;
            case GRIMOIRE_UI, WAND_UPGRADE_UI, PLAYER_UPGRADE_UI, WARD_CRAFTER_UI, UTILITY_MAP, CREATION_MAP -> 100;
            case RITUAL_MAP -> 108;
            case GUIDE_INDEX, MANA_MAP, XP_MAP -> 100;
            case NONE -> 0;
        };
    }

    private List<Sheet> currentSheets() {
        return sheets.isEmpty() ? List.of() : sheets.get(chapter);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            nextPage();
            rebuildButtons();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            previousPage();
            rebuildButtons();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double designX = designMouse(mouseX);
        double designY = designMouse(mouseY);
        if (button == 0) {
            int pageX = bookLeft() + LEFT_PAGE_X;
            int listTop = layoutTop() + CONTENT_Y + 44;
            if (designX >= pageX + 30 && designX < pageX + PAGE_W - 30 && designY >= listTop) {
                int row = (int) ((designY - listTop) / CHAPTER_ROW_H);
                int index = chapterScroll + row;
                if (row < visibleChapterRows() && index >= 0 && index < CHAPTERS.size()) {
                    chapter = index;
                    page = 0;
                    rebuildButtons();
                    return true;
                }
            }
        }
        return screenMouseClicked(designX, designY, button);
    }

    private int bookLeft() {
        return layoutLeft() + BOOK_PAD_X;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        hoveredTooltip = List.of();
        renderBackground(graphics);
        int designMouseX = designMouseX(mouseX);
        int designMouseY = designMouseY(mouseY);
        int left = bookLeft();
        int top = layoutTop();
        pushResponsivePose(graphics);
        drawBook(graphics, left, top);
        renderLeftPage(graphics, left + LEFT_PAGE_X, top + CONTENT_Y);
        renderRightPage(graphics, left + RIGHT_PAGE_X, top + CONTENT_Y, designMouseX, designMouseY);
        super.render(graphics, designMouseX, designMouseY, partialTick);
        popResponsivePose(graphics);
        if (!hoveredTooltip.isEmpty()) {
            graphics.renderComponentTooltip(font, hoveredTooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        double designX = designMouse(mouseX);
        double designY = designMouse(mouseY);
        int left = bookLeft();
        int top = layoutTop();
        int pageX = left + LEFT_PAGE_X;
        int pageY = top + PAGE_Y;
        if (designX >= pageX && designX < pageX + PAGE_W && designY >= pageY && designY < pageY + PAGE_H) {
            int previous = chapterScroll;
            chapterScroll -= (int) Math.signum(delta);
            clampChapterScroll();
            return previous != chapterScroll || screenMouseScrolled(designX, designY, delta);
        }
        return screenMouseScrolled(designX, designY, delta);
    }

    private void drawBook(GuiGraphics graphics, int left, int top) {
        graphics.fill(left + 2, top + 6, left + WIDTH - 2, top + HEIGHT, 0x88000000);
        ArcaneUi.frame(graphics, left + 8, top + 8, WIDTH - 16, HEIGHT - 16, 0xFFE7C477);
        graphics.fill(left + 12, top + 12, left + WIDTH - 12, top + HEIGHT - 12, 0xFF2A1734);

        drawPage(graphics, left + LEFT_PAGE_X, top + PAGE_Y, true);
        drawPage(graphics, left + RIGHT_PAGE_X, top + PAGE_Y, false);

        graphics.fill(left + WIDTH / 2 - 4, top + 13, left + WIDTH / 2 + 4, top + HEIGHT - 13, 0xFF261125);
        graphics.fill(left + WIDTH / 2 - 1, top + 18, left + WIDTH / 2 + 1, top + HEIGHT - 18, 0x665C3560);
        graphics.drawCenteredString(font, "OurMagic Guide - Illustrated Ritual Edition", left + WIDTH / 2, top + 3, 0xFFE9C8FF);
    }

    private void drawPage(GuiGraphics graphics, int x, int y, boolean leftPage) {
        graphics.fill(x, y, x + PAGE_W, y + PAGE_H, 0xFFE3C992);
        graphics.fill(x + 3, y + 3, x + PAGE_W - 3, y + PAGE_H - 3, 0xFFF1DBA8);
        ArcaneUi.border(graphics, x + 2, y + 2, PAGE_W - 4, PAGE_H - 4, 0xFFB18B56);
        graphics.fill(x + (leftPage ? PAGE_W - 10 : 8), y + 7, x + (leftPage ? PAGE_W - 8 : 10), y + PAGE_H - 7, 0x22A16F3F);
        graphics.fill(x + 9, y + 12, x + PAGE_W - 9, y + 13, 0x449B6B24);
        graphics.fill(x + 9, y + PAGE_H - 13, x + PAGE_W - 9, y + PAGE_H - 12, 0x449B6B24);
    }

    private void renderLeftPage(GuiGraphics graphics, int x, int y) {
        drawPageHeader(graphics, "Chapters", "Scroll for more / click to jump", x, y);
        clampChapterScroll();
        int itemY = y + 44;
        int visible = visibleChapterRows();
        for (int row = 0; row < visible; row++) {
            int i = chapterScroll + row;
            if (i >= CHAPTERS.size()) {
                break;
            }
            Chapter entry = CHAPTERS.get(i);
            int color = i == chapter ? PURPLE : INK;
            int cardX = x + 30;
            graphics.fill(cardX, itemY - 3, x + PAGE_W - 32, itemY + 21,
                    i == chapter ? 0x335B147F : 0x22FFFFFF);
            graphics.fill(cardX, itemY - 3, cardX + 2, itemY + 21,
                    i == chapter ? PURPLE : 0x669B6B24);
            graphics.drawString(font, (i + 1) + ". " + entry.title(), x + 40, itemY, color, false);
            graphics.drawString(font, entry.summary(), x + 52, itemY + 11, MUTED_INK, false);
            itemY += CHAPTER_ROW_H;
        }
        drawChapterScrollIndicator(graphics, x, y);
        drawPageFooter(graphics, "Page " + (page + 1) + " of " + Math.max(1, currentSheets().size()), x, y);
    }

    private void drawChapterScrollIndicator(GuiGraphics graphics, int x, int y) {
        int visible = visibleChapterRows();
        if (CHAPTERS.size() <= visible) {
            return;
        }

        int trackX = x + PAGE_W - 28;
        int trackY = y + 45;
        int trackH = visible * CHAPTER_ROW_H - 8;
        graphics.fill(trackX, trackY, trackX + 3, trackY + trackH, 0x444A3652);
        int maxScroll = Math.max(1, CHAPTERS.size() - visible);
        int thumbH = Math.max(18, trackH * visible / CHAPTERS.size());
        int thumbY = trackY + (trackH - thumbH) * chapterScroll / maxScroll;
        graphics.fill(trackX - 1, thumbY, trackX + 4, thumbY + thumbH, 0xAA5B147F);
    }

    private int visibleChapterRows() {
        return Math.max(1, (PAGE_H - 96) / CHAPTER_ROW_H);
    }

    private void clampChapterScroll() {
        int max = Math.max(0, CHAPTERS.size() - visibleChapterRows());
        chapterScroll = Math.max(0, Math.min(chapterScroll, max));
    }

    private void renderRightPage(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        List<Sheet> chapterSheets = currentSheets();
        if (chapterSheets.isEmpty()) {
            return;
        }
        Chapter currentChapter = CHAPTERS.get(chapter);
        Sheet sheet = chapterSheets.get(Math.min(page, chapterSheets.size() - 1));
        Page current = sheet.page();
        String subtitle = sheet.parts() > 1
                ? current.summary() + "  (" + (sheet.part() + 1) + "/" + sheet.parts() + ")"
                : current.summary();
        drawPageHeader(graphics, current.title(), subtitle, x, y);

        int textY = y + TEXT_TOP;
        if (sheet.part() == 0 && current.visual() != Visual.NONE) {
            textY = renderPageVisual(graphics, current.visual(), x, textY, mouseX, mouseY);
        }
        for (Row row : sheet.rows()) {
            if (row.text() != null) {
                graphics.drawString(font, row.text(), x + TEXT_X, textY, row.color(), false);
            }
            textY += row.height();
        }
        drawPageFooter(graphics, currentChapter.title() + " " + (page + 1) + "/" + chapterSheets.size(), x, y);
    }

    private void drawPageHeader(GuiGraphics graphics, String heading, String subheading, int pageX, int pageY) {
        int x = pageX + 18;
        int y = pageY + 8;
        int w = PAGE_W - 36;
        graphics.fill(x, y, x + w, y + 26, HEADER_BG);
        graphics.fill(x, y + 25, x + w, y + 26, 0x66734824);
        graphics.drawString(font, Component.literal(heading), x + 8, y + 5, PURPLE, false);
        if (!subheading.isEmpty()) {
            graphics.drawString(font, Component.literal(subheading), x + 8, y + 16, GOLD, false);
        }
    }

    private void drawPageFooter(GuiGraphics graphics, String text, int pageX, int pageY) {
        int textX = pageX + (PAGE_W - font.width(text)) / 2;
        int textY = pageY + PAGE_H - 45;
        graphics.drawString(font, text, textX, textY, INK, false);
    }

    private int renderPageVisual(GuiGraphics graphics, Visual visual, int x, int y, int mouseX, int mouseY) {
        return switch (visual) {
            case WAND_SHAPELESS -> renderWandShapeless(graphics, x, y);
            case WAND_GRID -> renderWandGrid(graphics, x, y);
            case WAND_COMBINE -> renderWandCombine(graphics, x, y);
            case WAND_MODIFIER -> renderWandModifier(graphics, x, y);
            case MODIFIER_ITEMS -> renderModifierItems(graphics, x, y, mouseX, mouseY);
            case SPELLCRAFT_UI, SPELLCRAFT_RECIPE, SPELLCRAFT_OUTPUTS, SHAPE_MAP,
                    GRIMOIRE_UI, WAND_UPGRADE_UI, PLAYER_UPGRADE_UI, WARD_CRAFTER_UI, RITUAL_MAP, UTILITY_MAP, CREATION_MAP, GUIDE_INDEX, MANA_MAP, XP_MAP ->
                    GuideBookIllustrations.render(graphics, font, visual, x + TEXT_X, y, mouseX, mouseY,
                            tooltip -> hoveredTooltip = tooltip);
            case NONE -> y;
        };
    }

    private int renderWandShapeless(GuiGraphics graphics, int x, int y) {
        int startX = centeredContentX(x, 133);
        drawItemBox(graphics, new ItemStack(Items.STICK, 2), startX, y);
        drawPlus(graphics, startX + 21, y + 5);
        drawItemBox(graphics, new ItemStack(Items.AMETHYST_SHARD), startX + 32, y);
        drawPlus(graphics, startX + 53, y + 5);
        drawItemBox(graphics, new ItemStack(Items.GLOWSTONE_DUST), startX + 64, y);
        drawArrow(graphics, startX + 88, y + 7);
        drawItemBox(graphics, new ItemStack(ModItems.WAND.get()), startX + 111, y);
        drawCenteredPlain(graphics, "shapeless", x + PAGE_W / 2, y + 25, MUTED_INK);
        return y + 43;
    }

    private int renderWandGrid(GuiGraphics graphics, int x, int y) {
        int startX = centeredContentX(x, 115);
        int gridX = startX;
        drawGridSlot(graphics, new ItemStack(Items.AMETHYST_SHARD), gridX, y);
        drawGridSlot(graphics, new ItemStack(Items.GLOWSTONE_DUST), gridX + 19, y);
        drawGridSlot(graphics, ItemStack.EMPTY, gridX + 38, y);
        drawGridSlot(graphics, new ItemStack(Items.STICK), gridX, y + 19);
        drawGridSlot(graphics, ItemStack.EMPTY, gridX + 19, y + 19);
        drawGridSlot(graphics, ItemStack.EMPTY, gridX + 38, y + 19);
        drawGridSlot(graphics, new ItemStack(Items.STICK), gridX, y + 38);
        drawGridSlot(graphics, ItemStack.EMPTY, gridX + 19, y + 38);
        drawGridSlot(graphics, ItemStack.EMPTY, gridX + 38, y + 38);
        drawArrow(graphics, startX + 68, y + 24);
        drawItemBox(graphics, new ItemStack(ModItems.WAND.get()), startX + 93, y + 20);
        return y + 67;
    }

    private int renderWandCombine(GuiGraphics graphics, int x, int y) {
        int startX = centeredContentX(x, 110);
        drawItemBox(graphics, new ItemStack(ModItems.WAND.get()), startX, y);
        drawPlus(graphics, startX + 23, y + 5);
        drawItemBox(graphics, new ItemStack(ModItems.WAND.get()), startX + 36, y);
        drawArrow(graphics, startX + 64, y + 7);
        drawItemBox(graphics, new ItemStack(ModItems.WAND.get()), startX + 88, y);
        drawCenteredPlain(graphics, "anvil merge", x + PAGE_W / 2, y + 25, MUTED_INK);
        return y + 43;
    }

    private int renderWandModifier(GuiGraphics graphics, int x, int y) {
        int startX = centeredContentX(x, 110);
        drawItemBox(graphics, new ItemStack(ModItems.WAND.get()), startX, y);
        drawPlus(graphics, startX + 23, y + 5);
        drawItemBox(graphics, new ItemStack(Items.REDSTONE), startX + 36, y);
        drawArrow(graphics, startX + 64, y + 7);
        drawItemBox(graphics, new ItemStack(ModItems.WAND.get()), startX + 88, y);
        drawCenteredPlain(graphics, "wand + modifier", x + PAGE_W / 2, y + 25, MUTED_INK);
        return y + 43;
    }

    private int renderModifierItems(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        int startX = centeredContentX(x, 118);
        drawLabeledModifier(graphics, new ItemStack(Items.DIAMOND), "Hard", startX, y, mouseX, mouseY, List.of(
                Component.literal("Hardness"),
                Component.literal("Level 1: utility duration 1.10x"),
                Component.literal("Each level adds another +10%"),
                Component.literal("No hard cap except wand slots")
        ));
        drawLabeledModifier(graphics, new ItemStack(Items.REDSTONE), "Haste", startX + 41, y, mouseX, mouseY, List.of(
                Component.literal("Haste"),
                Component.literal("Level 1: cooldown 0.92x"),
                Component.literal("Each level removes another 8%"),
                Component.literal("Minimum cooldown: 0.35x")
        ));
        drawLabeledModifier(graphics, new ItemStack(Items.QUARTZ), "Focus", startX + 82, y, mouseX, mouseY, List.of(
                Component.literal("Focus"),
                Component.literal("Level 1: mana 0.94x, range 1.05x"),
                Component.literal("Mana drops 6% per level"),
                Component.literal("Minimum mana: 0.35x")
        ));
        drawLabeledModifier(graphics, new ItemStack(Items.NETHERITE_INGOT), "Power", startX, y + 33, mouseX, mouseY, List.of(
                Component.literal("Potency"),
                Component.literal("Level 1: damage 1.12x"),
                Component.literal("Each level adds another +12%"),
                Component.literal("No hard cap except wand slots")
        ));
        drawLabeledModifier(graphics, new ItemStack(Items.SLIME_BALL), "Range", startX + 41, y + 33, mouseX, mouseY, List.of(
                Component.literal("Elasticity"),
                Component.literal("Level 1: radius 1.10x"),
                Component.literal("Each level adds another +10%"),
                Component.literal("Helps area and spread effects")
        ));
        drawLabeledModifier(graphics, new ItemStack(Items.LAPIS_LAZULI), "XP", startX + 82, y + 33, mouseX, mouseY, List.of(
                Component.literal("Wisdom"),
                Component.literal("Level 1: spell XP 1.15x"),
                Component.literal("Each level adds another +15%"),
                Component.literal("No hard cap except wand slots")
        ));
        return y + 72;
    }

    private int centeredContentX(int pageX, int contentWidth) {
        return pageX + (PAGE_W - contentWidth) / 2;
    }

    private void drawCenteredPlain(GuiGraphics graphics, String text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private void drawGridSlot(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0x664B3420);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x33FFFFFF);
        if (!stack.isEmpty()) {
            graphics.renderFakeItem(stack, x + 1, y + 1);
            graphics.renderItemDecorations(font, stack, x + 1, y + 1);
        }
    }

    private void drawItemBox(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.fill(x - 2, y - 2, x + 20, y + 20, 0x664B3420);
        graphics.fill(x - 1, y - 1, x + 19, y + 19, 0x33FFFFFF);
        graphics.renderFakeItem(stack, x + 1, y + 1);
        graphics.renderItemDecorations(font, stack, x + 1, y + 1);
    }

    private void drawLabeledItem(GuiGraphics graphics, ItemStack stack, String label, int x, int y) {
        drawItemBox(graphics, stack, x + 8, y);
        graphics.drawCenteredString(font, label, x + 18, y + 23, MUTED_INK);
    }

    private void drawLabeledModifier(GuiGraphics graphics, ItemStack stack, String label, int x, int y, int mouseX, int mouseY, List<Component> tooltip) {
        drawLabeledItem(graphics, stack, label, x, y);
        if (mouseX >= x + 6 && mouseX < x + 30 && mouseY >= y - 2 && mouseY < y + 31) {
            graphics.fill(x + 6, y - 2, x + 30, y + 31, 0x22FFFFFF);
            hoveredTooltip = tooltip;
        }
    }

    private void drawPlus(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, "+", x, y, GOLD, false);
    }

    private void drawArrow(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, ">", x, y, GOLD, false);
    }

    private void previousPage() {
        if (page > 0) {
            page--;
            return;
        }
        if (chapter > 0) {
            chapter--;
            page = Math.max(0, sheets.get(chapter).size() - 1);
        }
    }

    private void nextPage() {
        if (page < currentSheets().size() - 1) {
            page++;
            return;
        }
        if (chapter < CHAPTERS.size() - 1) {
            chapter++;
            page = 0;
        }
    }

    private boolean hasPreviousPage() {
        return page > 0 || chapter > 0;
    }

    private boolean hasNextPage() {
        return page < currentSheets().size() - 1 || chapter < CHAPTERS.size() - 1;
    }

    private record Row(FormattedCharSequence text, int color, int height, boolean heading) {
    }

    private record Sheet(Page page, int part, int parts, List<Row> rows) {
    }

    private final class BookmarkButton extends Button {
        private final int index;

        private BookmarkButton(int x, int y, int tabHeight, int index, OnPress onPress) {
            super(x, y, 24, tabHeight, Component.literal(String.valueOf(index + 1)), onPress, DEFAULT_NARRATION);
            this.index = index;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int color = index == chapter ? 0xFFE9B85A : isHoveredOrFocused() ? 0xFFD080C8 : 0xFF7C3E96;
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xFF2A1734);
            graphics.fill(getX() + 2, getY() + 2, getX() + width, getY() + height - 2, color);
            graphics.drawCenteredString(font, getMessage(), getX() + width / 2 + 1, getY() + (height - 8) / 2, 0xFF1C1020);
        }
    }

    private final class PageArrowButton extends Button {
        private final boolean next;

        private PageArrowButton(int x, int y, boolean next, OnPress onPress) {
            super(x, y, 22, 18, Component.literal(next ? ">" : "<"), onPress, DEFAULT_NARRATION);
            this.next = next;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean disabled = next ? !hasNextPage() : !hasPreviousPage();
            active = !disabled;
            int color = disabled ? 0xFF7B6A59 : isHoveredOrFocused() ? 0xFFB070D0 : GOLD;
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0x66302020);
            graphics.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + 5, color);
        }
    }
}
