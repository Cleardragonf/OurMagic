package com.ourmagic.client;

import com.ourmagic.network.ModNetwork;
import com.ourmagic.network.TeleportPortalDataPacket;
import com.ourmagic.network.TeleportPortalUpdatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;

public class TeleportPortalScreen extends ResponsiveScreen {
    private static final int PANEL_W = 360;
    private static final int PANEL_H = 252;
    private static final int ROW_H = 22;
    private static final int LIST_ROWS = 6;

    private final BlockPos source;
    private final String initialName;
    private final List<TeleportPortalDataPacket.Entry> entries;
    private EditBox nameBox;
    private Optional<BlockPos> selectedTarget;
    private int scrollOffset;

    public TeleportPortalScreen(TeleportPortalDataPacket packet) {
        super(Component.literal("Teleportation Portal"), PANEL_W, PANEL_H);
        this.source = packet.source();
        this.initialName = packet.name();
        this.entries = packet.entries();
        this.selectedTarget = packet.target();
    }

    public static void open(TeleportPortalDataPacket packet) {
        Minecraft.getInstance().setScreen(new TeleportPortalScreen(packet));
    }

    @Override
    protected void init() {
        super.init();
        int left = layoutLeft();
        int top = layoutTop();
        nameBox = new EditBox(font, left + 18, top + 38, PANEL_W - 36, 20, Component.literal("Portal name"));
        nameBox.setMaxLength(40);
        nameBox.setValue(initialName);
        addRenderableWidget(nameBox);
        setInitialFocus(nameBox);

        addRenderableWidget(ArcaneButton.arcane(Component.literal("Save"), button -> save())
                .bounds(left + PANEL_W - 176, top + PANEL_H - 32, 76, 20)
                .build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Clear"), button -> selectedTarget = Optional.empty())
                .bounds(left + PANEL_W - 94, top + PANEL_H - 32, 76, 20)
                .build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Close"), button -> onClose())
                .bounds(left + 18, top + PANEL_H - 32, 76, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int designMouseX = designMouseX(mouseX);
        int designMouseY = designMouseY(mouseY);
        int left = layoutLeft();
        int top = layoutTop();

        pushResponsivePose(graphics);
        ArcaneUi.frame(graphics, left, top, PANEL_W, PANEL_H, 0xFFB77BFF);

        graphics.hLine(left + 12, left + PANEL_W - 12, top + 24, 0xFF55E8FF);
        graphics.drawCenteredString(font, "Teleportation Portal", left + PANEL_W / 2, top + 12, 0xFFEBD6FF);
        graphics.drawString(font, "Name", left + 18, top + 28, 0xFFBFA7D8, false);

        super.render(graphics, designMouseX, designMouseY, partialTick);
        renderPortalList(graphics, left, top, designMouseX, designMouseY);
        popResponsivePose(graphics);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double designX = designMouse(mouseX);
        double designY = designMouse(mouseY);
        int left = layoutLeft();
        int top = layoutTop();
        int listX = left + 18;
        int listY = top + 72;
        int listW = PANEL_W - 36;
        if (designX >= listX && designX < listX + listW && designY >= listY && designY < listY + LIST_ROWS * ROW_H) {
            int index = scrollOffset + (((int) designY - listY) / ROW_H);
            if (index >= 0 && index < entries.size()) {
                selectedTarget = Optional.of(entries.get(index).pos());
                return true;
            }
        }
        return screenMouseClicked(designX, designY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int max = Math.max(0, entries.size() - LIST_ROWS);
        scrollOffset = Math.max(0, Math.min(max, scrollOffset - (int) Math.signum(delta)));
        return true;
    }

    private void renderPortalList(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        int listX = left + 18;
        int listY = top + 72;
        int listW = PANEL_W - 36;
        graphics.drawString(font, "Destination", listX, top + 60, 0xFFBFA7D8, false);
        graphics.fill(listX - 2, listY - 2, listX + listW + 2, listY + LIST_ROWS * ROW_H + 2, 0xAA05030A);
        ArcaneUi.border(graphics, listX - 2, listY - 2, listW + 4, LIST_ROWS * ROW_H + 4, 0xFF594175);

        if (entries.isEmpty()) {
            graphics.drawString(font, "No other loaded portals", listX + 8, listY + 8, 0xFFFF7777, false);
            return;
        }

        for (int row = 0; row < LIST_ROWS; row++) {
            int index = scrollOffset + row;
            if (index >= entries.size()) {
                break;
            }
            TeleportPortalDataPacket.Entry entry = entries.get(index);
            int y = listY + row * ROW_H;
            boolean selected = selectedTarget.isPresent() && selectedTarget.get().equals(entry.pos());
            boolean hovered = mouseX >= listX && mouseX < listX + listW && mouseY >= y && mouseY < y + ROW_H;
            if (selected || hovered) {
                graphics.fill(listX, y, listX + listW, y + ROW_H - 1, selected ? 0x8844BFE8 : 0x553A2358);
            }
            graphics.drawString(font, compact(entry.name(), 32), listX + 6, y + 3,
                    selected ? 0xFF55E8FF : 0xFFEBD6FF, false);
            graphics.drawString(font, entry.pos().toShortString(), listX + 6, y + 13, 0xFF8F7BA8, false);
        }
    }

    private void save() {
        ModNetwork.CHANNEL.sendToServer(new TeleportPortalUpdatePacket(source, nameBox.getValue(), selectedTarget));
    }

    private static String compact(String value, int max) {
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, Math.max(0, max - 3)) + "...";
    }
}
