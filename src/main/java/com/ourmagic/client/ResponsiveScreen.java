package com.ourmagic.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base for fixed-design OurMagic screens that should keep a consistent physical size
 * across Minecraft GUI scales. Coordinates used by subclasses stay in design space;
 * rendering and pointer input are translated at the screen boundary.
 */
abstract class ResponsiveScreen extends Screen {
    private final int designWidth;
    private final int designHeight;
    protected float uiScale = 1.0F;

    protected ResponsiveScreen(Component title, int designWidth, int designHeight) {
        super(title);
        this.designWidth = designWidth;
        this.designHeight = designHeight;
    }

    @Override
    protected void init() {
        recalculateUiScale();
    }

    protected final void recalculateUiScale() {
        uiScale = ScreenScale.forDesign(minecraft, width, height, designWidth, designHeight);
    }

    protected final int designWidth() {
        return designWidth;
    }

    protected final int designHeight() {
        return designHeight;
    }

    protected final int layoutLeft() {
        return ScreenScale.left(width, uiScale, designWidth);
    }

    protected final int layoutTop() {
        return ScreenScale.top(height, uiScale, designHeight);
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

    /** Call from subclasses that already converted raw pointer coordinates to design space. */
    protected final boolean screenMouseClicked(double designX, double designY, int button) {
        return super.mouseClicked(designX, designY, button);
    }

    protected final boolean screenMouseReleased(double designX, double designY, int button) {
        return super.mouseReleased(designX, designY, button);
    }

    protected final boolean screenMouseDragged(double designX, double designY, int button, double designDragX, double designDragY) {
        return super.mouseDragged(designX, designY, button, designDragX, designDragY);
    }

    protected final boolean screenMouseScrolled(double designX, double designY, double delta) {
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
