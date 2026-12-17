package com.ourmagic.client;

import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.magic.SpellIngredients;
import com.ourmagic.runic.*;
import com.ourmagic.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public final class AsuranWritingScreen extends Screen {
    private final BlockPos pos;
    private final ItemStack book;
    private ItemStack personal,reference;
    private RunicScriptoriumPattern.Validation study;
    private EditBox input,search;
    private Button select,modeButton,filterButton;
    private final List<Button> words=new ArrayList<>();
    private final List<Button> letters=new ArrayList<>();
    private List<AsuranLanguage.Word> visibleWords=List.of();
    private final List<FormattedCharSequence> preview=new ArrayList<>();
    private boolean recipeMode,personalOnly;
    private int left,top,panel,bodyHeight,wordRows,previewRows,wordOffset,previewOffset,refreshTicks;
    private String draft="",query="";
    private AsuranWritingScreen(BlockPos pos,ItemStack book){
        super(Component.literal("Asuran Writing Desk"));this.pos=pos;this.book=book.copy();
        if(book.hasTag()){
            recipeMode=book.getTag().contains("SelectedAsuranRecipe");
            draft=book.getTag().getString(recipeMode?"SelectedAsuranRecipe":"SelectedAsuran");
        }
    }
    public static void open(BlockPos pos,ItemStack book){Minecraft.getInstance().setScreen(new AsuranWritingScreen(pos,book));}
    @Override protected void init(){
        refreshLibrary();
        panel=Math.min(width-12,480);left=(width-panel)/2;top=5;bodyHeight=height-10;
        int half=(panel-26)/2;
        wordRows=Math.max(1,(bodyHeight-125)/20);
        previewRows=Math.max(1,(bodyHeight-146)/12);
        words.clear();letters.clear();
        modeButton=addRenderableWidget(Button.builder(Component.literal(""),b->{
            recipeMode=!recipeMode;input.setValue("");wordOffset=previewOffset=0;rebuild();
        }).bounds(left+8,top+23,half,20).build());
        filterButton=addRenderableWidget(Button.builder(Component.literal(""),b->{personalOnly=!personalOnly;wordOffset=0;rebuild();}).bounds(left+14+half,top+23,half,20).build());
        input=new EditBox(font,left+8,top+48,panel-16,20,Component.literal("Inscription"));
        input.setMaxLength(256);input.setFilter(s->s.matches("[a-zA-Z0-9_%+@ ]*"));
        input.setValue(draft);input.setResponder(s->{draft=s;previewOffset=0;rebuild();});addRenderableWidget(input);
        search=new EditBox(font,left+8,top+92,half,18,Component.literal("Search known vocabulary"));
        search.setMaxLength(40);search.setValue(query);search.setResponder(s->{query=s;wordOffset=0;rebuild();});addRenderableWidget(search);
        for(int i=0;i<wordRows;i++){
            final int row=i;
            words.add(addRenderableWidget(Button.builder(Component.empty(),b->{
                int index=wordOffset+row;
                if(index<visibleWords.size()&&!recipeMode){
                    String name=visibleWords.get(index).name();
                    input.setValue((input.getValue().strip()+" "+name).strip());
                }
            }).bounds(left+8,top+113+i*20,half,19).build()));
        }
        int cell=(panel-16)/13;
        // Known letter keyboard is kept for manual transcription, on a separate compact row pair.
        if(bodyHeight>=300)for(int i=0;i<26;i++){
            char c=(char)('A'+i);
            letters.add(addRenderableWidget(Button.builder(AsuranManuscriptItem.glyphs(""+c),b->input.insertText(""+c))
                .bounds(left+8+i%13*cell,top+bodyHeight-65+i/13*19,cell-1,18).build()));
        }
        select=addRenderableWidget(Button.builder(Component.literal("Prepare inscription"),b->{
            ModNetwork.CHANNEL.sendToServer(new AsuranSelectionPacket(pos,input.getValue()));onClose();
        }).bounds(left+8,top+bodyHeight-22,panel-16,20).build());
        rebuild();
    }
    private void refreshLibrary(){
        var mc=Minecraft.getInstance();
        personal=(mc.player==null?book:mc.player.getOffhandItem()).copy();
        study=mc.level==null?new RunicScriptoriumPattern.Validation(null,"Study unavailable"):RunicScriptoriumPattern.validate(mc.level,pos);
        reference=mc.level==null?personal.copy():AsuranLibrary.reference(mc.level,study,personal);
    }
    private static boolean knows(ItemStack b,AsuranLanguage.Word w){
        if(GrimoireKnowledge.stage(b,w.key())<3)return false;
        for(char c:w.name().toCharArray())if(GrimoireKnowledge.stage(b,AsuranLanguage.letterKey(c))<3)return false;
        return true;
    }
    private void line(Component text){preview.addAll(font.split(text,Math.max(30,(panel-26)/2-4)));}
    private void info(String text){line(Component.literal(text));}
    private void ingredients(String key){
        var player=Minecraft.getInstance().player;
        for(var req:SpellIngredients.requirementsFor(key)){
            int count=player==null?0:SpellIngredients.count(player.getInventory(),req);
            line(Component.literal(count+"/"+req.count()+" ").append(req.displayName()).withStyle(s->s.withColor(count>=req.count()?0x99EEAA:0xE1BD70)));
        }
    }
    private void rebuild(){
        if(input==null||search==null||select==null)return;
        String q=query.toLowerCase(Locale.ROOT);
        visibleWords=Arrays.stream(AsuranLanguage.Word.values()).filter(w->knows(personalOnly?personal:reference,w))
            .filter(w->w.name().toLowerCase(Locale.ROOT).contains(q)||w.meaning.toLowerCase(Locale.ROOT).contains(q)||w.role.name().toLowerCase(Locale.ROOT).contains(q)).toList();
        int effectiveRows=Math.max(1,wordRows-(letters.isEmpty()?0:2));
        wordOffset=Math.min(wordOffset,Math.max(0,visibleWords.size()-effectiveRows));
        for(int i=0;i<words.size();i++){
            int j=wordOffset+i;Button b=words.get(i);b.visible=i<effectiveRows&&j<visibleWords.size();
            if(b.visible){var w=visibleWords.get(j);b.setMessage(Component.literal(ArcaneUi.fit(font,w.meaning+" / "+w.name()+(knows(personal,w)?" [P]":" [L]"),b.getWidth()-6)));b.active=!recipeMode;}
        }
        for(int i=0;i<letters.size();i++)letters.get(i).active=!recipeMode&&GrimoireKnowledge.stage(reference,AsuranLanguage.letterKey((char)('A'+i)))>=3;
        modeButton.setMessage(Component.literal(recipeMode?"Complete spell":"Asuran grammar"));
        filterButton.setMessage(Component.literal(personalOnly?"Personal only":"Personal + library"));
        preview.clear();
        int tier=study.complete()?study.study().tier():0;
        info(study.complete()?"Scriptorium tier "+tier:"Incomplete Scriptorium");
        String raw=input.getValue();
        var recipe=recipeMode?AsuranSpellRecipe.parse(raw).orElse(null):null;
        var translation=AsuranLibrary.translate(raw,reference);
        var expression=!recipeMode?AsuranLanguage.parse(translation.canonical()).orElse(null):null;
        select.active=false;select.setMessage(Component.literal("Prepare inscription"));
        if(recipeMode){
            if(recipe==null){info("Syntax: payload@shape trigger element [condition]");info("Use + between payloads.");return;}
            boolean known=recipe.known(reference);
            if(known)line(AsuranManuscriptItem.glyphs(recipe.text()));
            else{
                info("Missing spell terminology:");
                for(String term:recipe.terms())if(GrimoireKnowledge.stage(reference,"asuran:recipe:"+term)<3)info(term);
                if(!RunicSpellBindings.knows(reference,new RunicSpellBindings.Binding(recipe.recipe(),recipe.trigger(),0)))info("Original spell not researched");
                boolean missingLetters=false;
                for(char c:recipe.text().toCharArray())if(c>='A'&&c<='Z'&&GrimoireKnowledge.stage(reference,AsuranLanguage.letterKey(c))<3){missingLetters=true;break;}
                if(missingLetters)info("Missing Asuran letters");
            }
            info("Capacity "+recipe.capacity()+" | Tier "+recipe.tier());
            info("Compatible: "+String.join(", ",Arrays.stream(RunicAssembly.values()).filter(recipe::accepts).map(k->k.id).toList()));
            info("Ingredients:");ingredients(recipe.recipe());
            var player=Minecraft.getInstance().player;
            boolean canStudy=RunicSpellBindings.knows(personal,new RunicSpellBindings.Binding(recipe.recipe(),recipe.trigger(),0))&&player!=null&&SpellIngredients.has(player.getInventory(),recipe.recipe());
            select.active=tier>=recipe.tier()&&(known||canStudy);
            if(!known)select.setMessage(Component.literal("Study terminology"));
        }else{
            if(!translation.canonical().isBlank())line(AsuranManuscriptItem.glyphs(translation.canonical()));
            if(!translation.missing().isEmpty())info("Missing translation: "+String.join(", ",translation.missing()));
            else if(expression==null)info("Grammar: element, action, target, modifier");
            else{
                info("Capacity "+expression.capacity()+" | Tier "+expression.tier());
                var compatible=Arrays.stream(RunicAssembly.values()).filter(k->expression.accepts(k)&&(expression.action()==null||RunicSpellBindings.resolve(expression,k)!=null)).toList();
                info("Compatible: "+String.join(", ",compatible.stream().map(k->k.id).toList()));
                if(expression.action()==null)info("Sample: "+expression.tier()+" x "+expression.element().sample.getDescription().getString());
                else{
                    var keys=new LinkedHashSet<String>();
                    for(var k:compatible){var binding=RunicSpellBindings.resolve(expression,k);if(binding!=null)keys.add(binding.recipe());}
                    for(String key:keys){info(key);ingredients(key);}
                }
                select.active=translation.valid()&&expression.known(reference)&&tier>=expression.tier()&&!compatible.isEmpty();
            }
        }
        previewOffset=Math.min(previewOffset,Math.max(0,preview.size()-effectivePreviewRows()));
    }
    private int effectivePreviewRows(){return Math.max(1,previewRows-(letters.isEmpty()?0:3));}
    @Override public void tick(){
        super.tick();input.tick();search.tick();
        if(++refreshTicks%20==0){refreshLibrary();rebuild();}
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){
        int direction=delta>0?-1:1;
        if(x<left+panel/2){wordOffset=Math.max(0,wordOffset+direction);rebuild();}
        else previewOffset=Math.max(0,Math.min(Math.max(0,preview.size()-effectivePreviewRows()),previewOffset+direction));
        return true;
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);ArcaneUi.frame(g,left,top,panel,bodyHeight,0xFFB77BFF);
        g.drawCenteredString(font,title,width/2,top+8,0xFFEBD6FF);
        g.drawString(font,"Vocabulary [P] personal [L] library",left+8,top+78,0xFFEBD6FF,false);
        int right=left+panel/2+5;
        g.drawString(font,"Inscription preview",right,top+78,0xFFEBD6FF,false);
        g.drawString(font,"Scroll either column",right,top+92,0xFFBFA7D8,false);
        for(int i=0;i<effectivePreviewRows()&&previewOffset+i<preview.size();i++)
            g.drawString(font,preview.get(previewOffset+i),right,top+113+i*12,0xFFEBD6FF,false);
        super.render(g,mx,my,partial);
    }
    @Override public boolean isPauseScreen(){return false;}
}
