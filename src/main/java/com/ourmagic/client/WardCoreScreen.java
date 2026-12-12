package com.ourmagic.client;

import com.ourmagic.network.ModNetwork;
import com.ourmagic.network.WardCoreControlPacket;
import com.ourmagic.network.WardCoreDataPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class WardCoreScreen extends ResponsiveScreen {
    private static final int PANEL_W = 470;
    private static final int PANEL_H = 318;
    private static final int MODULE_ROWS = 5;
    private WardCoreDataPacket data;
    private final List<Button> moduleButtons = new ArrayList<>();
    private int moduleScroll;
    private int left;
    private int top;

    private WardCoreScreen(WardCoreDataPacket data) {
        super(Component.literal("Ward Core"), PANEL_W, PANEL_H);
        this.data = data;
    }

    public static void accept(WardCoreDataPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof WardCoreScreen screen && screen.data.anchor().equals(packet.anchor())) {
            screen.data = packet;
            screen.moduleScroll = Math.min(screen.moduleScroll, Math.max(0, packet.modules().size() - MODULE_ROWS));
            screen.rebuildWidgets();
            return;
        }
        minecraft.setScreen(new WardCoreScreen(packet));
    }

    @Override
    protected void init() {
        super.init();
        left = layoutLeft();
        top = layoutTop();
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        clearWidgets();
        moduleButtons.clear();
        left = layoutLeft();
        top = layoutTop();

        addRenderableWidget(Button.builder(Component.literal("Shape: " + titleCase(data.shape())), button -> send(WardCoreControlPacket.Action.CYCLE_SHAPE, -1))
                .bounds(left + 18, top + 54, 118, 20).build());
        addRenderableWidget(Button.builder(Component.literal("-"), button -> send(WardCoreControlPacket.Action.RADIUS_DOWN, -1))
                .bounds(left + 146, top + 54, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Radius " + data.radius() + "/" + data.maxRadius()), button -> {})
                .bounds(left + 174, top + 54, 92, 20).build()).active = false;
        addRenderableWidget(Button.builder(Component.literal("+"), button -> send(WardCoreControlPacket.Action.RADIUS_UP, -1))
                .bounds(left + 270, top + 54, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Outline"), button -> send(WardCoreControlPacket.Action.OUTLINE, -1))
                .bounds(left + 378, top + 54, 74, 20).build());

        for (int row = 0; row < MODULE_ROWS; row++) {
            int visibleIndex = moduleScroll + row;
            if (visibleIndex >= data.modules().size()) {
                continue;
            }
            WardCoreDataPacket.ModuleEntry module = data.modules().get(visibleIndex);
            int y = top + 164 + row * 22;
            Button levelDown = addRenderableWidget(Button.builder(Component.literal("-"),
                            button -> send(hasShiftDown() ? WardCoreControlPacket.Action.LEVEL_DOWN_10 : WardCoreControlPacket.Action.LEVEL_DOWN, module.index()))
                    .bounds(left + 300, y, 20, 18).build());
            levelDown.active = module.level() > 1;
            Button levelLabel = addRenderableWidget(Button.builder(Component.literal("Lv." + module.level()), button -> {})
                    .bounds(left + 324, y, 42, 18).build());
            levelLabel.active = false;
            Button levelUp = addRenderableWidget(Button.builder(Component.literal("+"),
                            button -> send(hasShiftDown() ? WardCoreControlPacket.Action.LEVEL_UP_10 : WardCoreControlPacket.Action.LEVEL_UP, module.index()))
                    .bounds(left + 370, y, 20, 18).build());
            levelUp.active = module.level() < module.maxLevel();
            Button toggle = addRenderableWidget(Button.builder(Component.literal(module.enabled() ? "ON" : "OFF"),
                            button -> send(WardCoreControlPacket.Action.TOGGLE_MODULE, module.index()))
                    .bounds(left + 394, y, 38, 18).build());
            toggle.setMessage(Component.literal(module.enabled() ? "ON" : "OFF")
                    .withStyle(module.enabled() ? ChatFormatting.GREEN : ChatFormatting.RED));
            moduleButtons.add(levelDown);
            moduleButtons.add(levelLabel);
            moduleButtons.add(levelUp);
            moduleButtons.add(toggle);
            moduleButtons.add(addRenderableWidget(Button.builder(Component.literal("X"),
                            button -> send(WardCoreControlPacket.Action.REMOVE_MODULE, module.index()))
                    .bounds(left + 436, y, 20, 18).build()));
        }

        addRenderableWidget(Button.builder(Component.literal("Refresh"), button -> send(WardCoreControlPacket.Action.REFRESH, -1))
                .bounds(left + 18, top + PANEL_H - 28, 70, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
                .bounds(left + PANEL_W - 88, top + PANEL_H - 28, 70, 18).build());
    }

    private void send(WardCoreControlPacket.Action action, int moduleIndex) {
        ModNetwork.CHANNEL.sendToServer(new WardCoreControlPacket(data.anchor(), action, moduleIndex));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int designMouseX = designMouseX(mouseX);
        int designMouseY = designMouseY(mouseY);
        pushResponsivePose(graphics);
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF0100819);
        border(graphics, left, top, PANEL_W, PANEL_H, 0xFF55E8FF);

        graphics.drawCenteredString(font, "WARD CORE", left + PANEL_W / 2, top + 12, 0xFFEBD6FF);
        graphics.drawCenteredString(font, data.anchor().toShortString(), left + PANEL_W / 2, top + 26, 0xFFBFA7D8);

        int statusColor = data.valid() ? 0xFF80FFAA : 0xFFFF7777;
        String status = data.valid() ? data.spaces() + " protected blocks" : "Territory incomplete";
        graphics.drawString(font, status, left + 18, top + 82, statusColor, false);
        graphics.drawString(font, data.stoneCount() + " Ward Stone" + (data.stoneCount() == 1 ? "" : "s") + "  •  "
                + data.modules().size() + "/" + data.slots() + " modules  •  " + data.perimeterCount() + " perimeter links",
                left + 18, top + 95, 0xFFBFA7D8, false);

        int energyY = top + 110;
        int energyWidth = 82;
        for (int i = 0; i < data.energy().size(); i++) {
            WardCoreDataPacket.EnergyEntry entry = data.energy().get(i);
            int x = left + 18 + (i % 4) * 90;
            int y = energyY + (i / 4) * 22;
            graphics.drawString(font, entry.name(), x, y, 0xFFBFA7D8, false);
            int barY = y + 10;
            graphics.fill(x, barY, x + energyWidth, barY + 5, 0xFF281832);
            int fill = entry.capacity() <= 0 ? 0 : (int) Math.round(energyWidth * Math.min(1.0D, entry.stored() / (double) entry.capacity()));
            graphics.fill(x, barY, x + fill, barY + 5, 0xFF55E8FF);
        }

        graphics.drawString(font, "Installed Ward Modules", left + 18, top + 148, 0xFFFFD66B, false);
        graphics.drawString(font, "Hover ward name for mana requirements", left + 250, top + 148, 0xFF7D7087, false);

        WardCoreDataPacket.ModuleEntry hoveredModule = null;
        if (data.modules().isEmpty()) {
            graphics.drawString(font, "No modules installed. Hold a Ward Diagram and right-click this core.", left + 18, top + 168, 0xFFBFA7D8, false);
        } else {
            for (int row = 0; row < MODULE_ROWS; row++) {
                int visibleIndex = moduleScroll + row;
                if (visibleIndex >= data.modules().size()) {
                    break;
                }
                WardCoreDataPacket.ModuleEntry module = data.modules().get(visibleIndex);
                int y = top + 166 + row * 22;
                int color = module.enabled() ? 0xFFEBD6FF : 0xFF7D7087;
                String displayName = compact(module.name(), 28);
                graphics.drawString(font, displayName, left + 18, y, color, false);
                graphics.drawString(font, compact(module.category(), 18), left + 190, y, 0xFFBFA7D8, false);

                int nameWidth = font.width(displayName);
                boolean nameHovered = designMouseX >= left + 18 && designMouseX <= left + 18 + nameWidth
                        && designMouseY >= y - 2 && designMouseY <= y + font.lineHeight + 2;
                if (nameHovered) {
                    hoveredModule = module;
                }
            }
        }

        if ("CUSTOM".equalsIgnoreCase(data.shape())) {
            graphics.drawString(font, "Custom: Ward Tuner links perimeter stones; radius controls vertical height.", left + 18, top + PANEL_H - 44,
                    data.valid() ? 0xFFBFA7D8 : 0xFFFFAA66, false);
        } else {
            graphics.drawString(font, "Perimeter stones are optional. Use Custom only when you want a shaped territory.", left + 18, top + PANEL_H - 44,
                    0xFFBFA7D8, false);
        }

        super.render(graphics, designMouseX, designMouseY, partialTick);

        if (hoveredModule != null) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal(hoveredModule.name()).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal(hoveredModule.category()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.empty());
            tooltip.add(Component.literal("Mana Requirements").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("Passive: " + hoveredModule.passiveCost()).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.literal("Activation: " + hoveredModule.activeCost()).withStyle(ChatFormatting.YELLOW));
            graphics.renderComponentTooltip(font, tooltip, designMouseX, designMouseY);
        }

        popResponsivePose(graphics);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (data.modules().size() > MODULE_ROWS) {
            moduleScroll = Math.max(0, Math.min(data.modules().size() - MODULE_ROWS, moduleScroll - (int) Math.signum(delta)));
            rebuildWidgets();
            return true;
        }
        return screenMouseScrolled(designMouse(mouseX), designMouse(mouseY), delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String titleCase(String value) {
        if (value == null || value.isEmpty()) return "Unknown";
        String lower = value.toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static String compact(String value, int max) {
        return value.length() <= max ? value : value.substring(0, Math.max(1, max - 3)) + "...";
    }

    private static void border(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }
}
