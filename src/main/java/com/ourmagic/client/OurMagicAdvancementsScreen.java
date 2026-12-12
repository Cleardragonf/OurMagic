package com.ourmagic.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ourmagic.OurMagic;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedReader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OurMagicAdvancementsScreen extends Screen {
    private static final int NODE_SIZE = 26;
    private static final int NODE_HALF = NODE_SIZE / 2;
    private static final int PANEL = 30;
    private static final int COLOR_BG = 0xF00B0812;
    private static final int COLOR_PANEL = 0xCC161020;
    private static final int COLOR_GRID = 0x223C2A4A;
    private static final int COLOR_TEXT = 0xFFEBD6FF;
    private static final int COLOR_MUTED = 0xFF9D8FB1;
    private static final double MIN_ZOOM = 0.025D;
    private static final double MAX_ZOOM = 2.25D;
    private static final double ZOOM_STEP = 1.12D;

    private final ClientAdvancements clientAdvancements;
    private final List<Node> nodes = new ArrayList<>();
    private final Map<ResourceLocation, Node> nodesById = new HashMap<>();
    private Node selected;
    private final Map<ResourceLocation, int[]> positions = new HashMap<>();
    private int ringSpacing = 68;
    private int maxDepth;
    private double panX;
    private double panY;
    private double zoom = 1.0D;
    private boolean dragging;

    public OurMagicAdvancementsScreen(ClientAdvancements clientAdvancements) {
        super(Component.literal("OurMagic Advancements"));
        this.clientAdvancements = clientAdvancements;
    }

    @Override
    protected void init() {
        reloadNodes();
        centerOnRoot();
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Fit Web"), button -> centerOnRoot())
                .bounds(width - 156, 8, 66, 20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Vanilla"), button -> OurMagicAdvancementScreenEvents.openVanilla(clientAdvancements))
                .bounds(width - 86, 8, 72, 20)
                .build());
    }

    private void reloadNodes() {
        nodes.clear();
        nodesById.clear();
        Map<ResourceLocation, BetterDisplay> betterDisplays = loadBetterDisplays();
        Map<Advancement, AdvancementProgress> progress = readProgress(clientAdvancements);

        for (Advancement advancement : clientAdvancements.getAdvancements().getAllAdvancements()) {
            ResourceLocation id = advancement.getId();
            if (!OurMagic.MOD_ID.equals(id.getNamespace()) || !id.getPath().startsWith("spells/") || advancement.getDisplay() == null) {
                continue;
            }

            BetterDisplay display = betterDisplays.getOrDefault(id, BetterDisplay.fromAdvancement(advancement));
            AdvancementProgress advancementProgress = progress.get(advancement);
            Node node = new Node(advancement, display, advancementProgress != null && advancementProgress.isDone(),
                    advancementProgress != null && advancementProgress.hasProgress());
            nodes.add(node);
            nodesById.put(id, node);
        }

        nodes.sort(Comparator.comparingInt((Node node) -> node.display.y()).thenComparingInt(node -> node.display.x()));
        layoutWeb();
        selected = nodes.stream()
                .filter(node -> node.id().getPath().equals("spells/root"))
                .findFirst()
                .orElse(nodes.isEmpty() ? null : nodes.get(0));
    }

    private Map<ResourceLocation, BetterDisplay> loadBetterDisplays() {
        Map<ResourceLocation, BetterDisplay> displays = new HashMap<>();
        Minecraft minecraft = Minecraft.getInstance();
        Map<ResourceLocation, Resource> resources = minecraft.getResourceManager().listResources("advancements",
                id -> OurMagic.MOD_ID.equals(id.getNamespace()) && id.getPath().startsWith("advancements/spells/") && id.getPath().endsWith(".json"));

        for (Map.Entry<ResourceLocation, Resource> entry : resources.entrySet()) {
            try (BufferedReader reader = entry.getValue().openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (!json.has("better_display") || !json.get("better_display").isJsonObject()) {
                    continue;
                }

                String path = entry.getKey().getPath();
                path = path.substring("advancements/".length(), path.length() - ".json".length());
                displays.put(new ResourceLocation(entry.getKey().getNamespace(), path), BetterDisplay.fromJson(json.getAsJsonObject("better_display")));
            } catch (Exception ex) {
                OurMagic.LOGGER.warn("Could not load OurMagic advancement display metadata for {}", entry.getKey(), ex);
            }
        }

        return displays;
    }

    @SuppressWarnings("unchecked")
    private static Map<Advancement, AdvancementProgress> readProgress(ClientAdvancements advancements) {
        for (String fieldName : List.of("progress", "f_104390_")) {
            try {
                Field field = ClientAdvancements.class.getDeclaredField(fieldName);
                field.setAccessible(true);
                return (Map<Advancement, AdvancementProgress>) field.get(advancements);
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return Map.of();
    }

    private void layoutWeb() {
        positions.clear();
        Map<ResourceLocation,List<Node>> children = new HashMap<>();
        List<Node> roots = new ArrayList<>();
        for (Node n : nodes) {
            Advancement parent = n.advancement.getParent();
            if (parent == null || !nodesById.containsKey(parent.getId())) roots.add(n);
            else children.computeIfAbsent(parent.getId(), k -> new ArrayList<>()).add(n);
        }
        Comparator<Node> order = Comparator.comparing(n -> n.id().toString());
        roots.sort(order);
        children.values().forEach(list -> list.sort(order));
        Map<ResourceLocation,Integer> weights = new HashMap<>();
        int leaves = 0;
        for (Node n : roots) leaves += leafWeight(n, children, weights);
        // Use compact, multiple concentric lanes instead of one crowded outer ring.
        ringSpacing = 68;
        maxDepth = 0;
        double angle = -Math.PI/2;
        for (Node n : roots) {
            double span = 2*Math.PI*weights.get(n.id())/Math.max(1,leaves);
            placeBranch(n, roots.size()==1?0:1, angle, angle+span, children, weights);
            angle += span;
        }
    }

    private int leafWeight(Node n, Map<ResourceLocation,List<Node>> children,
                           Map<ResourceLocation,Integer> weights) {
        int count = 0;
        for (Node child : children.getOrDefault(n.id(), List.of()))
            count += leafWeight(child, children, weights);
        count = Math.max(1,count);
        weights.put(n.id(),count);
        return count;
    }

    private void placeBranch(Node n,int depth,double start,double end,
                             Map<ResourceLocation,List<Node>> children,Map<ResourceLocation,Integer> weights) {
        placeAt(n,depth,(start+end)/2);
        List<Node> branches=children.getOrDefault(n.id(),List.of());
        if(branches.isEmpty()) return;
        boolean allLeaves=branches.stream().allMatch(child -> children.getOrDefault(child.id(),List.of()).isEmpty());
        if(allLeaves) {
            // Each branch gets an angular sector. Pack its terminal spells into successive
            // rings with at least 44 world pixels between centers, including sector edges.
            int index=0, ring=depth+1;
            while(index<branches.size()) {
                double radius=ring*ringSpacing;
                double angularGap=2*Math.asin(Math.min(0.99,44.0/(2*radius)));
                int capacity=Math.max(1,(int)Math.floor((end-start)/angularGap));
                int count=Math.min(capacity,branches.size()-index);
                for(int j=0;j<count;j++) {
                    double angle=start+(end-start)*(j+0.5)/count;
                    placeAt(branches.get(index++),ring,angle);
                }
                ring++;
            }
            return;
        }
        double cursor=start;
        for(Node child:branches) {
            double span=(end-start)*weights.get(child.id())/weights.get(n.id());
            placeBranch(child,depth+1,cursor,cursor+span,children,weights);
            cursor+=span;
        }
    }

    private void placeAt(Node n,int ring,double angle) {
        int radius=ring*ringSpacing;
        positions.put(n.id(),new int[]{(int)Math.round(Math.cos(angle)*radius),
                (int)Math.round(Math.sin(angle)*radius)});
        maxDepth=Math.max(maxDepth,ring);
    }

    private int px(Node n) { return positions.getOrDefault(n.id(),new int[]{0,0})[0]; }
    private int py(Node n) { return positions.getOrDefault(n.id(),new int[]{0,0})[1]; }

    private void centerOnRoot() {
        int minX=0,maxX=0,minY=0,maxY=0;
        for(int[] p:positions.values()) {
            minX=Math.min(minX,p[0]); maxX=Math.max(maxX,p[0]);
            minY=Math.min(minY,p[1]); maxY=Math.max(maxY,p[1]);
        }
        int viewTop=PANEL+8, viewBottom=mapBottom()-6;
        zoom=Mth.clamp(Math.min((width-32.0)/(maxX-minX+64),
                (viewBottom-viewTop)/(double)(maxY-minY+64)),MIN_ZOOM,1.0);
        panX=width/2.0-(minX+maxX)*zoom/2;
        panY=(viewTop+viewBottom)/2.0-(minY+maxY)*zoom/2;
    }

    private int mapBottom() {
        int detailHeight=Math.max(62,Math.min(80,height-PANEL-24));
        return Math.max(PANEL+9,height-detailHeight-12);
    }

    private boolean inMap(double x,double y) {
        return x>=0 && x<width && y>=PANEL+1 && y<mapBottom();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(0, 0, width, height, COLOR_BG);


        graphics.enableScissor(0,PANEL+1,width,mapBottom());
        graphics.pose().pushPose();
        graphics.pose().translate(panX, panY, 0);
        graphics.pose().scale((float) zoom, (float) zoom, 1.0F);
        drawWebRings(graphics);
        drawConnections(graphics);
        drawNodes(graphics, inMap(mouseX,mouseY)?screenToWorldX(mouseX):Double.NaN, inMap(mouseX,mouseY)?screenToWorldY(mouseY):Double.NaN);
        graphics.pose().popPose();
        graphics.disableScissor();

        drawHeader(graphics);
        drawDetails(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawWebRings(GuiGraphics g) {
        for(int ring=1;ring<=maxDepth;ring++) {
            int radius=ring*ringSpacing;
            int lastX=radius,lastY=0;
            for(int i=1;i<=96;i++) {
                double angle=i*Math.PI*2/96;
                int x=(int)Math.round(Math.cos(angle)*radius),y=(int)Math.round(Math.sin(angle)*radius);
                drawLine(g,lastX,lastY,x,y,0x403C2A65);
                lastX=x;lastY=y;
            }
        }
    }

    private void drawConnections(GuiGraphics graphics) {
        for (Node node : nodes) {
            Advancement parent = node.advancement.getParent();
            if (parent == null) {
                continue;
            }
            Node parentNode = nodesById.get(parent.getId());
            if (parentNode == null) {
                continue;
            }
            int color = node.done ? node.display.completedLineColor() : node.display.uncompletedLineColor();
            drawLine(graphics, px(parentNode), py(parentNode), px(node), py(node), color);
        }
    }

    private void drawLine(GuiGraphics g,int x1,int y1,int x2,int y2,int color) {
        float dx=x2-x1,dy=y2-y1;
        int length=(int)Math.ceil(Math.hypot(dx,dy));
        if(length==0)return;
        g.pose().pushPose();
        g.pose().translate(x1,y1,0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation((float)Math.atan2(dy,dx)));
        g.fill(0,-1,length,1,color);
        g.pose().popPose();
    }

    private void drawNodes(GuiGraphics graphics, double mouseWorldX, double mouseWorldY) {
        Node hovered = nodeAt(mouseWorldX, mouseWorldY);
        for (Node node : nodes) {
            boolean isSelected = node == selected;
            boolean isHovered = node == hovered;
            int x = px(node) - NODE_HALF;
            int y = py(node) - NODE_HALF;
            int frame = node.done ? node.display.completedIconColor() : node.display.uncompletedIconColor();
            int fill = node.done ? 0xEE241A2D : node.started ? 0xDD181625 : 0xCC0E0D14;

            boolean overview = zoom < 0.72 && !isSelected && !isHovered;
            if(overview) {
                int r=6;
                graphics.fill(px(node)-r,py(node)-r,px(node)+r,py(node)+r,frame);
                graphics.fill(px(node)-r+2,py(node)-r+2,px(node)+r-2,py(node)+r-2,
                        node.done?0xFFC66CFF:0xFF352344);
                continue;
            }
            graphics.fill(x - 2, y - 2, x + NODE_SIZE + 2, y + NODE_SIZE + 2, isSelected ? 0xFFFFD86A : isHovered ? 0xFFFFFFFF : 0xAA000000);
            ArcaneUi.frame(graphics,x,y,NODE_SIZE,NODE_SIZE,frame);
            drawBorder(graphics, x, y, NODE_SIZE, NODE_SIZE, frame);
            ItemStack icon = node.advancement.getDisplay().getIcon();
            graphics.renderItem(icon, x + 5, y + 5);
            if (zoom >= 1.1 || isSelected || isHovered) {
                String label = ArcaneUi.fit(font,node.advancement.getDisplay().getTitle().getString(),90);
                graphics.drawCenteredString(font,label,px(node),y+NODE_SIZE+4,
                        node.done ? node.display.completedTitleColor() : node.display.uncompletedTitleColor());
            }
        }
    }

    private void drawHeader(GuiGraphics graphics) {
        ArcaneUi.frame(graphics, 0, 0, width, PANEL, 0xFFB77BFF);
        graphics.drawString(font, "OurMagic Advancements", 12, 11, COLOR_TEXT, false);
        String zoomText = String.format("Zoom %.0f%%", zoom * 100.0D);
        if (width >= 640) {
            graphics.drawString(font, "Drag to pan | Scroll to zoom", 154, 11, COLOR_MUTED, false);
            graphics.drawString(font, zoomText, Math.max(12, width - 230), 11, COLOR_MUTED, false);
        } else if (width >= 460) {
            graphics.drawString(font, zoomText, Math.max(12, width - 230), 11, COLOR_MUTED, false);
        }
    }

    private void drawDetails(GuiGraphics graphics) {
        int panelWidth = Math.max(140, Math.min(320, width - 24));
        int panelHeight = Math.max(62, Math.min(80, height - PANEL - 24));
        int x = 12;
        int y = Math.max(PANEL + 8, height - panelHeight - 12);
        ArcaneUi.frame(graphics, x, y, panelWidth, panelHeight, 0xFFB77BFF);
        drawBorder(graphics, x, y, panelWidth, panelHeight, 0xFF6F4A96);
        if (selected == null) {
            graphics.drawString(font, "No OurMagic advancements loaded.", x + 12, y + 12, COLOR_TEXT, false);
            return;
        }

        graphics.renderItem(selected.advancement.getDisplay().getIcon(), x + 12, y + 12);
        graphics.drawString(font, selected.advancement.getDisplay().getTitle(), x + 36, y + 12,
                selected.done ? selected.display.completedTitleColor() : selected.display.uncompletedTitleColor(), false);
        graphics.drawString(font, selected.done ? "Complete" : selected.started ? "In progress" : "Locked", x + 36, y + 25,
                selected.done ? 0xFF79FF8B : selected.started ? 0xFFFFD86A : COLOR_MUTED, false);
        if (panelHeight >= 72) {
            graphics.drawWordWrap(font, selected.advancement.getDisplay().getDescription(), x + 12, y + 44, panelWidth - 24, COLOR_TEXT);
        }
    }

    private Node nodeAt(double worldX, double worldY) {
        for (Node node : nodes) {
            int x = px(node) - NODE_HALF;
            int y = py(node) - NODE_HALF;
            if (worldX >= x - 2 && worldX < x + NODE_SIZE + 2 && worldY >= y - 2 && worldY < y + NODE_SIZE + 2) {
                return node;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (!inMap(mouseX,mouseY)) return false;
        Node clicked = nodeAt(screenToWorldX(mouseX), screenToWorldY(mouseY));
        if (clicked != null) {
            selected = clicked;
            return true;
        }
        if (button == 0) {
            dragging = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            panX += dragX;
            panY += dragY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (super.mouseScrolled(mouseX, mouseY, delta)) {
            return true;
        }

        if (!inMap(mouseX,mouseY)) return false;
        double oldZoom = zoom;
        double direction = Math.signum(delta);
        if (direction == 0.0D) {
            return false;
        }

        double worldX = screenToWorldX(mouseX);
        double worldY = screenToWorldY(mouseY);
        zoom = Mth.clamp(direction > 0.0D ? zoom * ZOOM_STEP : zoom / ZOOM_STEP, MIN_ZOOM, MAX_ZOOM);
        if (zoom == oldZoom) {
            return true;
        }

        panX = mouseX - worldX * zoom;
        panY = mouseY - worldY * zoom;
        return true;
    }

    private double screenToWorldX(double screenX) {
        return (screenX - panX) / zoom;
    }

    private double screenToWorldY(double screenY) {
        return (screenY - panY) / zoom;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void drawBorder(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    private static int color(JsonObject json, String key, int fallback) {
        if (!json.has(key)) {
            return fallback;
        }
        String value = json.get(key).getAsString().replace("#", "");
        try {
            return 0xFF000000 | Integer.parseInt(value, 16);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private record Node(Advancement advancement, BetterDisplay display, boolean done, boolean started) {
        ResourceLocation id() {
            return advancement.getId();
        }
    }

    private record BetterDisplay(
            int x,
            int y,
            int completedIconColor,
            int uncompletedIconColor,
            int completedTitleColor,
            int uncompletedTitleColor,
            int completedLineColor,
            int uncompletedLineColor
    ) {
        static BetterDisplay fromJson(JsonObject json) {
            return new BetterDisplay(
                    json.has("pos_x") ? json.get("pos_x").getAsInt() : 0,
                    json.has("pos_y") ? json.get("pos_y").getAsInt() : 0,
                    color(json, "completed_icon_color", 0xFFFFD86A),
                    color(json, "uncompleted_icon_color", 0xFF67517A),
                    color(json, "completed_title_color", 0xFFFFFFFF),
                    color(json, "uncompleted_title_color", 0xFFB9A6D6),
                    color(json, "completed_line_color", 0xFFC66CFF),
                    color(json, "uncompleted_line_color", 0xFF5B4566)
            );
        }

        static BetterDisplay fromAdvancement(Advancement advancement) {
            int x = advancement.getDisplay() == null ? 0 : Math.round(advancement.getDisplay().getX() * 32.0F);
            int y = advancement.getDisplay() == null ? 0 : Math.round(advancement.getDisplay().getY() * 27.0F);
            return new BetterDisplay(x, y, 0xFFFFD86A, 0xFF67517A, 0xFFFFFFFF, 0xFFB9A6D6, 0xFFC66CFF, 0xFF5B4566);
        }
    }
}
