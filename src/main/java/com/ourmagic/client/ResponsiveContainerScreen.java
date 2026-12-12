package com.ourmagic.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Container-screen counterpart to {@link ResponsiveScreen}. The menu and slots remain
 * in their original design coordinate system while the complete interface scales to fit
 * the player's effective Minecraft GUI size.
 */
abstract class ResponsiveContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected float uiScale = 1.0F;

    protected ResponsiveContainerScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        uiScale = ScreenScale.forDesign(minecraft, width, height, imageWidth, imageHeight);
        super.init();
        // AbstractContainerScreen centers against the raw logical screen. Re-center in
        // the larger/smaller virtual design space used by our scaled pose instead.
        leftPos = ScreenScale.left(width, uiScale, imageWidth);
        topPos = ScreenScale.top(height, uiScale, imageHeight);
    }

    protected final int designMouseX(double mouseX) {
        return ScreenScale.mouse(mouseX, uiScale);
    }

    protected final int designMouseY(double mouseY) {
        return ScreenScale.mouse(mouseY, uiScale);
    }

    protected final double designMouse(double coordinate) {
        return ScreenScale.mouseDouble(coordinate, uiScale);
    }

    protected final void pushResponsivePose(GuiGraphics graphics) {
        graphics.pose().pushPose();
        graphics.pose().scale(uiScale, uiScale, 1.0F);
    }

    protected final void popResponsivePose(GuiGraphics graphics) {
        graphics.pose().popPose();
    }

    /** Super event helpers for subclasses that have already converted coordinates. */
    protected final boolean containerMouseClicked(double designX, double designY, int button) {
        return super.mouseClicked(designX, designY, button);
    }

    protected final boolean containerMouseReleased(double designX, double designY, int button) {
        return super.mouseReleased(designX, designY, button);
    }

    protected final boolean containerMouseDragged(double designX, double designY, int button, double designDragX, double designDragY) {
        return super.mouseDragged(designX, designY, button, designDragX, designDragY);
    }

    protected final boolean containerMouseScrolled(double designX, double designY, double delta) {
        return super.mouseScrolled(designX, designY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return super.mouseClicked(designMouse(mouseX), designMouse(mouseY), button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased(designMouse(mouseX), designMouse(mouseY), button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(designMouse(mouseX), designMouse(mouseY), button,
                dragX / uiScale, dragY / uiScale);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return super.mouseScrolled(designMouse(mouseX), designMouse(mouseY), delta);
    }
}
