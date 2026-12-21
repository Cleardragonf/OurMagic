package com.ourmagic.client;

import com.ourmagic.ui.PreparationCounterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class PreparationCounterScreen extends AbstractContainerScreen<PreparationCounterMenu> {
    public PreparationCounterScreen(PreparationCounterMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);
        imageWidth=176;imageHeight=166;
    }
    @Override protected void init(){
        super.init();
        addRenderableWidget(Button.builder(Component.literal("Prepare"),button->{
            if(minecraft!=null && minecraft.gameMode!=null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);
        }).bounds(leftPos+94,topPos+54,72,20).build());
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xFFBCA885);
        g.fill(leftPos+4,topPos+4,leftPos+172,topPos+79,0xFFDACBAA);
        g.fill(leftPos+4,topPos+81,leftPos+172,topPos+163,0xFFDACBAA);
        for(int i=0;i<9;i++){
            int x=leftPos+29+(i%3)*18,y=topPos+16+(i/3)*18;
            g.fill(x,y,x+18,y+18,0xFF75634A);
            g.fill(x+1,y+1,x+17,y+17,0xFFEEE4CC);
        }
        g.drawString(font,Component.literal("Ingredients"),leftPos+28,topPos+6,0x55432E,false);
        g.drawString(font,Component.literal("Result"),leftPos+118,topPos+15,0x55432E,false);
        ItemStack preview=menu.preview();
        if(!preview.isEmpty())g.renderItem(preview,leftPos+120,topPos+29);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++){
            int x=leftPos+7+col*18,y=topPos+83+row*18;
            g.fill(x,y,x+18,y+18,0xFF75634A);
            g.fill(x+1,y+1,x+17,y+17,0xFFEEE4CC);
        }
        for(int col=0;col<9;col++){
            int x=leftPos+7+col*18,y=topPos+141;
            g.fill(x,y,x+18,y+18,0xFF75634A);
            g.fill(x+1,y+1,x+17,y+17,0xFFEEE4CC);
        }
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        renderBackground(g);super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);
    }
}
