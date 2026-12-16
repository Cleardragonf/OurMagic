package com.ourmagic.client;

import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.magic.SpellIngredients;
import com.ourmagic.magic.SpellRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import java.util.List;
import java.util.TreeSet;

public final class GrimoireResearchScreen extends Screen {
    private final ItemStack book;
    private final InteractionHand hand;
    private boolean talismans;
    private int page;
    private int left,top,panelW;
    public GrimoireResearchScreen(ItemStack book,InteractionHand hand){
        super(Component.literal("Arcane Research"));this.book=book.copy();this.hand=hand;
    }
    private List<String> recipes(){
        if(talismans)return GrimoireKnowledge.talismans();
        var keys=new TreeSet<String>(GrimoireKnowledge.studiedSpells(book));
        keys.addAll(SpellRegistry.arcaneKnowledgeRecipes());
        return List.copyOf(keys);
    }
    @Override protected void init(){
        panelW=Math.min(width-12,320);left=(width-panelW)/2;top=Math.max(5,(height-180)/2);
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Spells"),b->GrimoireScreen.open(book,hand)).bounds(left+8,top+24,58,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Ingredients"),b->{talismans=false;page=0;}).bounds(left+70,top+24,90,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Talismans"),b->{talismans=true;page=0;}).bounds(left+164,top+24,80,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("<"),b->page=Math.max(0,page-1)).bounds(left+8,top+150,30,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal(">"),b->page=Math.min(Math.max(0,recipes().size()-1),page+1)).bounds(left+panelW-38,top+150,30,20).build());
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);ArcaneUi.frame(g,left,top,panelW,178,0xFFB77BFF);
        g.drawCenteredString(font,"Knowledge of the Arcane",width/2,top+10,0xFFEBD6FF);
        var keys=recipes();
        if(!keys.isEmpty()){
            page=Math.max(0,Math.min(page,keys.size()-1));
            String key=keys.get(page);
            g.drawCenteredString(font,key.replace('_',' ').replace("@"," / "),width/2,top+52,0xFFEBD6FF);
            Component hover=null;
            if(talismans){
                boolean known=GrimoireKnowledge.stage(book,"talisman:"+key)>=3;
                var recipe=minecraft.level==null?null:minecraft.level.getRecipeManager().byKey(new ResourceLocation("ourmagic",key+"_talisman")).orElse(null);
                g.drawCenteredString(font,known?"Recipe discovered":"Undiscovered recipe",width/2,top+65,known?0xFF99EEAA:0xFFC7A0FF);
                if(recipe!=null){
                    var ingredients=recipe.getIngredients();
                    for(int i=0;i<Math.min(9,ingredients.size());i++){
                        var choices=ingredients.get(i).getItems();if(choices.length==0)continue;
                        int x=width/2-30+(i%3)*20,y=top+79+(i/3)*20;
                        g.fill(x,y,x+18,y+18,0xFF493554);
                        int stage=GrimoireKnowledge.talismanSlotStage(book,key,i);
                        if(stage>=3)g.renderItem(choices[0],x+1,y+1);else g.drawCenteredString(font,"?",x+9,y+5,stage>0?0xFFE1BD70:0xFFEBD6FF);
                        if(mx>=x&&mx<x+18&&my>=y&&my<y+18)hover=stage>=3?choices[0].getHoverName():Component.literal(GrimoireKnowledge.hint(choices[0].getItem().toString(),stage)+(stage>0?" (Research "+stage+"/3)":""));
                    }
                }
            }else{
                var requirements=SpellIngredients.requirementsFor(key);
                long known=requirements.stream().filter(r->GrimoireKnowledge.discovered(book,key,r)).count();
                g.drawCenteredString(font,known+" / "+requirements.size()+" ingredients discovered",width/2,top+65,0xFFC7A0FF);
                int columns=Math.max(1,(panelW-24)/24);
                for(int i=0;i<requirements.size();i++){
                    var r=requirements.get(i);int stage=GrimoireKnowledge.stage(book,"spell:"+key+":"+r.key());
                    int x=left+12+(i%columns)*24,y=top+82+(i/columns)*24;
                    g.fill(x,y,x+20,y+20,0xFF493554);
                    if(stage>=3){g.renderItem(r.display(),x+2,y+2);g.drawString(font,""+r.count(),x+12,y+12,0xFFFFFFFF);}else g.drawCenteredString(font,"?",x+10,y+6,0xFFEBD6FF);
                    if(mx>=x&&mx<x+20&&my>=y&&my<y+20)hover=stage>=3?r.displayName().copy().append(" x"+r.count()):Component.literal(GrimoireKnowledge.hint(r.key(),stage));
                }
            }
            g.drawCenteredString(font,(page+1)+" / "+keys.size(),width/2,top+156,0xFFEBD6FF);
            super.render(g,mx,my,partial);
            if(hover!=null)g.renderTooltip(font,hover,mx,my);
        }else{g.drawCenteredString(font,"No research entries",width/2,top+80,0xFFEBD6FF);super.render(g,mx,my,partial);}
    }
    @Override public boolean isPauseScreen(){return false;}
}
