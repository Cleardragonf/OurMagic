package com.ourmagic.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.List;
import java.util.function.Consumer;

/** Read-only illustrated guide panels. Coordinates are in guide design space. */
final class GuideBookIllustrations {
    private static final int INK = 0xFF211329, PAPER = 0xFFF2DDB1;
    private static final int CYAN = 0xFF55E8FF, GREEN = 0xFF67FF61, GOLD = 0xFFFFD84A;
    private static final int PURPLE = 0xFFC66CFF, WHITE = 0xFFEBD6FF;
    private static final ResourceLocation FRAME = texture("foreground_frame.png");
    private static final ResourceLocation ATLAS = texture("spellcraft_atlas.png");
    private static ResourceLocation texture(String name) {
        return new ResourceLocation("ourmagic", "textures/gui/spellcraft/generated/" + name);
    }
    private GuideBookIllustrations() {}

    static int render(GuiGraphics g, Font f, GuideBookContent.Visual visual, int x, int y,
                      int mx, int my, Consumer<List<Component>> tooltip) {
        switch (visual) {
            case SPELLCRAFT_UI -> {
                // Reduced reconstruction of the three real Spellcraft panels using their native textures.
                g.blit(FRAME, x, y, 212, 128, 0, 0, 360, 286, 360, 286);
                center(g, f, "SPELLCRAFT", x + 106, y + 5, WHITE);
                panel(g, f, x+6,y+19,61,69,"Effects",CYAN);
                panel(g, f, x+73,y+19,61,69,"Shape",GREEN);
                panel(g, f, x+140,y+19,66,69,"Your Spell",GOLD);
                for(int i=0;i<3;i++) {
                    row(g,f,x+10,y+35+i*15,49,i==0?"Heal":i==1?"Arrow":"Shield",i==0?CYAN:WHITE);
                    row(g,f,x+77,y+35+i*15,49,i==0?"Self":i==1?"Target":"AOE",i==0?GREEN:WHITE);
                }
                center(g,f,"Heal",x+163,y+39,CYAN);
                center(g,f,"Self",x+163,y+50,GREEN);
                center(g,f,"Ready",x+163,y+63,GREEN);
                for(int i=0;i<4;i++) action(g,x+187,y+31+i*13,12,i);
                g.fill(x+45,y+93,x+170,y+121,0xFF100C19);
                for(int i=0;i<9;i++) for(int j=0;j<2;j++) {
                    int sx=x+50+i*13, sy=y+96+j*11;
                    g.fill(sx,sy,sx+11,sy+10,0xFF554064);
                    g.fill(sx+1,sy+1,sx+10,sy+9,0xFF241A32);
                }
                mark(g,f,x+7,y+18,1,CYAN); mark(g,f,x+74,y+18,2,GREEN);
                mark(g,f,x+141,y+18,3,GOLD); mark(g,f,x+197,y+26,4,PURPLE);
                mark(g,f,x+39,y+92,5,WHITE);
                hit(mx,my,x+6,y+19,61,69,tooltip,"1. Effects","Choose what the spell does.","Scroll for more available effects.");
                hit(mx,my,x+73,y+19,61,69,tooltip,"2. Shape","Choose how the spell reaches its target.","Only compatible shapes are offered.");
                hit(mx,my,x+140,y+19,47,69,tooltip,"3. Your Spell","Preview the selected effects and shape.","Check readiness and reagent counts.");
                hit(mx,my,x+187,y+26,19,62,tooltip,"4. Outputs","Wand, Spell Paper, Grimoire, Clear.");
                hit(mx,my,x+39,y+92,131,29,tooltip,"5. Inventory","Carry reagents and shape talismans.");
                return y+135;
            }
            case SPELLCRAFT_RECIPE -> {
                board(g,x,y,212,86);
                center(g,f,"EFFECT + SHAPE = SPELL",x+106,y+7,WHITE);
                tile(g,f,x+8,y+24,54,32,"Heal",CYAN);
                center(g,f,"+",x+70,y+36,GOLD);
                tile(g,f,x+79,y+24,54,32,"Self",GREEN);
                center(g,f,"=",x+141,y+36,GOLD);
                tile(g,f,x+150,y+24,54,32,"Heal Self",GOLD);
                center(g,f,"Ready / Needs items",x+106,y+68,WHITE);
                hit(mx,my,x+8,y+24,54,32,tooltip,"Heal","The payload restores health.");
                hit(mx,my,x+79,y+24,54,32,tooltip,"Self","The caster is the target.");
                hit(mx,my,x+150,y+24,54,32,tooltip,"Result","Check the recipe before crafting.");
                return y+94;
            }
            case SPELLCRAFT_OUTPUTS -> {
                board(g,x,y,212,86);
                String[] labels={"Wand","Paper","Grimoire","Clear"};
                String[] details={"Teach the held wand.","Create portable spell paper.","Store in the Grimoire.","Remove selected effects."};
                for(int i=0;i<4;i++) {
                    int px=x+6+i*52;
                    action(g,px+9,y+14,30,i);
                    center(g,f,labels[i],px+24,y+51,WHITE);
                    hit(mx,my,px,y+7,50,63,tooltip,labels[i],details[i]);
                }
                center(g,f,"Hover an output icon",x+106,y+73,GOLD);
                return y+94;
            }
            case SHAPE_MAP -> {
                board(g,x,y,212,86);
                String[] labels={"Self","Target","AOE","Target AOE"};
                for(int i=0;i<4;i++){
                    int px=x+5+i*52;
                    center(g,f,labels[i],px+25,y+7,WHITE);
                    dot(g,px+13,y+40,CYAN);
                    if(i==1||i==3){g.fill(px+18,y+40,px+35,y+41,GOLD);dot(g,px+38,y+40,GREEN);}
                    if(i==2||i==3){
                        int cx=i==2?px+13:px+38;
                        ArcaneUi.border(g,cx-10,y+29,21,23,GREEN);
                        dot(g,cx-6,y+32,GREEN);dot(g,cx+6,y+48,GREEN);
                    }
                    hit(mx,my,px,y+4,51,61,tooltip,labels[i],
                        switch(i){case 0->"Affects the caster.";case 1->"Affects the aimed target.";case 2->"Area around the caster.";default->"Area around the aimed point.";});
                }
                center(g,f,"Cyan: caster   Green: affected",x+106,y+70,WHITE);
                return y+94;
            }
            case GRIMOIRE_UI -> {
                board(g,x,y,212,92);
                center(g,f,"Grimoire Spell Library",x+106,y+5,WHITE);
                row(g,f,x+7,y+18,198,"Search name, payload, shape...",WHITE);
                tile(g,f,x+7,y+35,56,40,"Groups",CYAN);
                tile(g,f,x+67,y+35,67,40,"Spell list",GREEN);
                tile(g,f,x+138,y+35,67,40,"Preview",GOLD);
                center(g,f,"Use Selected Spell",x+106,y+79,PURPLE);
                hit(mx,my,x+7,y+18,198,14,tooltip,"Search","Filter the stored spell rolls.");
                hit(mx,my,x+7,y+35,56,40,tooltip,"Groups","Browse by payload, shape or recipe.");
                hit(mx,my,x+67,y+35,67,40,tooltip,"Spell list","Choose an exact stored roll.");
                hit(mx,my,x+138,y+35,67,40,tooltip,"Preview","Inspect mana, cooldown, level and upgrades.");
                hit(mx,my,x+7,y+77,198,15,tooltip,"Use Selected Spell","Make the selected roll active.");
                return y+100;
            }
            case WAND_UPGRADE_UI -> {
                board(g,x,y,212,92);
                center(g,f,"Wand Upgrades",x+106,y+6,WHITE);
                tile(g,f,x+7,y+22,62,55,"Spells",CYAN);
                tile(g,f,x+74,y+22,62,55,"Stats",GOLD);
                tile(g,f,x+141,y+22,64,55,"Upgrades",GREEN);
                center(g,f,"Select > Inspect > Upgrade",x+106,y+81,WHITE);
                hit(mx,my,x+7,y+22,62,55,tooltip,"Spells","Select a spell stored on the wand.");
                hit(mx,my,x+74,y+22,62,55,tooltip,"Stats","Check level, XP, points and mana.");
                hit(mx,my,x+141,y+22,64,55,tooltip,"Upgrades","Spend spell points on allowed upgrades.");
                return y+100;
            }
            case PLAYER_UPGRADE_UI -> {
                board(g,x,y,212,92);
                center(g,f,"Player Upgrades",x+106,y+7,WHITE);
                tile(g,f,x+9,y+25,94,43,"Max Mana",CYAN);
                tile(g,f,x+109,y+25,94,43,"Mana Regen",GREEN);
                center(g,f,"+10 / 1 point",x+56,y+72,CYAN);
                center(g,f,"+1/s / 2 points",x+156,y+72,GREEN);
                hit(mx,my,x+9,y+25,94,55,tooltip,"Max Mana","Increase spell capacity by 10.");
                hit(mx,my,x+109,y+25,94,55,tooltip,"Mana Regen","Recover one extra mana per second.");
                return y+100;
            }
            case WARD_CRAFTER_UI -> {
                board(g,x,y,212,92);
                center(g,f,"WARD CRAFTER",x+106,y+6,WHITE);
                tile(g,f,x+7,y+21,96,36,"1. Payloads",CYAN);
                tile(g,f,x+109,y+21,96,36,"2. Target",GOLD);
                row(g,f,x+7,y+62,96,"Requirements",GREEN);
                row(g,f,x+109,y+62,96,"Make Diagram",PURPLE);
                center(g,f,"Inventory / reagents",x+106,y+80,WHITE);
                hit(mx,my,x+7,y+21,96,36,tooltip,"Payloads","Choose what the ward does.");
                hit(mx,my,x+109,y+21,96,36,tooltip,"Target","Choose an allowed target or territory.");
                hit(mx,my,x+7,y+62,96,15,tooltip,"Requirements","Check ingredients and talismans.");
                hit(mx,my,x+109,y+62,96,15,tooltip,"Make Diagram","Craft a ward diagram for installation.");
                return y+100;
            }
            case RITUAL_MAP -> {
                board(g,x,y,212,100);
                int cx=x+106,cy=y+48;
                for(int a=0;a<360;a+=3) {
                    double t=Math.toRadians(a);
                    for(int r:new int[]{34,40}) dot(g,cx+(int)(r*Math.cos(t)),cy+(int)(r*Math.sin(t)),WHITE);
                }
                for(int n=0;n<4;n++) {
                    double t=n*Math.PI/2-Math.PI/2;
                    int sx=cx+(int)Math.round(26*Math.cos(t)),sy=cy+(int)Math.round(26*Math.sin(t));
                    ArcaneUi.border(g,sx-6,sy-6,13,13,n==0?GOLD:CYAN);
                    center(g,f,Integer.toString(n+1),sx,sy-4,WHITE);
                    hit(mx,my,sx-7,sy-7,15,15,tooltip,"Slot "+(n+1),n==0?"North: first offering":"Clockwise offering");
                }
                dot(g,cx,cy,PURPLE);
                hit(mx,my,cx-5,cy-5,11,11,tooltip,"Activation","Aim at center floor block.");
                center(g,f,"North / slot 1",cx,y+3,GOLD);
                center(g,f,"Cast at center",cx,y+89,WHITE);
                return y+108;
            }
            case UTILITY_MAP -> {
                board(g,x,y,212,92);
                tile(g,f,x+8,y+15,56,48,"A to B",CYAN);
                center(g,f,">",x+73,y+35,GOLD);
                tile(g,f,x+82,y+15,52,48,"Store",GOLD);
                center(g,f,">",x+144,y+35,GOLD);
                tile(g,f,x+153,y+15,51,48,"Restore",GREEN);
                center(g,f,"COPY / PACK > PASTE / UNPACK",x+106,y+75,WHITE);
                hit(mx,my,x+8,y+15,56,48,tooltip,"Selection","Cast at both corners.");
                hit(mx,my,x+82,y+15,52,48,tooltip,"Storage","Schematic or Magical Chest.");
                hit(mx,my,x+153,y+15,51,48,tooltip,"Destination","Clear the previewed area.");
                return y+100;
            }
            case CREATION_MAP -> {
                board(g,x,y,212,92);
                tile(g,f,x+8,y+15,62,50,"Material",CYAN);
                tile(g,f,x+75,y+15,62,50,"Geometry",GOLD);
                tile(g,f,x+142,y+15,62,50,"Sustain",GREEN);
                center(g,f,"Choose > Preview > Cast",x+106,y+77,WHITE);
                hit(mx,my,x+8,y+15,62,50,tooltip,"Material","Place, dig or fill; inventory or magic.");
                hit(mx,my,x+75,y+15,62,50,tooltip,"Geometry","Shape, size and direction.");
                hit(mx,my,x+142,y+15,62,50,tooltip,"Sustain","Speed, movement and fallback.");
                return y+100;
            }
            case GUIDE_INDEX -> {
                board(g,x,y,212,92);
                center(g,f,"ILLUSTRATED GUIDE",x+106,y+5,WHITE);
                String[] labels={"Spellcraft","Upgrades","Ward Crafter","Creation","Utility","Rituals"};
                String[] tips={"Effects, shape and output buttons","Wand and player upgrades; Grimoire","Find in Learning","Material, geometry and sustain","Copy, paste, pack and unpack","Chalk, offerings and activation"};
                for(int j=0;j<6;j++){
                    int px=x+6+(j%3)*67,py=y+19+(j/3)*34;
                    tile(g,f,px,py,64,30,labels[j],j<3?CYAN:GOLD);
                    hit(mx,my,px,py,64,30,tooltip,labels[j],tips[j]);
                }
                return y+100;
            }
            case MANA_MAP -> {
                WandHudOverlay.renderGuideMana(g,net.minecraft.client.Minecraft.getInstance(),x+22,y);
                int hx=x+22;
                hit(mx,my,hx+6,y+4,156,12,tooltip,"Spell name and level","Your currently selected spell and its individual level.");
                hit(mx,my,hx+54,y+16,60,10,tooltip,"Mana cost","MP required to cast this spell.");
                hit(mx,my,hx+4,y+25,44,80,tooltip,"Spell XP","Gold gauge: earned XP toward the next spell level.","21 XP remaining in this example.");
                hit(mx,my,hx+50,y+26,68,64,tooltip,"Current mana","40 of 50 MP available in this example.");
                hit(mx,my,hx+120,y+25,44,80,tooltip,"Cooldown / readiness","READY means the cooldown is complete.","You must also have enough mana.");
                hit(mx,my,hx+48,y+91,72,14,tooltip,"Mana regeneration","+5 MP every second in this example.");
                hit(mx,my,hx+21,y+115,126,36,tooltip,"Quick spell list","Six assigned spell slots. Press 1–6 using wand controls.");
                return y+151;
            }
            case XP_MAP -> {
                board(g,x,y,212,92);
                center(g,f,"SUCCESSFUL CAST",x+106,y+7,GOLD);
                String[] labels={"Spell XP","Wand XP","Magic XP"};
                String[] values={"5 XP","5 XP","1+ XP"};
                for(int j=0;j<3;j++){
                    int px=x+6+j*67;
                    g.fill(px+32,y+19,px+33,y+30,GOLD);
                    tile(g,f,px,y+30,64,32,labels[j],j==2?GREEN:CYAN);
                    center(g,f,values[j],px+32,y+70,WHITE);
                    hit(mx,my,px,y+30,64,48,tooltip,labels[j],"Base gain; modifiers can change XP.");
                }
                return y+100;
            }
            default -> { return y; }
        }
    }
    private static void board(GuiGraphics g,int x,int y,int w,int h){
        g.fill(x,y,x+w,y+h,INK); ArcaneUi.border(g,x,y,w,h,0xFF8F69A7);
    }
    private static void panel(GuiGraphics g,Font f,int x,int y,int w,int h,String label,int color){
        g.blit(ATLAS,x,y,w,h,696,0,320,350,1536,1024);
        center(g,f,label,x+w/2,y+5,color);
    }
    private static void center(GuiGraphics g,Font f,String label,int x,int y,int color){
        g.drawString(f,label,x-f.width(label)/2,y,color,false);
    }
    private static void row(GuiGraphics g,Font f,int x,int y,int w,String label,int color){
        g.fill(x,y,x+w,y+13,0xFF31223F); ArcaneUi.border(g,x,y,w,13,0xFF60477D);
        center(g,f,label,x+w/2,y+3,color);
    }
    private static void tile(GuiGraphics g,Font f,int x,int y,int w,int h,String label,int color){
        g.fill(x,y,x+w,y+h,0xFF31223F); ArcaneUi.border(g,x,y,w,h,color);
        center(g,f,label,x+w/2,y+(h-8)/2,color);
    }
    private static void action(GuiGraphics g,int x,int y,int size,int i){
        int[] u={696,824,952,1104};
        g.blit(ATLAS,x,y,size,size,u[i],647,96,96,1536,1024);
    }
    private static void mark(GuiGraphics g,Font f,int x,int y,int n,int color){
        g.fill(x-2,y-2,x+9,y+10,INK);
        center(g,f,Integer.toString(n),x+3,y,color);
    }
    private static void dot(GuiGraphics g,int x,int y,int color){
        g.fill(x-2,y-2,x+3,y+3,color);
    }
    private static void hit(int mx,int my,int x,int y,int w,int h,Consumer<List<Component>> tip,String... lines){
        if(mx>=x&&mx<x+w&&my>=y&&my<y+h)
            tip.accept(java.util.Arrays.stream(lines).map(line -> (Component)Component.literal(line)).toList());
    }
}
