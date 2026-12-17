package com.ourmagic.client;
import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.runic.*;
import com.ourmagic.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.Locale;

public final class AsuranWritingScreen extends Screen{
    private final BlockPos pos;private final ItemStack book;
    private ItemStack reference;
    private EditBox input;private Button select;private int left,top,panel;
    private AsuranWritingScreen(BlockPos pos,ItemStack book){super(Component.literal("Asuran Writing Desk"));this.pos=pos;this.book=book.copy();}
    public static void open(BlockPos pos,ItemStack book){Minecraft.getInstance().setScreen(new AsuranWritingScreen(pos,book));}
    @Override protected void init(){
        refreshLibrary();
        panel=Math.min(width-12,320);left=(width-panel)/2;top=Math.max(4,(height-218)/2);
        input=new EditBox(font,left+10,top+32,panel-20,20,Component.literal("Asuran expression"));
        input.setMaxLength(128);input.setFilter(s->s.matches("[a-zA-Z0-9_%+@ ]*"));input.setValue(book.hasTag()?(book.getTag().contains("SelectedAsuranRecipe")?book.getTag().getString("SelectedAsuranRecipe"):book.getTag().getString("SelectedAsuran")):"");addRenderableWidget(input);
        int cell=(panel-20)/13;
        for(int i=0;i<26;i++){
            char letter=(char)('A'+i);boolean known=GrimoireKnowledge.stage(reference,AsuranLanguage.letterKey(letter))>=3;
            var button=addRenderableWidget(Button.builder(AsuranManuscriptItem.glyphs(""+letter),b->input.insertText(""+letter)).bounds(left+10+i%13*cell,top+84+i/13*20,cell-1,19).build());
            button.active=known;
        }
        addRenderableWidget(Button.builder(Component.literal("Space"),b->input.insertText(" ")).bounds(left+10,top+126,64,20).build());
        addRenderableWidget(Button.builder(Component.literal("Erase"),b->input.deleteChars(-1)).bounds(left+78,top+126,64,20).build());
        select=addRenderableWidget(Button.builder(Component.literal("Prepare inscription"),b->{
            ModNetwork.CHANNEL.sendToServer(new AsuranSelectionPacket(pos,input.getValue()));onClose();
        }).bounds(left+10,top+186,panel-20,20).build());
    }
    private int refreshTicks;
    private void refreshLibrary(){
        var level=Minecraft.getInstance().level;
        var player=Minecraft.getInstance().player;
        var current=player==null?book:player.getOffhandItem();
        reference=level==null?current.copy():AsuranLibrary.reference(level,RunicScriptoriumPattern.validate(level,pos),current);
    }
    @Override public void tick(){
        super.tick();input.tick();
        if(++refreshTicks%20==0)refreshLibrary();
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);ArcaneUi.frame(g,left,top,panel,216,0xFFB77BFF);
        g.drawCenteredString(font,"Asuran Writing Desk",width/2,top+12,0xFFEBD6FF);
        String text=input.getValue().toUpperCase(Locale.ROOT);
        var translation=AsuranLibrary.translate(text,reference);
        var expression=AsuranLanguage.parse(translation.canonical()).orElse(null);
        var recipe=AsuranSpellRecipe.parse(text).orElse(null);
        select.active=recipe!=null||expression!=null&&expression.known(reference);
        g.drawCenteredString(font,AsuranManuscriptItem.glyphs(recipe==null?translation.canonical():(recipe.known(reference)?recipe.text():"?")),width/2,top+62,0xFFDDBBFF);
        String state=recipe==null&&!translation.missing().isEmpty()?"Missing translation: "+String.join(", ",translation.missing()):recipe!=null?(recipe.known(reference)?"Prepare complete spell":"Study spell terminology"):expression==null?"Incomplete or invalid grammar":!expression.known(reference)?"Undiscovered language":expression.meaning();
        g.drawCenteredString(font,state,width/2,top+151,select.active?0xFF99EEAA:0xFFE1BD70);
        if(recipe!=null)g.drawCenteredString(font,"Capacity "+recipe.capacity()+" | Study tier "+recipe.tier(),width/2,top+166,0xFFEBD6FF);
        else if(expression!=null)g.drawCenteredString(font,"Capacity "+expression.capacity()+" | Study tier "+expression.tier(),width/2,top+166,0xFFEBD6FF);
        super.render(g,mx,my,partial);
    }
    @Override public boolean isPauseScreen(){return false;}
}
