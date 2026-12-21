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
    private static final int[] COVERS = {0xFF416749, 0xFF304F80, 0xFF684080, 0xFF873B3B, 0xFF285C62, 0xFF80552F, 0xFF9B6331};
    private int volumeIndex;
    private int coverColor() { return COVERS[Math.floorMod(volumeIndex,COVERS.length)]; }
    private int coverShade(float amount) {
        int c=coverColor();
        return 0xFF000000 | ((int)(((c>>16)&255)*amount)<<16) | ((int)(((c>>8)&255)*amount)<<8) | (int)((c&255)*amount);
    }
    private List<Chapter> CHAPTERS = GuideVolumes.ALL.get(0).chapters();
    private boolean volumeMenu;
    private static final int TEXT_TOP = 46;
    private static final int TEXT_AREA_H = PAGE_H - 48 - TEXT_TOP;
    private static final int TEXT_X = 24;
    private static final int TEXT_W = 212;
    private static final int LINE_H = 10;
    private static final int GAP_H = 5;
    private static final int CHAPTER_ROW_H = 26;

    private final GuideMultiblockPreview batteryPreview=new GuideMultiblockPreview(true);
    private final GuideMultiblockPreview quantumPreview=new GuideMultiblockPreview(false);
    private int chapter;
    private int page;
    private int pointerX,pointerY;
    private boolean chapterMenu;
    private int menuSelection;
    
    private record LinkRegion(int x,int y,int w) {}
    private final List<LinkRegion> links = new ArrayList<>();
    private List<Component> hoveredTooltip = List.of();
    private List<List<Sheet>> sheets = List.of();

    private GuideBookScreen(int volume) {
        super(Component.literal(GuideVolumes.ALL.get(volume).label()), RESPONSIVE_WIDTH, HEIGHT);
        volumeIndex=volume;
        CHAPTERS=GuideVolumes.ALL.get(volume).chapters();
    }

    @Override
    public void removed(){
        GuideBookExamples.clearPreview();
        GuideSpellPreview.clear();
        super.removed();
    }

    public static void open() {
        open(0);
    }

    public static void open(int volume) {
        Minecraft.getInstance().setScreen(new GuideBookScreen(volume));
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
        int left = bookLeft();
        int top = layoutTop();
        BookmarkButton bookmark=new BookmarkButton(left+WIDTH-8,top+44,b->{
            chapterMenu=!chapterMenu; volumeMenu=false; menuSelection=chapter;
        });
        bookmark.setTooltip(Tooltip.create(Component.literal("Choose chapter")));
        addRenderableWidget(bookmark);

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
        links.clear();
        if (sheets.isEmpty()) {
            return;
        }
        chapter = Math.max(0, Math.min(chapter, sheets.size() - 1));
        page = Math.max(0, Math.min(page, sheets.get(chapter).size() - 1));
    }

    private void buildSheets() {
        List<List<Sheet>> all=new ArrayList<>();
        for(Chapter c:CHAPTERS){
            List<Leaf> leaves=new ArrayList<>();
            for(Page p:c.pages()){
                List<Row> rows=layoutRows(p);
                List<Row> current=new ArrayList<>();
                Visual visual=p.visual();
                int used=visualHeight(visual)+(visual==Visual.GUIDE_RECIPE?4:0);
                int capacity=TEXT_AREA_H;
                for(Row row:rows){
                    if(row.text()==null&&current.isEmpty())continue;
                    int needed=row.heading()?row.height()*2:row.height();
                    if(used+needed>capacity&&(visual!=Visual.NONE||!current.isEmpty())){
                        trimTrailingGap(current);
                        leaves.add(new Leaf(p,visual,List.copyOf(current)));
                        current.clear();used=0;visual=Visual.NONE;
                        if(row.text()==null)continue;
                    }
                    current.add(row);used+=row.height();
                }
                trimTrailingGap(current);
                if(!current.isEmpty()||visual!=Visual.NONE)leaves.add(new Leaf(p,visual,List.copyOf(current)));
            }
            // Never pair leaves across chapter boundaries: an odd final page has a blank facing page.
            List<Sheet> spreads=new ArrayList<>();
            for(int k=0;k<leaves.size();k+=2)
                spreads.add(new Sheet(leaves.get(k),k+1<leaves.size()?leaves.get(k+1):null));
            all.add(spreads);
        }
        sheets=all;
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
            boolean link = raw.startsWith("@ ");
            if (raw.startsWith("# ")) {
                text = Component.literal(raw.substring(2)).withStyle(ChatFormatting.BOLD);
                color = PURPLE;
                heading = true;
            } else if (raw.startsWith("! ")) {
                text = Component.literal(raw.substring(2));
                color = GOLD;
            } else if(link) {
                text=Component.literal(raw.substring(2)).withStyle(ChatFormatting.UNDERLINE);
                color=PURPLE;
            } else {
                text = styledGuideText(raw.startsWith("`/") ? raw : "• " + raw);
            }
            for (FormattedCharSequence wrapped : font.split(text, TEXT_W)) {
                rows.add(new Row(wrapped, color, LINE_H, heading, link));
            }
            if (!heading) {
                rows.add(new Row(null, 0, GAP_H, false, false));
            }
        }
        return rows;
    }

    // Backtick-delimited commands retain their style even when Minecraft wraps the line.
    private static final net.minecraft.network.chat.Style CODE_STYLE=net.minecraft.network.chat.Style.EMPTY
            .withColor(0xFF51246B).withFont(new net.minecraft.resources.ResourceLocation("minecraft","uniform"));
    private static Component styledGuideText(String raw) {
        net.minecraft.network.chat.MutableComponent out=Component.empty();
        String[] parts=raw.split("`",-1);
        for(int i=0;i<parts.length;i++){
            if(parts[i].isEmpty())continue;
            out.append(i%2==1?Component.literal(parts[i]).withStyle(CODE_STYLE):Component.literal(parts[i]));
        }
        return out;
    }

    private static int visualHeight(Visual visual) {
        return switch (visual) {
            case WAND_COMBINE, WAND_MODIFIER -> 90;
            case WAND_SHAPELESS -> 67;
            case WAND_GRID -> 67;
            case MODIFIER_ITEMS -> 72;
            case SPELLCRAFT_UI -> 135;
            case SPELLCRAFT_RECIPE, SPELLCRAFT_OUTPUTS, SHAPE_MAP -> 94;
            case GRIMOIRE_UI, WAND_UPGRADE_UI, PLAYER_UPGRADE_UI, WARD_CRAFTER_UI, UTILITY_MAP, CREATION_MAP -> 100;
            case RITUAL_MAP -> 108;
            case GUIDE_INDEX, XP_MAP -> 100;
            case MANA_MAP -> 151;
            case GUIDE_RECIPE -> 110;
            case RECIPE -> 90;
            case WARD_CORE_UI -> 154;
            case WARLOCK_VIEW, WARLOCK_HUNT, SCRY_VIEW -> 124;
            case WARD_CRAFTER_RECIPE, ENCHANTING_TABLE_RECIPE -> 90;
            case PREVIEW_SELF, PREVIEW_TARGET, PREVIEW_AREA -> 124;
            case KNOWLEDGE_ITEM, SPELL_PAPER_ITEM -> 64;
            case WIZARD_TRADES -> 108;
            case MANA_SOURCES -> 198;
            case BATTERY_NETWORK, QUANTUM_NETWORK -> 154;
            case WARD_NETWORK -> 76;
            case WARD_SHAPES -> 100;
            case NONE -> 0;
        };
    }

    private List<Sheet> currentSheets() {
        return sheets.isEmpty() ? List.of() : sheets.get(chapter);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if(chapterMenu){
            if(keyCode==GLFW.GLFW_KEY_ESCAPE){chapterMenu=false;volumeMenu=false;return true;}
            if(keyCode==GLFW.GLFW_KEY_UP||keyCode==GLFW.GLFW_KEY_DOWN){
                menuSelection=Math.max(0,Math.min(menuCount()-1,menuSelection+(keyCode==GLFW.GLFW_KEY_UP?-1:1)));
                return true;
            }
            if(keyCode==GLFW.GLFW_KEY_ENTER||keyCode==GLFW.GLFW_KEY_KP_ENTER){chooseMenuEntry(menuSelection);return true;}
            return true;
        }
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
        if(chapterMenu){
            if(button==0){
                int index=chapterAt(designX,designY);
                if(index>=0)chooseMenuEntry(index);
                else {chapterMenu=false;volumeMenu=false;}
            }
            return true;
        }
        if(batteryPreview.click(designX,designY,button)||quantumPreview.click(designX,designY,button))return true;
        if (button == 0) {
            for (LinkRegion link : links) {
                if (designX >= link.x() && designX < link.x()+link.w() && designY >= link.y() && designY < link.y()+LINE_H) {
                    selectVolume(0);
                    for (int i=0;i<CHAPTERS.size();i++) if (CHAPTERS.get(i).title().equals("Wands")) {chapter=i;break;}
                    page=0;
                    List<Sheet> target = sheets.get(chapter);
                    for (int k=0;k<target.size();k++) if((target.get(k).left().page().title().equals("Basic Wand") || (target.get(k).right()!=null && target.get(k).right().page().title().equals("Basic Wand")))) {page=k;break;}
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
        batteryPreview.beginFrame();quantumPreview.beginFrame();
        links.clear();
        renderBackground(graphics);
        int designMouseX = designMouseX(mouseX);
        int designMouseY = designMouseY(mouseY);
        pointerX=designMouseX;pointerY=designMouseY;
        int left = bookLeft();
        int top = layoutTop();
        pushResponsivePose(graphics);
        drawBook(graphics, left, top);
        renderLeftPage(graphics, left + LEFT_PAGE_X, top + CONTENT_Y, designMouseX, designMouseY);
        renderRightPage(graphics, left + RIGHT_PAGE_X, top + CONTENT_Y, designMouseX, designMouseY);
        super.render(graphics, designMouseX, designMouseY, partialTick);
        if(chapterMenu){hoveredTooltip=List.of();renderChapterMenu(graphics,designMouseX,designMouseY);}
        popResponsivePose(graphics);
        if (!hoveredTooltip.isEmpty()) {
            graphics.renderComponentTooltip(font, hoveredTooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX,double mouseY,double delta) {
        if(chapterMenu)return true;
        if(batteryPreview.scroll(designMouse(mouseX),designMouse(mouseY),delta)||quantumPreview.scroll(designMouse(mouseX),designMouse(mouseY),delta))return true;
        return screenMouseScrolled(designMouse(mouseX),designMouse(mouseY),delta);
    }

    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){
        if(button==0&&(batteryPreview.drag(dx/uiScale,dy/uiScale)||quantumPreview.drag(dx/uiScale,dy/uiScale)))return true;
        return super.mouseDragged(mx,my,button,dx,dy);
    }
    @Override public boolean mouseReleased(double mx,double my,int button){
        boolean a=batteryPreview.release(),b=quantumPreview.release();
        return a||b||super.mouseReleased(mx,my,button);
    }

    private void drawBook(GuiGraphics graphics, int left, int top) {
        graphics.fill(left + 2, top + 6, left + WIDTH - 2, top + HEIGHT, 0x88000000);
        ArcaneUi.frame(graphics, left + 8, top + 8, WIDTH - 16, HEIGHT - 16, 0xFFE7C477);
        graphics.fill(left + 12, top + 12, left + WIDTH - 12, top + HEIGHT - 12, coverShade(0.65f));

        drawPage(graphics, left + LEFT_PAGE_X, top + PAGE_Y, true);
        drawPage(graphics, left + RIGHT_PAGE_X, top + PAGE_Y, false);

        graphics.fill(left + WIDTH / 2 - 4, top + 13, left + WIDTH / 2 + 4, top + HEIGHT - 13, coverShade(0.5f));
        graphics.fill(left + WIDTH / 2 - 1, top + 18, left + WIDTH / 2 + 1, top + HEIGHT - 18, 0x665C3560);
        graphics.drawCenteredString(font, GuideVolumes.ALL.get(volumeIndex).label(), left + WIDTH / 2, top + 3, 0xFFE9C8FF);
    }

    private void drawPage(GuiGraphics graphics, int x, int y, boolean leftPage) {
        graphics.fill(x, y, x + PAGE_W, y + PAGE_H, 0xFFE3C992);
        graphics.fill(x + 3, y + 3, x + PAGE_W - 3, y + PAGE_H - 3, 0xFFF1DBA8);
        ArcaneUi.border(graphics, x + 2, y + 2, PAGE_W - 4, PAGE_H - 4, 0xFFB18B56);
        graphics.fill(x + (leftPage ? PAGE_W - 10 : 8), y + 7, x + (leftPage ? PAGE_W - 8 : 10), y + PAGE_H - 7, 0x22A16F3F);
        graphics.fill(x + 9, y + 12, x + PAGE_W - 9, y + 13, 0x449B6B24);
        graphics.fill(x + 9, y + PAGE_H - 13, x + PAGE_W - 9, y + PAGE_H - 12, 0x449B6B24);
    }

    private void renderLeftPage(GuiGraphics graphics,int x,int y,int mx,int my) {
        if(!currentSheets().isEmpty())renderLeaf(graphics,currentSheets().get(page).left(),x,y,mx,my,page*2+1);
    }

    private void renderLeaf(GuiGraphics graphics,Leaf leaf,int x,int y,int mx,int my,int number) {
        if(leaf==null)return;
        drawPageHeader(graphics,leaf.page().title(),leaf.page().summary(),x,y);
        int textY=y+TEXT_TOP;
        if(leaf.visual()==Visual.GUIDE_RECIPE){
            drawRows(graphics,leaf.rows(),0,leaf.rows().size(),x,textY,mx,my);
            int after=textY+leaf.rows().stream().mapToInt(Row::height).sum()+4;
            renderPageVisual(graphics,leaf.visual(),x,after,mx,my);
        }else{
            if(leaf.visual()!=Visual.NONE)textY=renderLeafVisual(graphics,leaf,x,textY,mx,my);
            drawRows(graphics,leaf.rows(),0,leaf.rows().size(),x,textY,mx,my);
        }
        drawPageFooter(graphics,CHAPTERS.get(chapter).title()+" • "+number,x,y);
    }

    private void drawRows(GuiGraphics graphics,List<Row> rows,int from,int to,int x,int y,int mx,int my) {
        for(int k=from;k<to;k++){
            Row row=rows.get(k);
            if(row.text()!=null){
                // Draw a subtle code background only behind the styled command runs.
                final int rowY=y;
                final int[] pen={x+TEXT_X};
                final int[] runStart={-1};
                row.text().accept((index,style,cp)->{
                    boolean code=style.getFont().equals(CODE_STYLE.getFont());
                    if(code&&runStart[0]<0)runStart[0]=pen[0];
                    if(!code&&runStart[0]>=0){
                        graphics.fill(runStart[0]-1,rowY-1,pen[0]+1,rowY+9,0x225B147F);
                        runStart[0]=-1;
                    }
                    pen[0]+=font.width(Component.literal(new String(Character.toChars(cp))).withStyle(style));
                    return true;
                });
                if(runStart[0]>=0)graphics.fill(runStart[0]-1,rowY-1,pen[0]+1,rowY+9,0x225B147F);
                graphics.drawString(font,row.text(),x+TEXT_X,y,row.color(),false);
                if(row.link()){
                    int w=font.width(row.text());
                    links.add(new LinkRegion(x+TEXT_X,y,w));
                    if(mx>=x+TEXT_X&&mx<x+TEXT_X+w&&my>=y&&my<y+LINE_H)
                        hoveredTooltip=List.of(Component.literal("Jump to Wands: Basic Wand"));
                }
            }
            y+=row.height();
        }
    }

    private void renderRightPage(GuiGraphics graphics,int x,int y,int mx,int my) {
        if(!currentSheets().isEmpty())renderLeaf(graphics,currentSheets().get(page).right(),x,y,mx,my,page*2+2);
    }

    private void drawPageHeader(GuiGraphics graphics, String heading, String subheading, int pageX, int pageY) {
        int x = pageX + 18;
        int y = pageY + 8;
        int w = PAGE_W - 36;
        graphics.fill(x, y, x + w, y + 26, HEADER_BG);
        graphics.fill(x, y + 25, x + w, y + 26, 0x66734824);
        graphics.drawString(font, ArcaneUi.fit(font,heading,w-16), x + 8, y + 5, PURPLE, false);
        if (!subheading.isEmpty()) {
            graphics.drawString(font, ArcaneUi.fit(font,subheading,w-16), x + 8, y + 16, GOLD, false);
        }
    }

    private void drawPageFooter(GuiGraphics graphics, String text, int pageX, int pageY) {
        int textX = pageX + (PAGE_W - font.width(text)) / 2;
        int textY = pageY + PAGE_H - 45;
        graphics.drawString(font, text, textX, textY, INK, false);
    }

    private int renderLeafVisual(GuiGraphics graphics,Leaf leaf,int x,int y,int mx,int my){
        if(leaf.visual()==Visual.RECIPE)return renderLiveRecipe(graphics,x,y,leaf.page().recipeId());
        if(leaf.visual()==Visual.WIZARD_TRADES)return renderWizardTrades(graphics,x,y,Integer.parseInt(leaf.page().recipeId()));
        if(leaf.visual()==Visual.MANA_SOURCES)return renderManaSources(graphics,x,y,Integer.parseInt(leaf.page().recipeId()));
        return renderPageVisual(graphics,leaf.visual(),x,y,mx,my);
    }

    private int renderLiveRecipe(GuiGraphics g,int x,int y,String id){
        int sx=centeredContentX(x,176);
        g.blit(new net.minecraft.resources.ResourceLocation("minecraft","textures/gui/container/crafting_table.png"),sx,y,0,0,176,84);
        g.drawString(font,"Crafting",sx+29,y+6,0xFF404040,false);
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null)return y+90;
        var recipe=mc.level.getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation("ourmagic",id)).orElse(null);
        if(recipe==null){
            g.drawString(font,"Recipe unavailable",sx+29,y+36,0xFFAA2222,false);
            return y+90;
        }
        int width=recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped?shaped.getWidth():3;
        var ingredients=recipe.getIngredients();
        for(int k=0;k<ingredients.size()&&k<9;k++){
            var choices=ingredients.get(k).getItems();
            if(choices.length==0)continue;
            ItemStack item=choices[(int)((System.currentTimeMillis()/1500)%choices.length)];
            int px=sx+29+k%width*18,py=y+16+k/width*18;
            g.renderFakeItem(item,px+1,py+1);
            g.renderItemDecorations(font,item,px+1,py+1);
            itemHover(item,px,py,18,18);
        }
        ItemStack output=recipe.getResultItem(mc.level.registryAccess());
        g.renderFakeItem(output,sx+124,y+35);
        g.renderItemDecorations(font,output,sx+124,y+35);
        itemHover(output,sx+123,y+34,18,18);
        return y+90;
    }

    private int renderPageVisual(GuiGraphics graphics, Visual visual, int x, int y, int mouseX, int mouseY) {
        return switch (visual) {
            case WAND_SHAPELESS -> renderWandGrid(graphics, x, y);
            case GUIDE_RECIPE -> renderGuideRecipe(graphics,x,y);
            case WARD_CRAFTER_RECIPE -> renderStationRecipe(graphics,x,y,true);
            case ENCHANTING_TABLE_RECIPE -> renderStationRecipe(graphics,x,y,false);
            case WAND_GRID -> renderWandGrid(graphics, x, y);
            case WAND_COMBINE -> renderWandCombine(graphics, x, y);
            case WAND_MODIFIER -> renderWandModifier(graphics, x, y);
            case MODIFIER_ITEMS -> renderModifierItems(graphics, x, y, mouseX, mouseY);
            case SPELLCRAFT_UI, SPELLCRAFT_RECIPE, SPELLCRAFT_OUTPUTS, SHAPE_MAP,
                    GRIMOIRE_UI, WAND_UPGRADE_UI, PLAYER_UPGRADE_UI, WARD_CRAFTER_UI, RITUAL_MAP, UTILITY_MAP, CREATION_MAP, GUIDE_INDEX, MANA_MAP, XP_MAP ->
                    GuideBookIllustrations.render(graphics, font, visual, x + TEXT_X, y, mouseX, mouseY,
                            tooltip -> hoveredTooltip = tooltip);
            case RECIPE -> y;
            case WARD_CORE_UI, WARLOCK_VIEW, WARLOCK_HUNT, SCRY_VIEW -> GuideBookExamples.render(graphics,font,visual,x+TEXT_X,y,mouseX,mouseY,tip->hoveredTooltip=tip);
            case PREVIEW_SELF, PREVIEW_TARGET, PREVIEW_AREA -> GuideSpellPreview.render(graphics,font,x+TEXT_X,y,visual);
            case KNOWLEDGE_ITEM, SPELL_PAPER_ITEM -> renderLearningItem(graphics,x,y,visual);
            case WIZARD_TRADES, MANA_SOURCES -> y;
            case BATTERY_NETWORK -> batteryPreview.render(graphics,font,x+TEXT_X,y,mouseX,mouseY,uiScale,tip->hoveredTooltip=tip);
            case QUANTUM_NETWORK -> quantumPreview.render(graphics,font,x+TEXT_X,y,mouseX,mouseY,uiScale,tip->hoveredTooltip=tip);
            case WARD_NETWORK -> renderWardNetwork(graphics,x,y);
            case WARD_SHAPES -> renderWardShapes(graphics,x,y);
            case NONE -> y;
        };
    }

    private static final String[][] MANA_SOURCE_LABELS = {
        {"Arcane", "Amethyst Block: 18", "Budding Amethyst: 18", "Crying Obsidian: 14", "Enchanting Table: 14", "Bookshelf: 5", "Chiseled Bookshelf: 5", "Lapis Block: 4"},
        {"Dark", "Sculk / Catalyst / Shrieker: 16", "Soul Sand / Soil: 10", "Wither Rose: 10", "Obsidian: 5", "Crying Obsidian: 5", "Total darkness: 1"},
        {"Fire", "Lava: 16", "Fire / Soul Fire: 10", "Magma Block: 10", "Campfire / Soul Campfire: 5", "Furnace / Blast Furnace: 5"},
        {"Water", "Water: 10", "Ice / Packed / Blue Ice: 8", "Kelp: 5", "Seagrass: 5", "Sea Lantern: 5"},
        {"Earth", "Iron / Copper Ore: 12", "Gold / Diamond Ore: 12", "Deepslate / Bricks: 5", "Tuff: 5", "Stone / Cobblestone: 3", "Granite / Diorite / Andesite: 3"},
        {"Life", "Moss / Flowering Azalea: 8", "Spore Blossom: 8", "Wheat / Carrots: 6", "Potatoes / Beetroots: 6", "Grass Block / Farmland: 4", "Oak / Birch / Spruce Leaves: 4", "Jungle / Acacia / Dark Oak: 4", "Mangrove / Cherry Leaves: 4"},
        {"Storm", "Lightning Rod: 18", "Copper Block: 6", "Exposed Copper: 6", "Weathered Copper: 6", "Oxidized Copper: 6", "Redstone Block / Target: 5"}
    };

    private int renderManaSources(GuiGraphics g,int x,int y,int index) {
        int sx=x+TEXT_X, cardW=106, cardH=97;
        for(int n=0;n<4;n++){
            int type=index*4+n;
            if(type>=MANA_SOURCE_LABELS.length)break;
            String[] data=MANA_SOURCE_LABELS[type];
            int px=sx+(n%2)*cardW, py=y+(n/2)*cardH;
            g.fill(px+1,py+1,px+cardW-1,py+cardH-1,0x22A17C43);
            ArcaneUi.border(g,px+1,py+1,cardW-2,cardH-2,0xFFB18B56);
            g.drawCenteredString(font,data[0]+" Accumulator",px+cardW/2,py+4,INK);
            var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.resources.ResourceLocation("ourmagic",data[0].toLowerCase(java.util.Locale.ROOT)+"_accumulator"));
            if(item!=null)drawGridSlot(g,new ItemStack(item),px+44,py+16);
            // Compact text is scaled to fit the four-panel layout. Hover to read the full list.
            int lineY=py+38;
            for(int k=1;k<data.length;k++){
                g.pose().pushPose();
                g.pose().translate(px+4,lineY,0);
                float scale=Math.min(0.72f,98f/Math.max(1,font.width(data[k])));
                g.pose().scale(scale,scale,1);
                g.drawString(font,data[k],0,0,INK,false);
                g.pose().popPose();
                lineY+=7;
            }
            if(pointerX>=px&&pointerX<px+cardW&&pointerY>=py+35&&pointerY<py+cardH)
                hoveredTooltip=java.util.Arrays.stream(data).map(v->(Component)Component.literal(v)).toList();
        }
        return y+198;
    }

    private int renderWardNetwork(GuiGraphics g,int x,int y){
        int sx=x+TEXT_X;
        var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("ourmagic","ward_stone"));
        if(item==null)return y+76;
        ItemStack stone=new ItemStack(item);
        drawGridSlot(g,stone,sx+24,y+12);
        drawGridSlot(g,stone,sx+88,y+12);
        drawGridSlot(g,stone,sx+106,y+12);
        for(int i=0;i<4;i++)drawGridSlot(g,stone,sx+159+(i%2)*18,y+3+(i/2)*18);
        g.drawCenteredString(font,"1 stone",sx+33,y+43,INK);
        g.drawCenteredString(font,"2 stones",sx+106,y+43,INK);
        g.drawCenteredString(font,"4 stones",sx+177,y+43,INK);
        g.drawCenteredString(font,"4 slots",sx+33,y+55,GOLD);
        g.drawCenteredString(font,"5 slots",sx+106,y+55,GOLD);
        g.drawCenteredString(font,"7 slots",sx+177,y+55,GOLD);
        return y+76;
    }

    private void wardOutlineLine(GuiGraphics g,int x,int y,int x2,int y2,int color){
        int steps=Math.max(Math.abs(x2-x),Math.abs(y2-y));
        for(int i=0;i<=steps;i++){
            int px=x+(x2-x)*i/Math.max(1,steps),py=y+(y2-y)*i/Math.max(1,steps);
            g.fill(px,py,px+1,py+1,color);
        }
    }

    private int renderWardShapes(GuiGraphics g,int x,int y){
        int sx=x+TEXT_X;
        String[] names={"Sphere","Cube","Custom"};
        for(int i=0;i<3;i++){
            int px=sx+i*71,py=y+3,cx=px+35,cy=py+35;
            g.fill(px+1,py,px+69,py+73,0x22A17C43);
            ArcaneUi.border(g,px+1,py,68,73,0xFFB18B56);
            int edge=0xFF684080;
            if(i==0){
                for(int dy=-23;dy<=23;dy++){
                    int dx=(int)Math.sqrt(23*23-dy*dy);
                    g.fill(cx-dx,cy+dy,cx+dx+1,cy+dy+1,0x447D56C1);
                    g.fill(cx-dx,cy+dy,cx-dx+1,cy+dy+1,edge);
                    g.fill(cx+dx,cy+dy,cx+dx+1,cy+dy+1,edge);
                }
                for(int dx=-23;dx<=23;dx++){
                    int dy=(int)(9*Math.sqrt(1-dx*dx/529.0));
                    g.fill(cx+dx,cy-dy,cx+dx+1,cy-dy+1,edge);
                    g.fill(cx+dx,cy+dy,cx+dx+1,cy+dy+1,edge);
                }
            }else if(i==1){
                g.fill(cx-19,cy-13,cx+20,cy+23,0x447D56C1);
                ArcaneUi.border(g,cx-19,cy-13,39,36,edge);
                ArcaneUi.border(g,cx-9,cy-23,39,36,edge);
                for(int dx:new int[]{-19,19})for(int dy:new int[]{-13,22})
                    wardOutlineLine(g,cx+dx,cy+dy,cx+dx+10,cy+dy-10,edge);
            }else{
                int[] xs={cx-24,cx-5,cx+25,cx+18,cx-14};
                int[] ys={cy-9,cy-24,cy-12,cy+22,cy+17};
                for(int row=cy-24;row<=cy+22;row++)for(int col=cx-24;col<=cx+25;col++){
                    boolean inside=false;
                    for(int a=0,b=xs.length-1;a<xs.length;b=a++)
                        if((ys[a]>row)!=(ys[b]>row)&&col<(xs[b]-xs[a])*(row-ys[a])/(double)(ys[b]-ys[a])+xs[a])inside=!inside;
                    if(inside)g.fill(col,row,col+1,row+1,0x447D56C1);
                }
                for(int a=0;a<xs.length;a++){
                    int b=(a+1)%xs.length;
                    wardOutlineLine(g,xs[a],ys[a],xs[b],ys[b],edge);
                    g.fill(xs[a]-2,ys[a]-2,xs[a]+3,ys[a]+3,0xFFD5A94C);
                }
            }
            g.fill(cx-3,cy-3,cx+4,cy+4,0xFF4C286F);
            g.drawCenteredString(font,names[i],cx,py+62,INK);
        }
        g.drawCenteredString(font,"Purple: core  Gold: perimeter stones",sx+TEXT_W/2,y+83,GOLD);
        return y+100;
    }

    private int renderBatteryNetwork(GuiGraphics g,int x,int y){
        int sx=x+TEXT_X;
        var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("ourmagic","magic_battery"));
        if(item==null)return y+72;
        ItemStack battery=new ItemStack(item);
        drawGridSlot(g,battery,sx+19,y+12);
        drawGridSlot(g,battery,sx+88,y+12);
        drawGridSlot(g,battery,sx+106,y+12);
        for(int i=0;i<4;i++)drawGridSlot(g,battery,sx+164+(i%2)*18,y+3+(i/2)*18);
        g.drawCenteredString(font,"1 block",sx+28,y+42,INK);
        g.drawCenteredString(font,"2 blocks",sx+106,y+42,INK);
        g.drawCenteredString(font,"4 blocks",sx+182,y+42,INK);
        g.drawCenteredString(font,"500k",sx+28,y+54,GOLD);
        g.drawCenteredString(font,"1 million",sx+106,y+54,GOLD);
        g.drawCenteredString(font,"2 million",sx+182,y+54,GOLD);
        return y+72;
    }

    private ItemStack knowledgeExample;
    private ItemStack paperExample;
    private final java.util.Map<Integer, List<net.minecraft.world.item.trading.MerchantOffer>> guideTradeExamples = new java.util.HashMap<>();

    private int renderLearningItem(GuiGraphics g,int x,int y,Visual visual) {
        boolean knowledge=visual==Visual.KNOWLEDGE_ITEM;
        if(knowledgeExample==null)knowledgeExample=com.ourmagic.magic.ArcaneKnowledgeBook.create(net.minecraft.util.RandomSource.create(42L),false);
        if(paperExample==null){
            paperExample=new ItemStack(Items.PAPER);
            com.ourmagic.magic.SpellInstance.fixed("arrow@target").writeToItem(paperExample);
        }
        ItemStack example=knowledge?knowledgeExample:paperExample;
        int sx=x+TEXT_X;
        g.fill(sx,y,sx+TEXT_W,y+58,0xFF30243A);
        ArcaneUi.border(g,sx,y,TEXT_W,58,0xFFB18B56);
        drawGridSlot(g,example,sx+10,y+20);
        g.drawString(font,knowledge?"Book of Arcane Knowledge":"Spell Paper",sx+36,y+10,0xFFFFD66B,false);
        g.drawString(font,knowledge?"Example recipe book":"Example: Arrow / Target",sx+36,y+25,0xFFEBD6FF,false);
        g.drawString(font,"Hover the item to inspect it",sx+36,y+40,0xFFD1C2DE,false);
        return y+64;
    }

    private int renderWizardTrades(GuiGraphics g,int x,int y,int level) {
        int sx=x+TEXT_X;
        List<net.minecraft.world.item.trading.MerchantOffer> offers=guideTradeExamples.computeIfAbsent(level,key -> {
            var random=net.minecraft.util.RandomSource.create(100L+key);
            return com.ourmagic.event.WizardTradeEvents.offersForLevel(key).stream()
                    .map(listing -> listing.getOffer(null,random)).filter(java.util.Objects::nonNull).toList();
        });
        g.fill(sx,y,sx+TEXT_W,y+102,0xFF30243A);
        ArcaneUi.border(g,sx,y,TEXT_W,102,0xFFB18B56);
        g.drawCenteredString(font,"Wizard trades - Level "+level,sx+TEXT_W/2,y+7,0xFFFFD66B);
        int row=0;
        for(var offer:offers){
            int ry=y+22+row++*31;
            g.fill(sx+5,ry,sx+TEXT_W-5,ry+28,0xFF4A3B52);
            ItemStack cost=offer.getBaseCostA(), result=offer.getResult();
            drawGridSlot(g,cost,sx+9,ry+5);
            g.drawString(font,Integer.toString(cost.getCount())+" diamonds",sx+31,ry+10,0xFFEBD6FF,false);
            g.drawString(font,">",sx+91,ry+10,0xFFFFD66B,false);
            drawGridSlot(g,result,sx+104,ry+5);
            String name=result.getHoverName().getString();
            var wrapped=font.split(Component.literal(name),78);
            for(int i=0;i<Math.min(2,wrapped.size());i++)g.drawString(font,wrapped.get(i),sx+127,ry+4+i*10,0xFFEBD6FF,false);
        }
        g.drawCenteredString(font,"Base prices - hover items",sx+TEXT_W/2,y+88,0xFFD1C2DE);
        return y+108;
    }

    private int renderStationRecipe(GuiGraphics graphics,int x,int y,boolean ward) {
        int start=centeredContentX(x,176);
        graphics.blit(new net.minecraft.resources.ResourceLocation("minecraft","textures/gui/container/crafting_table.png"),start,y,0,0,176,84);
        graphics.drawString(font,"Crafting",start+29,y+6,0xFF404040,false);
        ItemStack a=new ItemStack(Items.AMETHYST_SHARD),o=new ItemStack(Items.OBSIDIAN),d=new ItemStack(Items.DEEPSLATE_TILES);
        ItemStack[] ingredients=ward?new ItemStack[]{
            a,new ItemStack(ModItems.PULSE_TALISMAN.get()),a,
            o,new ItemStack(ModItems.WARD_STONE.get()),o,
            d,new ItemStack(Items.CRAFTING_TABLE),d
        }:new ItemStack[]{
            ItemStack.EMPTY,new ItemStack(Items.BOOK),ItemStack.EMPTY,
            new ItemStack(Items.DIAMOND),o,new ItemStack(Items.DIAMOND),
            o,o,o
        };
        for(int k=0;k<9;k++){
            int sx=start+29+k%3*18,sy=y+16+k/3*18;
            if(!ingredients[k].isEmpty()){
                graphics.renderFakeItem(ingredients[k],sx+1,sy+1);
                itemHover(ingredients[k],sx,sy,18,18);
            }
        }
        ItemStack output=ward?new ItemStack(ModItems.WARD_CRAFTER.get()):new ItemStack(Items.ENCHANTING_TABLE);
        graphics.renderFakeItem(output,start+124,y+35);
        itemHover(output,start+123,y+34,18,18);
        return y+90;
    }

    private int renderGuideRecipe(GuiGraphics graphics,int x,int y) {
        int start=centeredContentX(x,164);
        graphics.fill(start-8,y,start+172,y+98,0xFF55515B);
        graphics.fill(start-6,y+2,start+170,y+96,0xFFC6C6C6);
        drawCenteredPlain(graphics,"Crafting",start+82,y+8,INK);
        ItemStack[] items={new ItemStack(Items.BOOK),new ItemStack(Items.PAPER),new ItemStack(Items.AMETHYST_SHARD)};
        for(int k=0;k<9;k++)drawGridSlot(graphics,k<3?items[k]:ItemStack.EMPTY,start+6+k%3*19,y+22+k/3*19);
        drawArrow(graphics,start+82,y+46);
        drawGridSlot(graphics,new ItemStack(ModItems.GUIDE_BOOK.get()),start+116,y+41);
        drawCenteredPlain(graphics,"Shapeless",start+82,y+83,INK);
        return y+110;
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

    private void itemHover(ItemStack stack,int x,int y,int w,int h){
        if(pointerX>=x&&pointerX<x+w&&pointerY>=y&&pointerY<y+h)
            hoveredTooltip=stack.getTooltipLines(Minecraft.getInstance().player,net.minecraft.world.item.TooltipFlag.Default.NORMAL);
    }

    private void exampleHover(int x,int y,String... lines){
        if(pointerX>=x&&pointerX<x+18&&pointerY>=y&&pointerY<y+18)
            hoveredTooltip=java.util.Arrays.stream(lines).map(line->(Component)Component.literal(line)).toList();
    }

    private int renderWandCombine(GuiGraphics graphics,int x,int y){
        int start=centeredContentX(x,176);
        // The vanilla anvil texture, cropped to the input/result portion (no inventory).
        graphics.blit(new net.minecraft.resources.ResourceLocation("minecraft","textures/gui/container/anvil.png"),start,y,0,0,176,84);
        graphics.drawString(font,"Repair & Name",start+8,y+6,0xFF404040,false);
        graphics.drawString(font,"Combined Wand",start+63,y+24,0xFFE0E0E0,false);
        ItemStack wand=new ItemStack(ModItems.WAND.get());
        graphics.renderFakeItem(wand,start+27,y+47);
        graphics.renderFakeItem(wand,start+76,y+47);
        graphics.renderFakeItem(wand,start+134,y+47);
        graphics.drawString(font,"Cost: 1 (refunded)",start+55,y+71,0xFF407F20,false);
        exampleHover(start+26,y+46,"Wand 1 (example)","Known spell: Lightning");
        exampleHover(start+75,y+46,"Wand 2 (example)","Known spell: Rain");
        exampleHover(start+133,y+46,"Combined Wand (example)","Known spells: Lightning, Rain","Both spell lists are merged.");
        return y+90;
    }

    private int renderWandModifier(GuiGraphics graphics,int x,int y){
        int start=centeredContentX(x,176);
        // Modifiers are actually a shapeless crafting recipe, not an AnvilUpdateEvent.
        graphics.blit(new net.minecraft.resources.ResourceLocation("minecraft","textures/gui/container/crafting_table.png"),start,y,0,0,176,84);
        graphics.drawString(font,"Crafting",start+29,y+6,0xFF404040,false);
        ItemStack wand=new ItemStack(ModItems.WAND.get());
        graphics.renderFakeItem(wand,start+30,y+17);
        graphics.renderFakeItem(new ItemStack(Items.REDSTONE),start+48,y+17);
        graphics.renderFakeItem(wand,start+124,y+35);
        exampleHover(start+29,y+16,"Wand (example)","Known spell: Lightning","Free modifier slot");
        exampleHover(start+47,y+16,"Redstone Dust","Haste modifier","Cooldown: 0.92x at level I");
        exampleHover(start+123,y+34,"Modified Wand (example)","Known spell: Lightning","Haste I","Cooldown: 0.92x");
        return y+90;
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
            itemHover(stack,x,y,18,18);
            graphics.renderFakeItem(stack, x + 1, y + 1);
            graphics.renderItemDecorations(font, stack, x + 1, y + 1);
        }
    }

    private void drawItemBox(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.fill(x - 2, y - 2, x + 20, y + 20, 0x664B3420);
        graphics.fill(x - 1, y - 1, x + 19, y + 19, 0x33FFFFFF);
        itemHover(stack,x-2,y-2,22,22);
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

    private record Row(FormattedCharSequence text, int color, int height, boolean heading, boolean link) {
    }

    private record Leaf(Page page, Visual visual, List<Row> rows) {}

    private record Sheet(Leaf left, Leaf right) {
    }

    private static final int MENU_W=428, MENU_ROW=24, MENU_HEADER=34;
    private int menuX(){return bookLeft()+(WIDTH-MENU_W)/2;}
    private int menuCount(){return volumeMenu?GuideVolumes.ALL.size():CHAPTERS.size();}
    private int menuRows(){return (menuCount()+1)/2;}
    private int menuH(){return MENU_HEADER+menuRows()*MENU_ROW+12;}
    private int menuY(){return layoutTop()+(HEIGHT-menuH())/2;}
    private int chapterAt(double mx,double my){
        int x=menuX()+10,y=menuY()+MENU_HEADER;
        if(mx<x||mx>=x+MENU_W-20||my<y||my>=y+menuRows()*MENU_ROW)return -1;
        int col=(int)((mx-x)/((MENU_W-20)/2));
        int row=(int)((my-y)/MENU_ROW);
        int index=col*menuRows()+row;
        return index<menuCount()?index:-1;
    }
    private void selectVolume(int index){
        volumeIndex=index;
        CHAPTERS=GuideVolumes.ALL.get(index).chapters();
        chapter=0;page=0;
        buildSheets();
    }
    private void chooseMenuEntry(int index){
        if(volumeMenu)selectVolume(index);
        else {chapter=index;page=0;}
        chapterMenu=false;volumeMenu=false;rebuildButtons();
    }
    private void renderChapterMenu(GuiGraphics g,int mx,int my){
        int x=menuX(),y=menuY(),h=menuH(),colW=(MENU_W-20)/2;
        g.pose().pushPose();
        g.pose().translate(0,0,400);
        g.fill(bookLeft(),layoutTop(),bookLeft()+WIDTH,layoutTop()+HEIGHT,0x880D0715);
        ArcaneUi.frame(g,x,y,MENU_W,h,0xFFE7C477);
        g.drawCenteredString(font,volumeMenu?"Arcane Library":"Choose a chapter",x+MENU_W/2,y+8,0xFFF0D5FF);
        g.drawCenteredString(font,volumeMenu?"Select a volume  •  Esc to close":"Select a chapter  •  Esc to close",x+MENU_W/2,y+21,0xFFBFA7D8);
        int hover=chapterAt(mx,my);
        for(int j=0;j<menuCount();j++){
            int px=x+10+(j/menuRows())*colW,py=y+MENU_HEADER+(j%menuRows())*MENU_ROW;
            boolean selected=j==(volumeMenu?volumeIndex:chapter), highlighted=j==hover||j==menuSelection;
            g.fill(px,py,px+colW-4,py+MENU_ROW-3,selected?coverColor():highlighted?coverShade(0.85f):coverShade(0.55f));
            g.fill(px,py,px+2,py+MENU_ROW-3,selected?0xFFE7C477:coverColor());
            g.drawString(font,ArcaneUi.fit(font,volumeMenu?GuideVolumes.ALL.get(j).label():(j+1)+". "+CHAPTERS.get(j).title(),colW-14),px+7,py+7,selected?0xFFFFD88A:0xFFEBD6FF,false);
        }
        g.pose().popPose();
    }

    private final class BookmarkButton extends Button {
        private BookmarkButton(int x,int y,OnPress onPress){
            super(x,y,36,32,Component.literal("Chapters"),onPress,DEFAULT_NARRATION);
        }
        @Override
        protected void renderWidget(GuiGraphics g,int mx,int my,float partialTick){
            int x=getX(),y=getY();
            int color=chapterMenu||isHoveredOrFocused()?0xFFD5B36D:coverColor();
            g.fill(x,y,x+24,y+32,coverShade(0.65f));
            for(int i=0;i<12;i++){
                g.fill(x+24+i,y+i,x+25+i,y+32-i,coverShade(0.65f));
                if(i<10)g.fill(x+24+i,y+i+2,x+25+i,y+30-i,color);
            }
            g.fill(x+2,y+2,x+24,y+30,color);
            g.fill(x+3,y+3,x+24,y+4,0xFFE7C477);
            for(int i=0;i<3;i++)g.fill(x+8,y+9+i*6,x+22,y+11+i*6,0xFFFFE2A3);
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
            int color = disabled ? 0xFF7B6A59 : isHoveredOrFocused() ? coverColor() : GOLD;
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0x66302020);
            graphics.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + 5, color);
        }
    }
}
