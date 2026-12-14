package com.ourmagic.client;

import com.ourmagic.magic.creation.CreationSpell;
import com.ourmagic.network.CraftSpellPacket;
import com.ourmagic.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

public final class CreationDesignerScreen extends Screen {
    private final Screen parent;
    private final InteractionHand hand;
    private EditBox recipe;
    public CreationDesignerScreen(Screen parent,InteractionHand hand){super(Component.literal("Creation Spell Designer"));this.parent=parent;this.hand=hand;}
    @Override protected void init(){
        int x=width/2-Math.min(width-20,460)/2,w=Math.min(width-20,460);
        recipe=new EditBox(font,x,height/2-48,w,20,Component.literal("Creation recipe"));
        recipe.setMaxLength(256);
        recipe.setValue("place{block=minecraft:dirt}@4x4{shape=plane,dir=player_facing}@sustain{speed=1,fallback=none}@target");
        addRenderableWidget(recipe);
        addRenderableWidget(Button.builder(Component.literal("Place wall"),b->recipe.setValue("place{block=minecraft:dirt}@4x4{shape=plane,dir=player_facing}@sustain{speed=1,fallback=none}@target")).bounds(x,height/2-22,w/2-2,20).build());
        addRenderableWidget(Button.builder(Component.literal("Dig volume"),b->recipe.setValue("dig{block=all}@-4x4x-4{shape=blob,dir=player_facing}@sustain{speed=1,fallback=health}@target")).bounds(x+w/2,height/2-22,w/2,20).build());
        addRenderableWidget(Button.builder(Component.literal("Craft to wand"),b->craft(CraftSpellPacket.Target.WAND)).bounds(x,height/2+36,w/3-2,20).build());
        addRenderableWidget(Button.builder(Component.literal("Spell paper"),b->craft(CraftSpellPacket.Target.PAPER)).bounds(x+w/3,height/2+36,w/3-2,20).build());
        addRenderableWidget(Button.builder(Component.literal("Grimoire"),b->craft(CraftSpellPacket.Target.GRIMOIRE)).bounds(x+2*w/3,height/2+36,w/3,20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"),b->onClose()).bounds(width/2-50,height/2+62,100,20).build());
    }
    private void craft(CraftSpellPacket.Target target){if(CreationSpell.parse(recipe.getValue())!=null)ModNetwork.CHANNEL.sendToServer(new CraftSpellPacket(hand,recipe.getValue(),target));}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);super.render(g,mx,my,partial);
        g.drawCenteredString(font,title,width/2,height/2-78,0xFFD6B7FF);
        var s=CreationSpell.parse(recipe.getValue());
        g.drawCenteredString(font,s==null?"Invalid recipe":s.volume()+" maximum blocks | "+s.speed()+" blocks/s | "+s.manaCost()+" mana/block",width/2,height/2+5,s==null?0xFFFF7777:0xFF87E8BF);
        g.drawCenteredString(font,"Crafting: 2 amethyst shards + 4 redstone",width/2,height/2+18,0xFFCCCCCC);
    }
    @Override public boolean isPauseScreen(){return false;}
}
