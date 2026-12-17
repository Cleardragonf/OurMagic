package com.ourmagic.client;

import com.ourmagic.magic.ward.WardBookCatalog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Two-page ward handbook with a searchable live catalog sourced from the ward registry. */
public class WardBookScreen extends ResponsiveScreen {
    private static final int WIDTH = 620;
    private static final int HEIGHT = 340;
    private static final int PAGE_W = 286;
    private static final int LEFT_X = 18;
    private static final int RIGHT_X = 316;
    private static final int PAGE_Y = 42;
    private static final int PAGE_H = 282;
    private static final int ROW_H = 16;
    private static final int VISIBLE_ROWS = 13;
    private static final int PAPER = 0xFFF0DFC0;
    private static final int PAPER_EDGE = 0xFF9F7B4B;
    private static final int INK = 0xFF24170E;
    private static final int MUTED = 0xFF604A37;
    private static final int PURPLE = 0xFF5B147F;
    private static final int DARK_RED = 0xFF7A261F;

    private final List<WardBookCatalog.Entry> allEntries = WardBookCatalog.entries();
    private Mode mode = Mode.CATALOG;
    private EditBox searchBox;
    private int scrollOffset;
    private int detailsScroll, detailsMax;
    private String selectedKey;

    public WardBookScreen() {
        super(Component.literal("Ward Book"), WIDTH, HEIGHT);
        if (!allEntries.isEmpty()) {
            selectedKey = allEntries.get(0).key();
        }
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new WardBookScreen());
    }

    @Override
    protected void init() {
        super.init();
        int left = layoutLeft();
        int top = layoutTop();
        int buttonY = top + 12;
        addRenderableWidget(Button.builder(Component.literal("Catalog"), b -> setMode(Mode.CATALOG)).bounds(left + 18, buttonY, 78, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Basics"), b -> setMode(Mode.BASICS)).bounds(left + 102, buttonY, 72, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Targeting"), b -> setMode(Mode.TARGETING)).bounds(left + 180, buttonY, 82, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Leveling"), b -> setMode(Mode.LEVELING)).bounds(left + 268, buttonY, 78, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose()).bounds(left + WIDTH - 88, buttonY, 70, 20).build());

        searchBox = new EditBox(font, left + LEFT_X + 10, top + PAGE_Y + 31, PAGE_W - 20, 18, Component.literal("Search wards"));
        searchBox.setHint(Component.literal("Search "+allEntries.size()+" wards"));
        searchBox.setResponder(value -> {
            scrollOffset = 0;detailsScroll=0;
            List<WardBookCatalog.Entry> filtered = filteredEntries();
            if (!filtered.isEmpty() && filtered.stream().noneMatch(entry -> entry.key().equals(selectedKey))) {
                selectedKey = filtered.get(0).key();
            }
        });
        addRenderableWidget(searchBox);
        updateSearchVisibility();
    }

    private void setMode(Mode next) {
        mode = next;detailsScroll=0;
        scrollOffset = 0;
        updateSearchVisibility();
    }

    private void updateSearchVisibility() {
        if (searchBox != null) {
            searchBox.visible = mode == Mode.CATALOG;
            searchBox.active = mode == Mode.CATALOG;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int designMouseX = designMouseX(mouseX);
        int designMouseY = designMouseY(mouseY);
        int left = layoutLeft();
        int top = layoutTop();
        pushResponsivePose(graphics);
        drawBook(graphics, left, top);
        super.render(graphics, designMouseX, designMouseY, partialTick);

        switch (mode) {
            case CATALOG -> renderCatalog(graphics, left, top, designMouseX, designMouseY);
            case BASICS -> renderBasics(graphics, left, top);
            case TARGETING -> renderTargeting(graphics, left, top);
            case LEVELING -> renderLeveling(graphics, left, top);
        }
        popResponsivePose(graphics);
    }

    private void drawBook(GuiGraphics graphics, int left, int top) {
        graphics.fill(left + LEFT_X, top + PAGE_Y, left + LEFT_X + PAGE_W, top + PAGE_Y + PAGE_H, PAPER_EDGE);
        graphics.fill(left + LEFT_X + 2, top + PAGE_Y + 2, left + LEFT_X + PAGE_W - 2, top + PAGE_Y + PAGE_H - 2, PAPER);
        graphics.fill(left + RIGHT_X, top + PAGE_Y, left + RIGHT_X + PAGE_W, top + PAGE_Y + PAGE_H, PAPER_EDGE);
        graphics.fill(left + RIGHT_X + 2, top + PAGE_Y + 2, left + RIGHT_X + PAGE_W - 2, top + PAGE_Y + PAGE_H - 2, PAPER);
        graphics.fill(left + WIDTH / 2 - 3, top + PAGE_Y, left + WIDTH / 2 + 3, top + PAGE_Y + PAGE_H, 0xFF6D4A2D);
        graphics.drawCenteredString(font, "THE WARD BOOK", left + WIDTH / 2, top + PAGE_Y + 8, PURPLE);
    }

    private void renderCatalog(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        int lx = left + LEFT_X + 10;
        int ly = top + PAGE_Y + 56;
        List<WardBookCatalog.Entry> filtered = filteredEntries();
        graphics.drawString(font, filtered.size() + " ward modules", lx, top + PAGE_Y + 18, MUTED, false);

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = scrollOffset + row;
            if (index >= filtered.size()) break;
            WardBookCatalog.Entry entry = filtered.get(index);
            int y = ly + row * ROW_H;
            boolean selected = entry.key().equals(selectedKey);
            boolean hovered = mouseX >= lx && mouseX < lx + PAGE_W - 20 && mouseY >= y && mouseY < y + ROW_H;
            if (selected || hovered) {
                graphics.fill(lx - 2, y - 2, lx + PAGE_W - 20, y + ROW_H - 2, selected ? 0x335B147F : 0x227A5B38);
            }
            int color = entry.category().equals("ENVIRONMENT") ? 0xFF3C6B35 : DARK_RED;
            graphics.drawString(font, compact(entry.name(), 25), lx + 2, y + 2, selected ? PURPLE : color, false);
        }
        if (filtered.isEmpty()) {
            graphics.drawString(font, "No matching wards", lx, ly, DARK_RED, false);
        }

        WardBookCatalog.Entry selected = filtered.isEmpty()?null:selectedEntry();
        int rx=left+RIGHT_X+12, ry=top+PAGE_Y+26, w=PAGE_W-24;
        if(selected==null){
            graphics.drawString(font,"Choose a ward to inspect",rx,ry,PURPLE,false);
            return;
        }
        graphics.fill(rx,ry,rx+w,ry+35,0x225B147F);
        graphics.drawString(font,ArcaneUi.fit(font,selected.name(),w-12),rx+6,ry+5,PURPLE,false);
        boolean environment=selected.category().equals("ENVIRONMENT");
        graphics.drawString(font,environment?"Territory effect":"Entity-triggered effect",rx+6,ry+20,environment?0xFF3C6B35:DARK_RED,false);
        int viewTop=ry+42, viewBottom=top+PAGE_Y+PAGE_H-18;
        int body=viewTop-detailsScroll;
        graphics.enableScissor((int)(rx*uiScale),(int)(viewTop*uiScale),(int)((rx+w)*uiScale),(int)(viewBottom*uiScale));
        body=section(graphics,"What it does",selected.description(),rx,body,w);
        body=section(graphics,"Who it affects",selected.targetHint(),rx,body,w);
        body=section(graphics,"Energy type",selected.magicType(),rx,body,w);
        graphics.drawString(font,"Mana requirements",rx,body,PURPLE,false);body+=13;
        graphics.fill(rx,body,rx+w,body+33,0x227A5B38);
        graphics.drawString(font,"Passive: "+selected.basePassiveCost(),rx+6,body+5,INK,false);
        graphics.drawString(font,"Activation: "+selected.baseActiveCost(),rx+6,body+19,INK,false);
        body+=39;
        body=section(graphics,selected.scalable()?"Level upgrades (uncapped)":"Fixed level (Lv. 1)",selected.scaling(),rx,body,w);
        graphics.disableScissor();
        detailsMax=Math.max(0,body+detailsScroll-viewBottom);
        detailsScroll=Math.min(detailsScroll,detailsMax);
        if(detailsMax>0){
            int track=viewBottom-viewTop,thumb=Math.max(12,track*track/(track+detailsMax));
            int offset=(track-thumb)*detailsScroll/detailsMax;
            graphics.fill(rx+w+3,viewTop,rx+w+6,viewBottom,0x337A5B38);
            graphics.fill(rx+w+3,viewTop+offset,rx+w+6,viewTop+offset+thumb,0xFF795399);
            graphics.drawCenteredString(font,"Scroll for more details",rx+w/2,viewBottom+5,MUTED);
        }
    }

    private int section(GuiGraphics g,String title,String description,int x,int y,int w){
        g.drawString(font,title,x,y,PURPLE,false);
        y+=13;
        return y+drawWrapped(g,description,x,y,w,INK,2)+9;
    }

    private void renderBasics(GuiGraphics graphics, int left, int top) {
        int lx = left + LEFT_X + 12;
        int rx = left + RIGHT_X + 12;
        int y = top + PAGE_Y + 30;
        graphics.drawString(font, "Ward Core Basics", lx, y, PURPLE, false);
        y += 18;
        y += drawWrapped(graphics,
                "Permanent wards live on a Ward Core. Craft a Ward Diagram in the Ward Crafter, then right-click the Ward Core with that diagram to install the module.",
                lx, y, PAGE_W - 24, INK, 2) + 8;
        y += drawWrapped(graphics,
                "One Core owns one territory. Sphere and Cube need no perimeter stones. Custom uses Ward Tuner-linked perimeter stones as the X/Z boundary while radius controls vertical height.",
                lx, y, PAGE_W - 24, INK, 2) + 8;
        y += drawWrapped(graphics,
                "Additional connected Ward Stones add module capacity, mana capacity, and maximum territory radius.",
                lx, y, PAGE_W - 24, INK, 2) + 8;
        drawWrapped(graphics,
                "Camouflage hides entities automatically. For blocks, bind a Ward Tuner, right-click air to switch to CAMOUFLAGE SELECT mode, then click blocks in the territory to hide/reveal them for outside viewers. Connected Ward Stone and Magic Battery multiblocks toggle as one machine from any member.",
                lx, y, PAGE_W - 24, INK, 3);

        y = top + PAGE_Y + 30;
        graphics.drawString(font, "Module Types", rx, y, PURPLE, false);
        y += 18;
        y += drawWrapped(graphics,
                "ENVIRONMENT modules continually maintain the territory: fire suppression, weather control, growth, light, air, access protection, and similar effects.",
                rx, y, PAGE_W - 24, INK, 2) + 8;
        y += drawWrapped(graphics,
                "TRIGGER modules react to matching entities. They can heal allies, fire missiles, bind intruders, drain mana, stun targets, or run another target-compatible spell payload.",
                rx, y, PAGE_W - 24, INK, 2) + 8;
        drawWrapped(graphics,
                "Every installed module has its own enabled state and, when meaningful, its own independent ward level.",
                rx, y, PAGE_W - 24, INK, 2);
    }

    private void renderTargeting(GuiGraphics graphics, int left, int top) {
        int lx = left + LEFT_X + 12;
        int rx = left + RIGHT_X + 12;
        int y = top + PAGE_Y + 30;
        graphics.drawString(font, "Trigger Target Rules", lx, y, PURPLE, false);
        y += 18;
        String[] targets = {
                "Non-Allied - entities not recognized as allies.",
                "Hostile - hostile targets/intruders.",
                "Players - player targets.",
                "Allies - the owner and allied targets.",
                "Mobs - non-player living mobs.",
                "Monsters - hostile monster category.",
                "Passive - passive/non-hostile mobs.",
                "Animals - animal-category targets.",
                "Any - any living target allowed by the effect."
        };
        for (String target : targets) {
            y += drawWrapped(graphics, target, lx, y, PAGE_W - 24, INK, 1) + 3;
        }

        y = top + PAGE_Y + 30;
        graphics.drawString(font, "Choosing Wisely", rx, y, PURPLE, false);
        y += 18;
        y += drawWrapped(graphics,
                "Use Allies for Heal, Fortify, Regenerate, Mana Shield and similar protective modules. Use Hostile/Non-Allied for Missile, Bind, Stun, Weakening and other defenses.",
                rx, y, PAGE_W - 24, INK, 2) + 8;
        y += drawWrapped(graphics,
                "Environmental modules do not need an entity filter to do their territory job, so the Ward Crafter treats them as territory/Any modules.",
                rx, y, PAGE_W - 24, INK, 2) + 8;
        drawWrapped(graphics,
                "Parameterized player/mob filters may further narrow a trigger ward when the Ward Crafter exposes those options.",
                rx, y, PAGE_W - 24, INK, 2);
    }

    private void renderLeveling(GuiGraphics graphics, int left, int top) {
        int lx = left + LEFT_X + 12;
        int rx = left + RIGHT_X + 12;
        int y = top + PAGE_Y + 30;
        graphics.drawString(font, "Uncapped Ward Levels", lx, y, PURPLE, false);
        y += 18;
        y += drawWrapped(graphics,
                "Scalable ward modules have no gameplay maximum level. Use the - / + controls on the Ward Core to adjust each module independently; Shift-click changes 10 levels at a time.",
                lx, y, PAGE_W - 24, INK, 2) + 8;
        graphics.drawString(font, "Mana cost", lx, y, DARK_RED, false);
        y += 14;
        y += drawWrapped(graphics,
                "Multiplier = 1 + 0.30 x (Level - 1). Every additional level therefore demands more of that ward's elemental mana and eventually requires a larger Ward Stone network.",
                lx, y, PAGE_W - 24, INK, 2) + 8;
        graphics.drawString(font, "Binary wards", lx, y, DARK_RED, false);
        y += 14;
        drawWrapped(graphics,
                "Protections with no meaningful stronger state remain Lv.1 instead of charging extra power for the same yes/no result.",
                lx, y, PAGE_W - 24, INK, 2);

        y = top + PAGE_Y + 30;
        graphics.drawString(font, "Strength Scaling", rx, y, PURPLE, false);
        y += 18;
        y += drawWrapped(graphics,
                "General spell power uses diminishing returns: Power = 1 + 0.12 x sqrt(Level - 1). High levels stay useful without making damage scale linearly forever.",
                rx, y, PAGE_W - 24, INK, 2) + 8;
        y += drawWrapped(graphics,
                "Environmental throughput improves logarithmically. Higher-level growth, freeze/thaw, light, weather and maintenance wards scan/process more territory per tick without multiplying server work directly by ward level.",
                rx, y, PAGE_W - 24, INK, 2) + 8;
        drawWrapped(graphics,
                "Specific effects may also scale healing, mana drain, control strength, alarm responsiveness, projectile/spell power, or other behavior appropriate to that ward.",
                rx, y, PAGE_W - 24, INK, 2);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double designX = designMouse(mouseX);
        double designY = designMouse(mouseY);
        if (mode == Mode.CATALOG) {
            int left = layoutLeft();
            int top = layoutTop();
            int lx = left + LEFT_X + 10;
            int ly = top + PAGE_Y + 56;
            if (designX >= lx && designX < lx + PAGE_W - 20 && designY >= ly && designY < ly + VISIBLE_ROWS * ROW_H) {
                int row = ((int) designY - ly) / ROW_H;
                int index = scrollOffset + row;
                List<WardBookCatalog.Entry> filtered = filteredEntries();
                if (index >= 0 && index < filtered.size()) {
                    selectedKey = filtered.get(index).key();detailsScroll=0;
                    return true;
                }
            }
        }
        return screenMouseClicked(designX, designY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mode == Mode.CATALOG) {
            double x=designMouse(mouseX),y=designMouse(mouseY);
            if(x>=layoutLeft()+RIGHT_X&&x<layoutLeft()+RIGHT_X+PAGE_W&&y>=layoutTop()+PAGE_Y&&y<layoutTop()+PAGE_Y+PAGE_H){
                detailsScroll=Math.max(0,Math.min(detailsMax,detailsScroll-(int)Math.signum(delta)*24));return true;
            }
            int max = Math.max(0, filteredEntries().size() - VISIBLE_ROWS);
            scrollOffset = Math.max(0, Math.min(max, scrollOffset - (int) Math.signum(delta)));
            return true;
        }
        return screenMouseScrolled(designMouse(mouseX), designMouse(mouseY), delta);
    }

    private List<WardBookCatalog.Entry> filteredEntries() {
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) return allEntries;
        List<WardBookCatalog.Entry> out = new ArrayList<>();
        for (WardBookCatalog.Entry entry : allEntries) {
            if (entry.name().toLowerCase(Locale.ROOT).contains(query)
                    || entry.key().toLowerCase(Locale.ROOT).contains(query)
                    || entry.category().toLowerCase(Locale.ROOT).contains(query)
                    || entry.magicType().toLowerCase(Locale.ROOT).contains(query)) {
                out.add(entry);
            }
        }
        return out;
    }

    private WardBookCatalog.Entry selectedEntry() {
        return allEntries.stream().filter(entry -> entry.key().equals(selectedKey)).findFirst().orElse(null);
    }

    private int drawWrapped(GuiGraphics graphics, String text, int x, int y, int maxWidth, int color, int lineGap) {
        List<FormattedCharSequence> lines = font.split(Component.literal(text), maxWidth);
        int dy = 0;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, x, y + dy, color, false);
            dy += font.lineHeight + lineGap;
        }
        return dy;
    }

    private static String compact(String value, int max) {
        return value.length() <= max ? value : value.substring(0, Math.max(1, max - 3)) + "...";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private enum Mode {
        CATALOG,
        BASICS,
        TARGETING,
        LEVELING
    }
}
