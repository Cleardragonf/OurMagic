package com.ourmagic.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.ourmagic.OurMagic;
import com.ourmagic.magic.Spell;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.network.ModNetwork;
import com.ourmagic.network.WandSelectSpellPacket;
import com.ourmagic.registry.ModItems;
import com.ourmagic.wand.WandData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.List;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WandHudOverlay {
    private static final int WIDTH = 144;
    private static final int BAR_HEIGHT = 7;
    private static final int PADDING = 5;
    private static final int SPELL_COLUMNS = 3;
    private static final int VISIBLE_ROWS = 4;
    private static final int ASSIGNED_SLOTS = 6;
    private static final int SLOT = 18;
    private static final int GAP = 2;
    private static final int HUD_X = 8;
    private static final int SCROLLBAR_W = 4;
    private static int spellScrollOffset;
    private static int selectedForAssignment = -1;
    private static boolean draggingSpellList;
    private static boolean draggingSpellScrollbar;
    private static double dragStartY;
    private static int dragStartOffset;

    private WandHudOverlay() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("wand_hud", WandHudOverlay::render);
    }

    private static void render(net.minecraftforge.client.gui.overlay.ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.options.hideGui || ClientScryData.active()) {
            return;
        }

        ActiveWand active = activeWand(minecraft);
        if (active.stack().isEmpty()) {
            return;
        }

        WandData data = WandData.read(active.stack());
        int spellCost = data.activeManaCost();

        float scale = hudScale(minecraft, screenWidth, screenHeight);
        int virtualScreenWidth = virtualSize(screenWidth, scale);
        int virtualScreenHeight = virtualSize(screenHeight, scale);
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);

        renderManaOrb(graphics, minecraft, data, spellCost, virtualScreenWidth, virtualScreenHeight);

        if (shiftDown(minecraft)) {
            renderSpellList(graphics, minecraft, data, virtualScreenWidth, virtualScreenHeight);
        }
        renderAssignedBar(graphics, minecraft, data, virtualScreenWidth, virtualScreenHeight);
        renderHoverTooltip(graphics, minecraft, data, virtualScreenWidth, virtualScreenHeight);
        ClientFocusMode.render(graphics, minecraft, virtualScreenWidth, virtualScreenHeight);
        ClientChantMode.render(graphics, minecraft, virtualScreenWidth, virtualScreenHeight);
        graphics.pose().popPose();

        renderHotbarCooldowns(graphics, minecraft, screenWidth, screenHeight);
    }

    // Cosmetic animation only: never used to determine whether a spell can be cast.
    private static double displayedMana = -1, orbVelocity, orbTilt, tiltVelocity;
    private static float lastOrbYaw;
    private static int lastOrbMana = -1;
    private static long lastOrbFrame;
    private static Object orbPlayer;

    private static void renderManaOrb(GuiGraphics g, Minecraft mc, WandData data,
                                      int spellCost, int screenWidth, int screenHeight) {
        int mana = ClientManaData.mana(), maxMana = ClientManaData.maxMana();
        boolean affordable = mana >= spellCost;
        int gapLeft = assignedBarX() + ASSIGNED_SLOTS * (SLOT + GAP) - GAP + 5;
        int hotbarLeft = screenWidth / 2 - Math.round(91 / hudScale(mc,
                mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
        int gap = hotbarLeft - gapLeft;
        int radius = 23, inner = 19;
        int cx = gap >= 66 ? gapLeft + gap / 2 : screenWidth / 2;
        int cy = gap >= 66 ? screenHeight - 36 : screenHeight - 76;
        double target = maxMana <= 0 ? 0 : Math.max(0, Math.min(1, mana / (double) maxMana));
        long now = System.nanoTime();
        double elapsed = (now - lastOrbFrame) / 1e9;
        float yaw = mc.player.getYRot();
        if (orbPlayer != mc.player || displayedMana < 0 || elapsed > 0.5 || elapsed < 0) {
            displayedMana = target;
            orbVelocity = orbTilt = tiltVelocity = 0;
            lastOrbYaw = yaw;
            lastOrbMana = mana;
            orbPlayer = mc.player;
        }
        double dt = Math.max(0, Math.min(0.05, elapsed));
        lastOrbFrame = now;
        double turn = net.minecraft.util.Mth.wrapDegrees(yaw - lastOrbYaw);
        lastOrbYaw = yaw;
        tiltVelocity += Math.max(-1.5, Math.min(1.5, turn * 0.045));
        if (mana < lastOrbMana) tiltVelocity += 2.0;
        lastOrbMana = mana;
        // Integrate in small steps so the spring behaves consistently at different FPS.
        int steps = Math.max(1, (int) Math.ceil(dt / 0.008));
        double step = dt / steps;
        for (int i = 0; i < steps; i++) {
            orbVelocity += ((target - displayedMana) * 90 - orbVelocity * 16) * step;
            displayedMana = Math.max(0, Math.min(1, displayedMana + orbVelocity * step));
            tiltVelocity += (-orbTilt * 35 - tiltVelocity * 5) * step;
            orbTilt = Math.max(-0.45, Math.min(0.45, orbTilt + tiltVelocity * step));
        }
        double phase = (now % 12000000000L) / 1e9 * Math.PI / 6;
        double edgeFade = Math.min(1, Math.min(displayedMana, 1 - displayedMana) * 8);
        double surface = inner - 2 * inner * displayedMana;
        // Layered, faceted amethyst bezel, shaded glass and clipped granular mana.
        for (int dy = -radius - 3; dy <= radius + 3; dy++) {
            for (int dx = -radius - 3; dx <= radius + 3; dx++) {
                double distance = Math.sqrt(dx * dx + dy * dy);
                if (distance > radius + 3) continue;
                int color;
                if (distance > radius + 1) {
                    color = 0x301D0A36;
                } else if (distance > radius - 1) {
                    color = affordable ? 0xFF291437 : 0xFF572133;
                } else if (distance > inner) {
                    double angle = Math.atan2(dy, dx);
                    double facet = 0.5 + 0.5 * Math.cos(angle * 12);
                    color = orbMix(affordable ? 0xFF60319B : 0xFF9C354D,
                            affordable ? 0xFFE3B7FF : 0xFFFFACAE,
                            facet * (dy < 0 ? 0.95 : 0.48));
                } else {
                    double wave = surface + edgeFade * (orbTilt * dx
                            + 1.15 * Math.sin(dx * 0.23 + phase * 4));
                    boolean filled = displayedMana > 0 && (displayedMana >= 0.999 || dy >= wave);
                    if (filled) {
                        double depth = Math.max(0, Math.min(1, (dy - wave) / (2 * inner)));
                        color = orbMix(0xFF68E7F4, 0xFF40247F, depth * 0.86 + distance / inner * 0.14);
                        int grain = (dx * 73856093 ^ dy * 19349663 ^ ((int)(phase * 12)) * 83492791);
                        if ((grain & 15) == 0) color = orbMix(color, 0xFFE0F9FF, 0.55);
                        else if ((grain & 7) == 1) color = orbMix(color, 0xFF6947AC, 0.42);
                        if (dy - wave < 1.15 && displayedMana < 0.999) color = 0xFFC6F6FF;
                    } else {
                        color = orbMix(0xFF241939, 0xFF0A0815, distance / inner);
                    }
                    if (dx < -5 && dy < -6 && distance > inner - 5 && distance < inner - 2)
                        color = orbMix(color, 0xFFE9D8FF, 0.45);
                    if (dx > 8 && dy > 5 && distance > inner - 3)
                        color = orbMix(color, 0xFFAD70FF, 0.28);
                }
                g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
            }
        }
        // Four cut gemstones and small gold engraved prongs.
        for (int i = 0; i < 4; i++) {
            int gx = cx + (i == 1 ? radius : i == 3 ? -radius : 0);
            int gy = cy + (i == 0 ? -radius : i == 2 ? radius : 0);
            for (int dy = -4; dy <= 4; dy++) {
                int span = 4 - Math.abs(dy);
                for (int dx = -span; dx <= span; dx++) {
                    int color = Math.abs(dx) + Math.abs(dy) == 4 ? 0xFFBD8BDE
                            : dx + dy < 0 ? 0xFFF4D7FF : 0xFF793BB4;
                    g.fill(gx + dx, gy + dy, gx + dx + 1, gy + dy + 1, color);
                }
            }
        }
        String amount = ArcaneUi.fit(mc.font, mana + "/" + maxMana, 2 * inner - 2);
        g.drawCenteredString(mc.font, amount, cx, cy - 4, 0xFFFFFFFF);
        g.drawCenteredString(mc.font, "+" + ClientManaData.regen() + "/s", cx, cy + radius + 6, 0xFF83ECFF);
        int labelWidth = Math.max(48, Math.min(120, gap >= 66 ? gap - 4 : screenWidth - 16));
        g.drawCenteredString(mc.font, ArcaneUi.fit(mc.font, data.activeSpellName(), labelWidth),
                cx, cy - radius - 24, 0xFFEBD6FF);
        g.drawCenteredString(mc.font, "Cost " + spellCost, cx, cy - radius - 14,
                affordable ? 0xFFE7C477 : 0xFFFF727F);
    }

    private static int orbMix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    static boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ActiveWand active = activeWand(minecraft);
        if (active.stack().isEmpty()) {
            return false;
        }

        WandData data = WandData.read(active.stack());
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();
        float scale = hudScale(minecraft, screenWidth, screenHeight);
        int virtualScreenWidth = virtualSize(screenWidth, scale);
        int virtualScreenHeight = virtualSize(screenHeight, scale);
        double scaledMouseX = mouseX / scale;
        double scaledMouseY = mouseY / scale;
        if (shiftDown(minecraft)) {
            int maxOffset = maxScrollOffset(data.spells().size());
            if (maxOffset > 0 && spellScrollbarContains(scaledMouseX, scaledMouseY, virtualScreenWidth, virtualScreenHeight)) {
                startSpellListDrag(scaledMouseY, true);
                updateSpellListDrag(scaledMouseY, data.spells().size(), virtualScreenHeight);
                return true;
            }

            int spellIndex = spellListIndexAt(scaledMouseX, scaledMouseY, data.spells().size(), virtualScreenWidth, virtualScreenHeight);
            if (spellIndex >= 0) {
                startSpellListDrag(scaledMouseY, false);
                selectedForAssignment = spellIndex;
                send(active.hand(), WandSelectSpellPacket.Mode.SELECT_INDEX, 0, spellIndex);
                return true;
            }

            if (maxOffset > 0 && spellListPanelContains(scaledMouseX, scaledMouseY, virtualScreenWidth, virtualScreenHeight)) {
                startSpellListDrag(scaledMouseY, false);
                return true;
            }
        }

        int assignedSlot = assignedSlotAt(scaledMouseX, scaledMouseY, virtualScreenWidth, virtualScreenHeight);
        if (assignedSlot >= 0) {
            if (selectedForAssignment >= 0) {
                send(active.hand(), WandSelectSpellPacket.Mode.ASSIGN, assignedSlot, selectedForAssignment);
            } else {
                send(active.hand(), WandSelectSpellPacket.Mode.SELECT_ASSIGNED, assignedSlot, -1);
            }
            return true;
        }
        return false;
    }

    static void mouseReleased(int button) {
        if (button == 0) {
            draggingSpellList = false;
            draggingSpellScrollbar = false;
        }
    }

    static boolean tickDrag() {
        if (!draggingSpellList) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ActiveWand active = activeWand(minecraft);
        if (active.stack().isEmpty() || !shiftDown(minecraft)) {
            draggingSpellList = false;
            draggingSpellScrollbar = false;
            return false;
        }

        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();
        float scale = hudScale(minecraft, screenWidth, screenHeight);
        int virtualScreenHeight = virtualSize(screenHeight, scale);
        double mouseY = minecraft.mouseHandler.ypos() * screenHeight / minecraft.getWindow().getScreenHeight() / scale;
        int previous = spellScrollOffset;
        updateSpellListDrag(mouseY, WandData.read(active.stack()).spells().size(), virtualScreenHeight);
        return previous != spellScrollOffset;
    }

    private static float hudScale(Minecraft minecraft, int screenWidth, int screenHeight) {
        return ScreenScale.forDesign(minecraft, screenWidth, screenHeight, 360, 170);
    }

    private static int virtualSize(int screenSize, float scale) {
        return Math.max(1, Math.round(screenSize / scale));
    }

    static boolean mouseScrolled(double delta) {
        Minecraft minecraft = Minecraft.getInstance();
        ActiveWand active = activeWand(minecraft);
        if (active.stack().isEmpty() || !shiftDown(minecraft)) {
            return false;
        }

        int spellCount = WandData.read(active.stack()).spells().size();
        int previous = spellScrollOffset;
        setSpellScrollOffset(spellScrollOffset - (int) Math.signum(delta), spellCount);
        return previous != spellScrollOffset;
    }

    static boolean selectAssignedSlot(int slot) {
        Minecraft minecraft = Minecraft.getInstance();
        ActiveWand active = activeWand(minecraft);
        if (active.stack().isEmpty()) {
            return false;
        }
        if (selectedForAssignment >= 0) {
            send(active.hand(), WandSelectSpellPacket.Mode.ASSIGN, slot, selectedForAssignment);
            selectedForAssignment = -1;
            return true;
        }
        send(active.hand(), WandSelectSpellPacket.Mode.SELECT_ASSIGNED, slot, -1);
        return true;
    }

    private static ActiveWand activeWand(Minecraft minecraft) {
        if (minecraft.player == null) {
            return new ActiveWand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        ItemStack mainHand = minecraft.player.getMainHandItem();
        if (isWand(mainHand)) {
            return new ActiveWand(InteractionHand.MAIN_HAND, mainHand);
        }
        ItemStack offHand = minecraft.player.getOffhandItem();
        return isWand(offHand) ? new ActiveWand(InteractionHand.OFF_HAND, offHand) : new ActiveWand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void send(InteractionHand hand, WandSelectSpellPacket.Mode mode, int slot, int spellIndex) {
        ModNetwork.CHANNEL.sendToServer(new WandSelectSpellPacket(hand, mode, slot, spellIndex));
    }

    private static void renderSpellList(GuiGraphics graphics, Minecraft minecraft, WandData data, int screenWidth, int screenHeight) {
        List<WandData.WandSpellData> spells = data.spells();
        int rows = VISIBLE_ROWS;
        int width = SPELL_COLUMNS * SLOT + (SPELL_COLUMNS - 1) * GAP;
        int height = rows * SLOT + (rows - 1) * GAP;
        int leftX = spellListX(screenWidth);
        int leftY = spellListY(screenHeight);
        int maxOffset = maxScrollOffset(spells.size());
        int panelRight = leftX + width + 4 + (maxOffset > 0 ? SCROLLBAR_W + 5 : 0);
        ArcaneUi.frame(graphics, leftX - 4, leftY - 15, panelRight - leftX + 4, height + 19, 0xFFB77BFF);
        graphics.drawString(minecraft.font, Component.literal("Spells"), leftX, leftY - 12, 0xFFE6D6FF, false);

        setSpellScrollOffset(spellScrollOffset, spells.size());
        int firstIndex = spellScrollOffset * SPELL_COLUMNS;
        for (int i = 0; i < SPELL_COLUMNS * VISIBLE_ROWS; i++) {
            int spellIndex = firstIndex + i;
            int col = i % SPELL_COLUMNS;
            int row = i / SPELL_COLUMNS;
            int x = leftX + col * (SLOT + GAP);
            int y = leftY + row * (SLOT + GAP);
            drawSpellSlot(graphics, minecraft, spells, data.activeIndex(), spellIndex, x, y, spellIndex == selectedForAssignment);
        }
        if (maxOffset > 0) {
            drawSpellScrollbar(graphics, leftX, leftY, width, height, rowsFor(spells.size()), maxOffset);
        }
    }

    private static void drawSpellScrollbar(GuiGraphics graphics, int leftX, int leftY, int listWidth, int listHeight, int totalRows, int maxOffset) {
        int trackX = leftX + listWidth + 5;
        graphics.fill(trackX, leftY, trackX + SCROLLBAR_W, leftY + listHeight, 0xAA0A0810);
        int thumbHeight = Math.max(12, listHeight * VISIBLE_ROWS / Math.max(VISIBLE_ROWS, totalRows));
        int travel = Math.max(1, listHeight - thumbHeight);
        int thumbY = leftY + travel * spellScrollOffset / Math.max(1, maxOffset);
        graphics.fill(trackX, thumbY, trackX + SCROLLBAR_W, thumbY + thumbHeight, 0xFFC66CFF);
        graphics.fill(trackX, thumbY, trackX + SCROLLBAR_W, thumbY + 1, 0xFFFFFFFF);
    }

    private static void renderAssignedBar(GuiGraphics graphics, Minecraft minecraft, WandData data, int screenWidth, int screenHeight) {
        List<WandData.WandSpellData> spells = data.spells();
        List<Integer> assigned = data.assignedSpells();
        int totalWidth = ASSIGNED_SLOTS * SLOT + (ASSIGNED_SLOTS - 1) * GAP;
        int startX = assignedBarX();
        int y = assignedBarY(screenHeight);

        ArcaneUi.frame(graphics, startX - 4, y - 4, totalWidth + 8, SLOT + 18, 0xFFB77BFF);
        for (int slot = 0; slot < ASSIGNED_SLOTS; slot++) {
            int spellIndex = slot < assigned.size() ? assigned.get(slot) : 0;
            int x = startX + slot * (SLOT + GAP);
            drawSpellSlot(graphics, minecraft, spells, data.activeIndex(), spellIndex, x, y, false);
            String key = String.valueOf(slot + 1);
            graphics.drawString(minecraft.font, Component.literal(key), x + 7, y + SLOT + 2, 0xFFFFFFFF, false);
        }
    }

    private static void drawSpellSlot(GuiGraphics graphics, Minecraft minecraft, List<WandData.WandSpellData> spells, int activeIndex, int spellIndex, int x, int y, boolean selected) {
        ArcaneUi.slot(graphics, x, y);
        if (spellIndex >= 0 && spellIndex < spells.size()) {
            if (spellIndex == activeIndex) ArcaneUi.border(graphics, x, y, SLOT, SLOT, 0xFF83ECFF);
            else if (selected) ArcaneUi.border(graphics, x, y, SLOT, SLOT, 0xFFE7C477);
        }
        if (spellIndex < 0 || spellIndex >= spells.size()) {
            return;
        }

        WandData.WandSpellData spell = spells.get(spellIndex);
        int color = iconColor(spell.key());
        graphics.fill(x + 5, y + 5, x + SLOT - 5, y + SLOT - 5, color & 0x00FFFFFF | 0x99000000);
        String letter = spell.displayName().isBlank() ? "?" : spell.displayName().substring(0, 1);
        graphics.drawString(minecraft.font, Component.literal(letter), x + 6, y + 5, 0xFFFFFFFF, true);
    }

    private static void renderHoverTooltip(GuiGraphics graphics, Minecraft minecraft, WandData data, int screenWidth, int screenHeight) {
        double mouseX = minecraft.mouseHandler.xpos() * screenWidth / minecraft.getWindow().getScreenWidth();
        double mouseY = minecraft.mouseHandler.ypos() * screenHeight / minecraft.getWindow().getScreenHeight();
        int spellIndex = shiftDown(minecraft) ? spellListIndexAt(mouseX, mouseY, data.spells().size(), screenWidth, screenHeight) : -1;
        if (spellIndex < 0) {
            int assignedSlot = assignedSlotAt(mouseX, mouseY, screenWidth, screenHeight);
            if (assignedSlot >= 0 && assignedSlot < data.assignedSpells().size()) {
                spellIndex = data.assignedSpells().get(assignedSlot);
            }
        }
        if (spellIndex < 0 || spellIndex >= data.spells().size()) {
            return;
        }

        WandData.WandSpellData spell = data.spells().get(spellIndex);
        Spell registeredSpell = SpellRegistry.get(spell.key());
        String focusText = registeredSpell == null ? "Unknown" : titleCase(registeredSpell.focusEffect().name());
        graphics.renderTooltip(minecraft.font, List.of(
                Component.literal(spell.displayName()),
                Component.literal(spell.key()),
                Component.literal("Mana " + spell.manaCost() + " | Cooldown " + String.format("%.1fs", spell.cooldownTicks() / 20.0F)),
                Component.literal("Level " + spell.level() + " | Points " + spell.attributePoints()),
                Component.literal("Focus: " + focusText)
        ), java.util.Optional.empty(), (int) mouseX, (int) mouseY);
    }

    private static String titleCase(String value) {
        String lower = value.toLowerCase(java.util.Locale.ROOT);
        return lower.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + lower.substring(1);
    }

    private static int spellListIndexAt(double mouseX, double mouseY, int spellCount, int screenWidth, int screenHeight) {
        int width = SPELL_COLUMNS * SLOT + (SPELL_COLUMNS - 1) * GAP;
        int height = VISIBLE_ROWS * SLOT + (VISIBLE_ROWS - 1) * GAP;
        int leftX = spellListX(screenWidth);
        int leftY = spellListY(screenHeight);
        if (mouseX < leftX || mouseX >= leftX + width || mouseY < leftY || mouseY >= leftY + height) {
            return -1;
        }
        int col = (int) ((mouseX - leftX) / (SLOT + GAP));
        int row = (int) ((mouseY - leftY) / (SLOT + GAP));
        if (col < 0 || col >= SPELL_COLUMNS || row < 0 || row >= VISIBLE_ROWS) {
            return -1;
        }
        int index = (spellScrollOffset + row) * SPELL_COLUMNS + col;
        return index >= 0 && index < spellCount ? index : -1;
    }

    private static boolean spellListPanelContains(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        int width = SPELL_COLUMNS * SLOT + (SPELL_COLUMNS - 1) * GAP;
        int height = VISIBLE_ROWS * SLOT + (VISIBLE_ROWS - 1) * GAP;
        int leftX = spellListX(screenWidth);
        int leftY = spellListY(screenHeight);
        return mouseX >= leftX - 4 && mouseX < leftX + width + 4 && mouseY >= leftY - 15 && mouseY < leftY + height + 4;
    }

    private static boolean spellScrollbarContains(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        int width = SPELL_COLUMNS * SLOT + (SPELL_COLUMNS - 1) * GAP;
        int height = VISIBLE_ROWS * SLOT + (VISIBLE_ROWS - 1) * GAP;
        int leftX = spellListX(screenWidth);
        int leftY = spellListY(screenHeight);
        int trackX = leftX + width + 5;
        return mouseX >= trackX - 2 && mouseX < trackX + SCROLLBAR_W + 2 && mouseY >= leftY && mouseY < leftY + height;
    }

    private static void startSpellListDrag(double mouseY, boolean scrollbar) {
        draggingSpellList = true;
        draggingSpellScrollbar = scrollbar;
        dragStartY = mouseY;
        dragStartOffset = spellScrollOffset;
    }

    private static void updateSpellListDrag(double mouseY, int spellCount, int screenHeight) {
        int maxOffset = maxScrollOffset(spellCount);
        if (maxOffset <= 0) {
            setSpellScrollOffset(0, spellCount);
            return;
        }

        if (draggingSpellScrollbar) {
            int listHeight = VISIBLE_ROWS * SLOT + (VISIBLE_ROWS - 1) * GAP;
            int leftY = spellListY(screenHeight);
            int totalRows = rowsFor(spellCount);
            int thumbHeight = Math.max(12, listHeight * VISIBLE_ROWS / Math.max(VISIBLE_ROWS, totalRows));
            int travel = Math.max(1, listHeight - thumbHeight);
            int relative = (int) Math.round(mouseY - leftY - thumbHeight / 2.0D);
            setSpellScrollOffset(Math.round(maxOffset * (relative / (float) travel)), spellCount);
            return;
        }

        int rowDelta = (int) Math.round((dragStartY - mouseY) / (SLOT + GAP));
        setSpellScrollOffset(dragStartOffset + rowDelta, spellCount);
    }

    private static void setSpellScrollOffset(int offset, int spellCount) {
        spellScrollOffset = Math.max(0, Math.min(maxScrollOffset(spellCount), offset));
    }

    private static int assignedSlotAt(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        int startX = assignedBarX();
        int y = assignedBarY(screenHeight);
        if (mouseY < y || mouseY >= y + SLOT) {
            return -1;
        }
        int slot = (int) ((mouseX - startX) / (SLOT + GAP));
        int slotX = startX + slot * (SLOT + GAP);
        return slot >= 0 && slot < ASSIGNED_SLOTS && mouseX >= slotX && mouseX < slotX + SLOT ? slot : -1;
    }

    private static int spellListX(int screenWidth) {
        return HUD_X;
    }

    private static int spellListY(int screenHeight) {
        return screenHeight - 144;
    }

    private static int activePanelX(int screenWidth) {
        return (screenWidth - WIDTH) / 2;
    }

    private static int activePanelY(int screenHeight) {
        return screenHeight - 72;
    }

    private static int assignedBarX() {
        return HUD_X;
    }

    private static int assignedBarY(int screenHeight) {
        return screenHeight - 36;
    }

    private static boolean shiftDown(Minecraft minecraft) {
        long window = minecraft.getWindow().getWindow();
        return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private static int rowsFor(int spellCount) {
        return Math.max(1, (spellCount + SPELL_COLUMNS - 1) / SPELL_COLUMNS);
    }

    private static int maxScrollOffset(int spellCount) {
        return Math.max(0, rowsFor(spellCount) - VISIBLE_ROWS);
    }

    private static int iconColor(String key) {
        int hash = key.hashCode();
        int r = 80 + Math.abs(hash & 0x7F);
        int g = 80 + Math.abs(hash >> 8 & 0x7F);
        int b = 80 + Math.abs(hash >> 16 & 0x7F);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int fillWidth(int value, int max) {
        if (max <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(WIDTH, Math.round(WIDTH * (value / (float) max))));
    }

    private static void drawBar(GuiGraphics graphics, int x, int y, int width, int height, int background, int foreground, int fillWidth) {
        graphics.fill(x, y, x + width, y + height, background);
        graphics.fill(x, y, x + fillWidth, y + height, foreground);
        graphics.fill(x, y, x + width, y + 1, 0x66FFFFFF);
        graphics.fill(x, y + height - 1, x + width, y + height, 0xAA000000);
    }

    private static void renderHotbarCooldowns(GuiGraphics graphics, Minecraft minecraft, int screenWidth, int screenHeight) {
        Inventory inventory = minecraft.player.getInventory();
        long gameTime = minecraft.level.getGameTime();
        int hotbarLeft = screenWidth / 2 - 91;
        int hotbarTop = screenHeight - 22;

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!isWand(stack)) {
                continue;
            }

            WandData data = WandData.read(stack);
            int cooldownTicks = data.activeCooldownTicks();
            if (cooldownTicks <= 0) {
                continue;
            }

            long remaining = data.cooldownUntil() - gameTime;
            if (remaining <= 0) {
                continue;
            }

            float progress = Math.max(0.0F, Math.min(1.0F, remaining / (float) cooldownTicks));
            int alpha = 70 + Math.round(145 * progress);
            int green = Math.round(48 * (1.0F - progress));
            int overlayColor = (alpha << 24) | (0xFF << 16) | (green << 8);
            int slotX = hotbarLeft + slot * 20 + 2;
            int slotY = hotbarTop + 2;
            int cooldownHeight = Math.max(1, Math.round(16 * progress));

            graphics.fill(slotX, slotY, slotX + 16, slotY + 16, overlayColor);
            graphics.fill(slotX, slotY + 16 - cooldownHeight, slotX + 16, slotY + 16, 0x66FF0000);

            String seconds = remaining >= 20 ? String.valueOf((int) Math.ceil(remaining / 20.0F)) : String.format("%.1f", remaining / 20.0F);
            int textX = slotX + 8 - minecraft.font.width(seconds) / 2;
            int textY = slotY + 4;
            graphics.drawString(minecraft.font, seconds, textX + 1, textY + 1, 0xCC000000, false);
            graphics.drawString(minecraft.font, seconds, textX, textY, 0xFFFFFFFF, false);
        }
    }

    private static boolean isWand(ItemStack stack) {
        return stack.is(ModItems.WAND.get()) || stack.is(ModItems.ADMIN_WAND.get());
    }

    private record ActiveWand(InteractionHand hand, ItemStack stack) {
    }
}
