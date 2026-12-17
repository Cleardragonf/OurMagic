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
    private net.minecraft.client.gui.components.EditBox search;
    private net.minecraft.client.gui.components.Button researchButton;
    private int left,top,panelW;
    public GrimoireResearchScreen(ItemStack book,InteractionHand hand){
        super(Component.literal("Arcane Research"));this.book=book.copy();this.hand=hand;
    }
    private List<String> recipes(){
        var keys=new TreeSet<String>();
        if(talismans)keys.addAll(GrimoireKnowledge.talismans());
        else {keys.addAll(GrimoireKnowledge.studiedSpells(book));keys.addAll(SpellRegistry.arcaneKnowledgeRecipes());}
        String query=search==null?"":search.getValue().trim().toLowerCase(java.util.Locale.ROOT);
        return keys.stream().filter(k->k.replace('_',' ').replace('@',' ').contains(query)).toList();
    }
    @Override protected void init(){
        panelW=Math.min(width-12,320);left=(width-panelW)/2;top=Math.max(5,(height-224)/2);
        int tabW=(panelW-32)/5;
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Spells"),b->GrimoireScreen.open(book,hand)).bounds(left+8,top+24,tabW,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Ingredients"),b->{talismans=false;page=0;}).bounds(left+12+tabW,top+24,tabW,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Talismans"),b->{talismans=true;page=0;}).bounds(left+16+2*tabW,top+24,tabW,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Journal"),b->minecraft.setScreen(new GrimoireJournalScreen(book,hand))).bounds(left+20+3*tabW,top+24,tabW,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Travel"),b->minecraft.setScreen(new GrimoireDestinationsScreen(book,hand))).bounds(left+24+4*tabW,top+24,tabW,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Asuran"),b->minecraft.setScreen(new AsuranLexiconScreen(book,hand))).bounds(left+8,top+202,65,16).build());
        search=new net.minecraft.client.gui.components.EditBox(font,left+8,top+48,panelW-16,18,Component.literal("Search research"));
        search.setHint(Component.literal("Search spell or talisman"));
        search.setResponder(value->page=0);
        addRenderableWidget(search);
        researchButton=addRenderableWidget(ArcaneButton.arcane(Component.literal("Select research"),b->selectResearch()).bounds(left+42,top+180,panelW-84,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("<"),b->page=Math.max(0,page-1)).bounds(left+8,top+180,30,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal(">"),b->page=Math.min(Math.max(0,recipes().size()-1),page+1)).bounds(left+panelW-38,top+180,30,20).build());
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);ArcaneUi.frame(g,left,top,panelW,220,0xFFB77BFF);
        g.drawCenteredString(font,"Knowledge of the Arcane",width/2,top+10,0xFFEBD6FF);
        var keys=recipes();
        researchButton.active=!keys.isEmpty();
        if(!keys.isEmpty()){
            page=Math.max(0,Math.min(page,keys.size()-1));
            String key=keys.get(page);
            boolean active=GrimoireKnowledge.target(book).equals((talismans?"talisman:":"spell:")+key);
            researchButton.setMessage(Component.literal(active?"Active research":"Select research"));
            researchButton.active=!active;
            g.drawCenteredString(font,key.replace('_',' ').replace("@"," / "),width/2,top+76,0xFFEBD6FF);
            Component hover=null;
            if(talismans){
                boolean known=GrimoireKnowledge.stage(book,"talisman:"+key)>=3;
                var recipe=minecraft.level==null?null:minecraft.level.getRecipeManager().byKey(new ResourceLocation("ourmagic",key+"_talisman")).orElse(null);
                g.drawCenteredString(font,known?"Recipe discovered":"Undiscovered recipe",width/2,top+89,known?0xFF99EEAA:0xFFC7A0FF);
                if(recipe!=null){
                    var ingredients=com.ourmagic.recipe.HiddenTalismanRecipe.researchIngredients(recipe);
                    for(int i=0;i<Math.min(9,ingredients.size());i++){
                        var choices=ingredients.get(i).getItems();if(choices.length==0)continue;
                        int x=width/2-30+(i%3)*20,y=top+103+(i/3)*20;
                        g.fill(x,y,x+18,y+18,0xFF493554);
                        int stage=GrimoireKnowledge.talismanSlotStage(book,key,i);
                        if(stage>=3)g.renderItem(choices[0],x+1,y+1);else g.drawCenteredString(font,"?",x+9,y+5,stage>0?0xFFE1BD70:0xFFEBD6FF);
                        if(mx>=x&&mx<x+18&&my>=y&&my<y+18)hover=stage>=3?choices[0].getHoverName():Component.literal(GrimoireKnowledge.hint(choices[0].getItem().toString(),stage)+(stage>0?" (Research "+stage+"/3)":""));
                    }
                }
            }else{
                var requirements=SpellIngredients.requirementsFor(key);
                long known=requirements.stream().filter(r->GrimoireKnowledge.discovered(book,key,r)).count();
                g.drawCenteredString(font,known+" / "+requirements.size()+" ingredients discovered",width/2,top+89,0xFFC7A0FF);
                int columns=Math.max(1,(panelW-24)/24);
                for(int i=0;i<requirements.size();i++){
                    var r=requirements.get(i);int stage=GrimoireKnowledge.stage(book,"spell:"+key+":"+r.key());
                    int x=left+12+(i%columns)*24,y=top+106+(i/columns)*24;
                    g.fill(x,y,x+20,y+20,0xFF493554);
                    if(stage>=3){g.renderItem(r.display(),x+2,y+2);g.drawString(font,""+r.count(),x+12,y+12,0xFFFFFFFF);}else g.drawCenteredString(font,"?",x+10,y+6,0xFFEBD6FF);
                    if(mx>=x&&mx<x+20&&my>=y&&my<y+20)hover=stage>=3?r.displayName().copy().append(" x"+r.count()):Component.literal(GrimoireKnowledge.hint(r.key(),stage));
                }
            }
            g.drawCenteredString(font,(page+1)+" / "+keys.size(),width/2,top+205,0xFFEBD6FF);
            super.render(g,mx,my,partial);
            if(hover!=null)g.renderTooltip(font,hover,mx,my);
        }else{g.drawCenteredString(font,"No research entries",width/2,top+80,0xFFEBD6FF);super.render(g,mx,my,partial);}
    }
    private void selectResearch(){
        var keys=recipes();
        if(page<0||page>=keys.size())return;
        String key=keys.get(page);
        if(!GrimoireKnowledge.select(book,talismans,key))return;
        com.ourmagic.network.ModNetwork.CHANNEL.sendToServer(new com.ourmagic.network.GrimoireResearchTargetPacket(hand,talismans,key));
    }
    @Override public boolean isPauseScreen(){return false;}
}
