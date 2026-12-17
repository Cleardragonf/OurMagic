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
        boolean ritualSpell=data.activeSpell().equals("ritual@point");
        var ritual=ritualSpell?ClientRitualMarkings.aimedRitual():null;
        if(ritual!=null&&ritual.manaSurcharge()>=0)spellCost=Math.max(1,spellCost)+ritual.manaSurcharge();

        float scale = hudScale(minecraft, screenWidth, screenHeight);
        int virtualScreenWidth = virtualSize(screenWidth, scale);
        int virtualScreenHeight = virtualSize(screenHeight, scale);
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);

        renderManaOrb(graphics, minecraft, data, spellCost, virtualScreenWidth, virtualScreenHeight,ritualSpell,ritual);

        if (shiftDown(minecraft)) {
            renderSpellList(graphics, minecraft, data, virtualScreenWidth, virtualScreenHeight);
        }
        renderAssignedBar(graphics, minecraft, data, virtualScreenWidth, virtualScreenHeight);
        renderHoverTooltip(graphics, minecraft, data, virtualScreenWidth, virtualScreenHeight);
        ClientFocusMode.render(graphics, minecraft, virtualScreenWidth, virtualScreenHeight);
        ClientChantMode.render(graphics, minecraft, virtualScreenWidth, virtualScreenHeight);
        graphics.pose().popPose();

        // Cooldown is now displayed beside the mana orb, not over the vanilla hotbar.
    }

    // Cosmetic animation only: never used to determine whether a spell can be cast.
    private static double displayedMana = -1, orbVelocity, orbTilt, tiltVelocity;
    private static float lastOrbYaw;
    private static int lastOrbMana = -1;
    private static long lastOrbFrame;
    private static Object orbPlayer;

    private static void renderManaOrb(GuiGraphics g, Minecraft mc, WandData data,
                                      int spellCost, int screenWidth, int screenHeight,boolean ritualSpell,com.ourmagic.network.RitualMarkingsPacket.Entry ritual) {
        int mana = ClientManaData.mana(), maxMana = ClientManaData.maxMana();
        boolean affordable = mana >= spellCost || mc.player.getAbilities().instabuild;
        boolean realm=ritual!=null&&(ritual.design()==com.ourmagic.magic.ritual.RitualDesign.REALM_CREATION||ritual.design()==com.ourmagic.magic.ritual.RitualDesign.REALM_GATEWAY);
        boolean transmute=ritual!=null&&ritual.design()==com.ourmagic.magic.ritual.RitualDesign.TRANSMUTATION;
        int deficit=Math.max(0,spellCost-mana);
        int lifeCapacity=(int)Math.floor(Math.max(0,mc.player.getHealth()-1f)*2f);
        boolean lifePays=!affordable&&(realm||transmute)&&deficit<=lifeCapacity;
        boolean partial=!affordable&&transmute&&deficit>lifeCapacity;
        // Independent lower-left spell HUD with translucent arcane backing.
        int orbSize = 68;
        int cx = HUD_X + 84;
        int hudTop = screenHeight - 155;
        int cy = hudTop + 65;
        int inner = 23;
        boolean hasSpell = !data.spells().isEmpty();
        int level = data.activeSpellLevel();
        int xp = data.activeSpellXp();
        int required = data.activeSpellXpToNextLevel();
        long remaining = hasSpell ? Math.max(0L, data.activeCooldownUntil() - mc.level.getGameTime()) : 0L;
        int duration = Math.max(1, data.activeCooldownTicks());
        double xpProgress = !hasSpell ? 0 : required <= 0 ? 1 : Math.min(1, Math.max(0, xp / (double) required));
        double cooldownProgress = !hasSpell ? 0 : 1 - Math.min(1, remaining / (double) duration);
        ArcaneUi.hudFrame(g, HUD_X, hudTop + 8, 168, 105, 0xFFB77BFF);
        String title = hasSpell ? "Level " + level + " " + data.activeSpellName() : "No spell selected";
        if(ritualSpell)title=ritual==null?"Ritual - aim at circle":ritual.design().label;
        g.drawCenteredString(mc.font, ArcaneUi.fit(mc.font, title, 156), cx, hudTop + 15, 0xFFEBD6FF);
        String costLabel=ritualSpell&&ritual==null?"Cost varies by ritual":ritual!=null&&ritual.gatewayStage()>=0?"Active - 1 MP/s":ritual!=null&&ritual.manaSurcharge()<0?"Check offerings":lifePays?"Cost "+spellCost+" / "+(deficit*.5f)+" HP":partial?"Cost "+spellCost+" (partial)":"Cost "+spellCost;
        g.drawCenteredString(mc.font,ArcaneUi.fit(mc.font,costLabel,156),cx,hudTop+26,affordable?0xFFE7C477:lifePays||partial?0xFFFFAA65:0xFFFF727F);
        drawSpellGauge(g, cx - 62, hudTop + 44, 12, 42, xpProgress, 0xFFEDCF85, 0xFF9B6A30);
        drawSpellGauge(g, cx + 50, hudTop + 44, 12, 42, cooldownProgress,
                remaining == 0 && hasSpell ? 0xFF91FFB2 : 0xFFFFC575,
                remaining == 0 && hasSpell ? 0xFF228B54 : 0xFF9A4D46);
        g.drawCenteredString(mc.font, "XP", cx - 56, hudTop + 33, 0xFFE7C477);
        g.drawCenteredString(mc.font, "CD", cx + 56, hudTop + 33, 0xFFDCC7F5);
        String xpLabel = !hasSpell ? "--" : required <= 0 ? "MAX" : Math.max(0, required - xp) + " XP";
        g.drawCenteredString(mc.font, xpLabel, cx - 56, hudTop + 89, 0xFFE7C477);
        g.drawCenteredString(mc.font, !hasSpell || required <= 0 ? "" : "to level", cx - 56, hudTop + 100, 0xFFBFA7D8);
        String cdLabel = !hasSpell ? "--" : remaining == 0 ? "READY" :
                String.format(java.util.Locale.ROOT, "%.1fs", Math.ceil(remaining / 2.0) / 10.0);
        g.drawCenteredString(mc.font, cdLabel, cx + 56, hudTop + 89,
                remaining == 0 && hasSpell ? 0xFF91FFB2 : 0xFFFFC575);
        if (hasSpell && remaining == 0 && !affordable && (!ritualSpell||ritual!=null&&ritual.manaSurcharge()>=0&&ritual.gatewayStage()<0))
            g.drawCenteredString(mc.font, lifePays?"Life draw":partial?"Partial":"Low MP", cx + 56, hudTop + 100,lifePays||partial?0xFFFFAA65:0xFFFF727F);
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
        ManaOrbArt.draw(g, mc, cx, cy, orbSize, displayedMana, orbTilt, now);
        String amount = ArcaneUi.fit(mc.font, mana + "/" + maxMana, 2 * inner - 2);
        g.drawCenteredString(mc.font, amount, cx, cy - 4, 0xFFFFFFFF);
        g.drawCenteredString(mc.font, "+" + ClientManaData.regen() + "/s", cx, hudTop + 100, 0xFF83ECFF);
    }

    static void renderGuideMana(GuiGraphics g, Minecraft mc,int x,int y) {
        int cx=x+84, cy=y+57;
        ArcaneUi.hudFrame(g,x,y,168,105,0xFFB77BFF);
        g.drawCenteredString(mc.font,"Level 1 Example Spell",cx,y+7,0xFFEBD6FF);
        g.drawCenteredString(mc.font,"Cost 10",cx,y+18,0xFFE7C477);
        drawSpellGauge(g,cx-62,y+36,12,42,.4,0xFFEDCF85,0xFF9B6A30);
        drawSpellGauge(g,cx+50,y+36,12,42,1,0xFF91FFB2,0xFF228B54);
        g.drawCenteredString(mc.font,"XP",cx-56,y+25,0xFFE7C477);
        g.drawCenteredString(mc.font,"CD",cx+56,y+25,0xFFDCC7F5);
        g.drawCenteredString(mc.font,"21 XP",cx-56,y+81,0xFFE7C477);
        g.drawCenteredString(mc.font,"to level",cx-56,y+92,0xFFBFA7D8);
        g.drawCenteredString(mc.font,"READY",cx+56,y+81,0xFF91FFB2);
        ManaOrbArt.draw(g,mc,cx,cy,68,.8,0,System.nanoTime());
        g.drawCenteredString(mc.font,"40/50",cx,cy-4,0xFFFFFFFF);
        g.drawCenteredString(mc.font,"+5/s",cx,y+92,0xFF83ECFF);
        ArcaneUi.hudFrame(g,x+21,y+115,126,36,0xFFB77BFF);
        for(int k=0;k<6;k++){
            int sx=x+25+k*20;
            g.fill(sx,y+119,sx+18,y+137,0x702B1841);
            ArcaneUi.border(g,sx,y+119,18,18,k==0?0xFF83ECFF:0xCCAB70E0);
            if(k==0)g.drawString(mc.font,"E",sx+6,y+124,0xFFFFFFFF,true);
            g.drawString(mc.font,String.valueOf(k+1),sx+7,y+139,0xFFFFFFFF,false);
        }
    }

    private static void drawSpellGauge(GuiGraphics g, int x, int y, int w, int h,
                                       double fraction, int bright, int dark) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x3821132F);
        ArcaneUi.border(g, x - 2, y - 2, w + 4, h + 4, 0xAA9662C0);
        g.fill(x, y, x + w, y + h, 0x251B102A);
        int filled = (int)Math.round(h * Math.max(0, Math.min(1, fraction)));
        if (filled > 0) {
            g.fillGradient(x, y + h - filled, x + w, y + h, (bright & 0xFFFFFF) | 0xC0000000, (dark & 0xFFFFFF) | 0xB0000000);
            g.fill(x, y + h - filled, x + w, y + h - filled + 1, bright);
        }
        for (int i = 1; i < 4; i++)
            g.fill(x, y + h * i / 4, x + w, y + h * i / 4 + 1, 0x55311A49);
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
        ArcaneUi.hudFrame(graphics, leftX - 4, leftY - 15, panelRight - leftX + 4, height + 19, 0xFFB77BFF);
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
        graphics.fill(trackX, leftY, trackX + SCROLLBAR_W, leftY + listHeight, 0x302B1841);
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

        ArcaneUi.hudFrame(graphics, startX - 4, y - 4, totalWidth + 8, SLOT + 18, 0xFFB77BFF);
        for (int slot = 0; slot < ASSIGNED_SLOTS; slot++) {
            int spellIndex = slot < assigned.size() ? assigned.get(slot) : 0;
            int x = startX + slot * (SLOT + GAP);
            drawSpellSlot(graphics, minecraft, spells, data.activeIndex(), spellIndex, x, y, false);
            String key = String.valueOf(slot + 1);
            graphics.drawString(minecraft.font, Component.literal(key), x + 7, y + SLOT + 2, 0xFFFFFFFF, false);
        }
    }

    private static void drawSpellSlot(GuiGraphics graphics, Minecraft minecraft, List<WandData.WandSpellData> spells, int activeIndex, int spellIndex, int x, int y, boolean selected) {
        graphics.fill(x, y, x + SLOT, y + SLOT, 0x702B1841);
        ArcaneUi.border(graphics, x, y, SLOT, SLOT, 0xCCAB70E0);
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
        return HUD_X + 180;
    }

    private static int spellListY(int screenHeight) {
        return screenHeight - 123;
    }

    private static int activePanelX(int screenWidth) {
        return (screenWidth - WIDTH) / 2;
    }

    private static int activePanelY(int screenHeight) {
        return screenHeight - 72;
    }

    private static int assignedBarX() {
        return HUD_X + 25;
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
        return stack.is(ModItems.WAND.get()) || stack.is(ModItems.ADMIN_WAND.get()) || stack.is(ModItems.STAFF.get());
    }

    private record ActiveWand(InteractionHand hand, ItemStack stack) {
    }
}
