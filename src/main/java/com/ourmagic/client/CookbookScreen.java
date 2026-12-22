package com.ourmagic.client;

import com.ourmagic.recipe.*;
import com.ourmagic.recipe.SmokingRecipe;
import com.ourmagic.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import java.util.*;

public final class CookbookScreen extends Screen {
    private static final int W=320,H=236,ROWS=7;
    private int left,top,category,offset,mealGroup;
    private Button groupButton,backButton,guideButton;
    private boolean guide,journal;
    private int journalFilter;
    private boolean masteryLoaded;
    private net.minecraft.nbt.CompoundTag mastery=new net.minecraft.nbt.CompoundTag();
    private Button journalButton,filterButton;
    private static final String[] FILTERS={"all","discovered","undiscovered","mastered","near_rank","experiments"};
    public static void acceptMastery(net.minecraft.nbt.CompoundTag data){if(Minecraft.getInstance().screen instanceof CookbookScreen screen){screen.mastery=data.copy();screen.masteryLoaded=true;screen.refresh();}}
    private com.ourmagic.cooking.CulinaryMastery.Stats stats(Recipe<?> recipe){return com.ourmagic.cooking.CulinaryMastery.stats(mastery,recipe.getId());}
    private List<String> experiments=List.of();
    private String selectedExperiment;
    private boolean experimentView(){return journal&&journalFilter==5;}
    private int rowCount(){return experimentView()?experiments.size():recipes.size();}
    private Component experimentName(String key){return com.ourmagic.cooking.ExperimentalCuisine.ingredientNames(mastery.getCompound(key).getList(com.ourmagic.cooking.ExperimentalCuisine.INGREDIENTS,8));}
    private boolean eligible(Recipe<?> r){return (r instanceof PotRecipe||r instanceof FryingRecipe||r instanceof BakingRecipe||r instanceof SmokingRecipe||r instanceof CulinaryProcessingRecipe)&&output(r).isEdible();}
    private boolean journalMatches(Recipe<?> r){if(!eligible(r))return false;var st=stats(r);return switch(journalFilter){case 1->st.discovered();case 2->!st.discovered();case 3->st.rank()==com.ourmagic.cooking.CulinaryMastery.Rank.GRANDMASTER;case 4->st.discovered()&&remaining(r)<=10;default->true;};}
    private int remaining(Recipe<?> r){var st=stats(r);var ranks=com.ourmagic.cooking.CulinaryMastery.Rank.values();return st.rank().ordinal()+1>=ranks.length?Integer.MAX_VALUE:ranks[st.rank().ordinal()+1].threshold-st.successes();}
    private final Map<net.minecraft.world.item.Item,List<Recipe<?>>> preparationIndex=new HashMap<>();
    private record Page(int category,int group,int offset,String query,Recipe<?> recipe){}
    private final Deque<Page> history=new ArrayDeque<>();
    private static final String[] GROUPS={"all","hearty","bakery","desserts"};
    private static final Set<String> BAKERY=Set.of("garlic_bread","herb_rolls","pumpkin_bread","honey_toast");
    private static final Set<String> DESSERTS=Set.of("fruit_pastry","apple_crumble","cherry_pie","peach_cobbler","berry_pastry");
    private EditBox search;
    private List<Recipe<?>> recipes=List.of();
    private Recipe<?> selected;
    private final List<Button> entries=new ArrayList<>();
    private static final String[] TABS={"preparation","boiling","frying","meals","magical"};
    public CookbookScreen(){super(Component.translatable("screen.ourmagic.cookbook"));}
    public static void open(){Minecraft.getInstance().setScreen(new CookbookScreen());}
    private static Component tr(String key,Object... args){return Component.translatable("screen.ourmagic.cookbook."+key,args);}
    @Override protected void init(){
        String previous=search==null?"":search.getValue();
        left=(width-W)/2;top=(height-H)/2;entries.clear();
        for(int i=0;i<TABS.length;i++){final int tab=i;addRenderableWidget(Button.builder(tr(TABS[i]),b->{category=tab;guide=false;journal=false;offset=0;selected=null;refresh();}).bounds(left+5+i*62,top+18,60,20).build());}
        search=new EditBox(font,left+8,top+43,W-16,18,tr("search"));
        search.setMaxLength(80);search.setValue(previous);search.setResponder(s->{offset=0;selected=null;refresh();});addRenderableWidget(search);
        for(int i=0;i<ROWS;i++){final int row=i;entries.add(addRenderableWidget(Button.builder(Component.empty(),b->{int index=offset+row;if(experimentView()){if(index<experiments.size())selectedExperiment=experiments.get(index);}else if(index<recipes.size())selected=recipes.get(index);}).bounds(left+8,top+65+i*17,132,16).build()));}
        addRenderableWidget(Button.builder(Component.literal("<"),b->{offset=Math.max(0,offset-ROWS);updateRows();}).bounds(left+8,top+185,25,16).build());
        addRenderableWidget(Button.builder(Component.literal(">"),b->{offset=Math.min(Math.max(0,rowCount()-ROWS),offset+ROWS);updateRows();}).bounds(left+115,top+185,25,16).build());
        groupButton=addRenderableWidget(Button.builder(tr(GROUPS[mealGroup]),b->{mealGroup=(mealGroup+1)%GROUPS.length;offset=0;selected=null;refresh();}).bounds(left+8,top+205,132,18).build());
        backButton=addRenderableWidget(Button.builder(tr("back"),b->goBack()).bounds(left+151,top+210,70,18).build());
        guideButton=addRenderableWidget(Button.builder(tr("seasoning_guide"),b->{guide=!guide;journal=false;refresh();}).bounds(left+224,top+210,90,18).build());
        journalButton=addRenderableWidget(Button.builder(tr("journal"),b->{journal=!journal;guide=false;offset=0;selected=null;refresh();if(journal)requestMastery();}).bounds(left+35,top+185,76,16).build());
        filterButton=addRenderableWidget(Button.builder(tr(FILTERS[journalFilter]),b->{journalFilter=(journalFilter+1)%FILTERS.length;offset=0;refresh();}).bounds(left+8,top+205,132,18).build());
        refresh();
        requestMastery();
    }
    private void requestMastery(){if(minecraft!=null&&minecraft.getConnection()!=null)com.ourmagic.network.ModNetwork.CHANNEL.sendToServer(new com.ourmagic.network.CulinaryQueryPacket());}
    private int recipeCategory(Recipe<?> recipe){
        if(output(recipe).getItem() instanceof com.ourmagic.item.MagicalMealItem||output(recipe).getItem() instanceof com.ourmagic.item.ManaMealItem)return 4;
        if(recipe instanceof CuttingRecipe||recipe instanceof PreparationRecipe||recipe instanceof CulinaryProcessingRecipe)return 0;
        if(recipe instanceof PotRecipe)return 1;
        if(recipe instanceof FryingRecipe)return 2;
        if(recipe instanceof BakingRecipe||recipe instanceof SmokingRecipe)return 3;
        if(recipe.getType()==RecipeType.CRAFTING && recipe.getId().getNamespace().equals("ourmagic") && recipe.getId().getPath().startsWith("cooking/") && output(recipe).isEdible())return 3;
        return -1;
    }
    private boolean groupMatches(Recipe<?> recipe){
        String path=recipe.getId().getPath();String name=path.substring(path.lastIndexOf('/')+1);
        return mealGroup==0 || (mealGroup==1&&!BAKERY.contains(name)&&!DESSERTS.contains(name)) || (mealGroup==2&&BAKERY.contains(name)) || (mealGroup==3&&DESSERTS.contains(name));
    }
    private Recipe<?> preparation(ItemStack stack){
        if(minecraft==null||minecraft.level==null||stack.isEmpty())return null;
        return preparationIndex.getOrDefault(stack.getItem(),List.of()).stream()
            .filter(r->r!=selected && ItemStack.isSameItemSameTags(output(r),stack))
            .sorted(Comparator.comparingInt((Recipe<?> r)->recipeCategory(r)).thenComparing(r->r.getId().toString())).findFirst().orElse(null);
    }
    private void openPreparation(Recipe<?> recipe){
        if(history.size()>=32)history.removeLast();
        history.push(new Page(category,mealGroup,offset,search.getValue(),selected));
        category=recipeCategory(recipe);mealGroup=0;search.setValue("");offset=0;selected=recipe;refresh();
        int index=recipes.indexOf(recipe);if(index>=0){offset=Math.min(index,Math.max(0,recipes.size()-ROWS));updateRows();}
    }
    private void goBack(){
        if(history.isEmpty())return;
        Page p=history.pop();category=p.category();mealGroup=p.group();search.setValue(p.query());offset=p.offset();selected=p.recipe();refresh();
    }
    private ItemStack ingredientAt(double mx,double my){
        if(selected==null)return ItemStack.EMPTY;
        int index=0;
        for(Ingredient ingredient:selected.getIngredients()){
            ItemStack[] options=ingredient.getItems();if(options.length==0)continue;
            int ix=left+151+(index%7)*19,iy=top+67+94+(index/7)*19;index++;
            if(mx>=ix&&mx<ix+16&&my>=iy&&my<iy+16)return options[(int)((System.currentTimeMillis()/1500)%options.length)];
        }
        return ItemStack.EMPTY;
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button==0&&!guide&&!journal){Recipe<?> recipe=preparation(ingredientAt(mx,my));if(recipe!=null){openPreparation(recipe);return true;}}
        return super.mouseClicked(mx,my,button);
    }
    private ItemStack output(Recipe<?> recipe){return recipe.getResultItem(minecraft.level.registryAccess());}
    private void refresh(){
        if(minecraft==null||minecraft.level==null)return;
        preparationIndex.clear();
        for(Recipe<?> r:minecraft.level.getRecipeManager().getRecipes())if(recipeCategory(r)>=0&&!output(r).isEmpty())preparationIndex.computeIfAbsent(output(r).getItem(),k->new ArrayList<>()).add(r);
        String query=search.getValue().toLowerCase(Locale.ROOT).trim();
        if(experimentView()){
            experiments=mastery.getAllKeys().stream().filter(k->k.startsWith("ourmagic:experiment/"))
                .filter(k->experimentName(k).getString().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing((String k)->experimentName(k).getString()).thenComparing(k->k)).toList();
            if(!experiments.contains(selectedExperiment))selectedExperiment=experiments.isEmpty()?null:experiments.get(0);
            offset=Math.min(offset,Math.max(0,experiments.size()-ROWS));updateRows();return;
        }
        List<Recipe<?>> all=new ArrayList<>();
        for(Recipe<?> recipe:minecraft.level.getRecipeManager().getRecipes()){
            boolean match=journal?journalMatches(recipe):recipeCategory(recipe)==category && (category!=3||groupMatches(recipe));
            if(!match)continue;
            ItemStack result=output(recipe);
            if(result.isEmpty())continue;
            if(result.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)||recipe.getId().toString().contains(query)||recipe.getIngredients().stream().flatMap(i->java.util.Arrays.stream(i.getItems())).anyMatch(s->s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)))all.add(recipe);
        }
        all.sort(Comparator.comparing((Recipe<?> x)->output(x).getHoverName().getString()).thenComparing(x->x.getId().toString()));
        if(journal&&journalFilter==4)all.sort(Comparator.comparingInt(this::remaining));
        recipes=all;offset=Math.min(offset,Math.max(0,recipes.size()-ROWS));
        if(!recipes.contains(selected))selected=recipes.isEmpty()?null:recipes.get(0);
        updateRows();
    }
    private void updateRows(){
        if(groupButton!=null){groupButton.visible=!journal&&category==3;groupButton.setMessage(tr(GROUPS[mealGroup]));}
        if(filterButton!=null){filterButton.visible=journal;filterButton.setMessage(tr(FILTERS[journalFilter]));}
        if(backButton!=null)backButton.active=!journal&&!history.isEmpty();
        for(int i=0;i<entries.size();i++){Button b=entries.get(i);int index=offset+i;b.visible=index<rowCount();if(b.visible){String name=experimentView()?experimentName(experiments.get(index)).getString():(journal&&stats(recipes.get(index)).discovered()?"+ ":"")+output(recipes.get(index)).getHoverName().getString();b.setMessage(Component.literal(font.plainSubstrByWidth(name,122)));}}
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){
        if(x>=left&&x<left+145&&y>=top+65&&y<top+185){offset=Math.max(0,Math.min(Math.max(0,rowCount()-ROWS),offset+(delta>0?-1:1)));updateRows();return true;}
        return super.mouseScrolled(x,y,delta);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        g.fill(left,top,left+W,top+H,0xff503923);
        g.fill(left+3,top+3,left+W-3,top+H-3,0xffe8d6ad);
        g.drawCenteredString(font,title,left+W/2,top+6,0xff503923);
        g.fill(left+144,top+64,left+145,top+230,0xffad9368);
        super.render(g,mx,my,partial);
        if(journal){renderJournal(g);return;}
        if(guide){
            int gx=left+151,gy=top+70;
            g.drawString(font,tr("seasoning_guide"),gx,gy,0xff503923,false);
            String[] herbs={"basil","rosemary","mint","garlic","ginger","chili"};
            for(int i=0;i<herbs.length;i++)g.drawString(font,font.plainSubstrByWidth(Component.translatable("tooltip.ourmagic.seasoning."+herbs[i]).getString(),160),gx,gy+15+i*13,0xff503923,false);
            g.drawString(font,tr("seasoning_cost"),gx,gy+100,0xff503923,false);
            g.drawString(font,tr("seasoning_once"),gx,gy+112,0xff503923,false);
            return;
        }
        if(selected==null){g.drawString(font,tr("empty"),left+151,top+70,0xff503923,false);return;}
        ItemStack result=output(selected);
        int x=left+151,y=top+67;
        g.renderItem(result,x,y);
        g.drawString(font,font.plainSubstrByWidth(result.getHoverName().getString(),115),x+20,y+4,0xff503923,false);
        ItemStack station=selected instanceof CulinaryProcessingRecipe processing?new ItemStack(switch(processing.station()){case MILL->ModItems.GRAIN_MILL.get();case MORTAR->ModItems.MORTAR_AND_PESTLE.get();case MIXER->ModItems.MIXING_BOWL.get();case CROCK->ModItems.AGING_CROCK.get();}):selected instanceof PreparationRecipe?new ItemStack(ModItems.PREPARATION_COUNTER.get()):selected instanceof BakingRecipe?new ItemStack(ModItems.BAKING_OVEN.get()):selected instanceof SmokingRecipe?new ItemStack(ModItems.SMOKEHOUSE.get()):selected instanceof CuttingRecipe?new ItemStack(ModItems.CUTTING_BOARD.get()):selected instanceof PotRecipe?new ItemStack(ModItems.COOKING_POT.get()):selected instanceof FryingRecipe?new ItemStack(ModItems.SKILLET.get()):new ItemStack(Items.CRAFTING_TABLE);
        g.drawString(font,font.plainSubstrByWidth(tr("station",station.getHoverName()).getString(),160),x,y+22,0xff503923,false);
        int ticks=selected instanceof CulinaryProcessingRecipe a?a.ticks():selected instanceof BakingRecipe b?b.ticks():selected instanceof SmokingRecipe s?s.ticks():selected instanceof PotRecipe p?p.ticks():selected instanceof FryingRecipe?160:0;
        int yield=selected instanceof PotRecipe p?p.portions():result.getCount();
        g.drawString(font,tr("time",ticks/20.0),x,y+34,0xff503923,false);
        g.drawString(font,tr("yield",yield),x,y+46,0xff503923,false);
        var food=result.getItem().getFoodProperties(result,null);
        if(food!=null){g.drawString(font,tr("hunger",food.getNutrition()),x,y+58,0xff503923,false);g.drawString(font,tr("saturation",String.format(Locale.ROOT,"%.1f",food.getNutrition()*food.getSaturationModifier()*2)),x,y+70,0xff503923,false);}
        g.drawString(font,tr("ingredients"),x,y+82,0xff503923,false);
        ItemStack hover=ItemStack.EMPTY;
        int index=0;
        for(Ingredient ingredient:selected.getIngredients()){
            ItemStack[] options=ingredient.getItems();if(options.length==0)continue;
            int ix=x+(index%7)*19,iy=y+94+(index/7)*19;index++;
            ItemStack item=options[(int)((System.currentTimeMillis()/1500)%options.length)];
            if(preparation(item)!=null)g.fill(ix-1,iy-1,ix+17,iy+17,0xffb79c62);
            g.renderItem(item,ix,iy);
            if(mx>=ix&&mx<ix+16&&my>=iy&&my<iy+16)hover=item;
        }
        if(com.ourmagic.cooking.MealSeasoning.isCompatible(result))g.drawString(font,tr("seasonable"),x,y+113,0xff503923,false);
        if(selected instanceof PotRecipe)g.drawString(font,tr("bowl"),x,y+125,0xff503923,false);
        if(selected instanceof CuttingRecipe)g.drawString(font,tr("knife"),x,y+122,0xff503923,false);
        if(mx>=x&&mx<x+16&&my>=y&&my<y+16)hover=result;
        if(!hover.isEmpty())g.renderTooltip(font,hover,mx,my);
        if(preparation(ingredientAt(mx,my))!=null)g.drawString(font,tr("click_preparation"),left+151,top+199,0xff503923,false);
    }
    private void renderJournal(GuiGraphics g){
        int x=left+151,y=top+68,c=0xff503923;
        if(!masteryLoaded){g.drawString(font,tr("journal_loading"),x,y,c,false);return;}
        if(experimentView()){
            if(selectedExperiment==null){g.drawString(font,tr("experiment_empty"),x,y,c,false);return;}
            var key=net.minecraft.resources.ResourceLocation.tryParse(selectedExperiment);
            if(key==null)return;
            var st=com.ourmagic.cooking.CulinaryMastery.stats(mastery,key);
            var ingredients=mastery.getCompound(selectedExperiment).getList(com.ourmagic.cooking.ExperimentalCuisine.INGREDIENTS,8);
            g.drawString(font,tr("experiments"),x,y,c,false);
            for(int i=0;i<Math.min(3,ingredients.size());i++){
                var id=net.minecraft.resources.ResourceLocation.tryParse(ingredients.getString(i));if(id==null)continue;
                var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(id);if(item==null)continue;
                ItemStack stack=new ItemStack(item);g.renderItem(stack,x,y+14+i*18);g.drawString(font,font.plainSubstrByWidth(stack.getHoverName().getString(),137),x+19,y+18+i*18,c,false);
            }
            g.drawString(font,Component.translatable("rank.ourmagic.culinary."+st.rank().name().toLowerCase(Locale.ROOT)),x,y+70,c,false);
            g.drawString(font,tr("journal_success",st.successes()),x,y+83,c,false);
            g.drawString(font,tr("journal_failure",st.failures()),x,y+96,c,false);
            g.drawString(font,tr("journal_best",st.discovered()?Component.translatable("quality.ourmagic.culinary."+st.best().name().toLowerCase(Locale.ROOT)):tr("undiscovered")),x,y+109,c,false);
            return;
        }
        if(selected==null){g.drawString(font,tr("empty"),x,y,c,false);return;}
        var st=stats(selected);var rank=st.rank();
        g.renderItem(output(selected),x,y);
        g.drawString(font,font.plainSubstrByWidth(output(selected).getHoverName().getString(),135),x+19,y+4,c,false);
        g.drawString(font,Component.translatable("rank.ourmagic.culinary."+rank.name().toLowerCase(Locale.ROOT)),x,y+20,c,false);
        g.drawString(font,tr("journal_success",st.successes()),x,y+32,c,false);
        g.drawString(font,tr("journal_failure",st.failures()),x,y+44,c,false);
        g.drawString(font,tr("journal_best",st.discovered()?Component.translatable("quality.ourmagic.culinary."+st.best().name().toLowerCase(Locale.ROOT)):tr("undiscovered")),x,y+56,c,false);
        int rem=remaining(selected);
        g.drawString(font,rem==Integer.MAX_VALUE?tr("mastered"):tr("journal_next",rem),x,y+68,c,false);
        int span=rem==Integer.MAX_VALUE?1:st.successes()+rem-rank.threshold;
        int progress=rem==Integer.MAX_VALUE?156:156*(st.successes()-rank.threshold)/Math.max(1,span);
        g.fill(x,y+80,x+156,y+86,0xffad9368);g.fill(x,y+80,x+progress,y+86,0xff638b55);
        int[] odds={rank.ruined,rank.normal,rank.fine,rank.excellent,rank.masterwork};
        String[] names={"ruined","normal","fine","excellent","masterwork"};
        for(int i=0;i<odds.length;i++)g.drawString(font,Component.translatable("quality.ourmagic.culinary."+names[i]).append(": "+odds[i]+"%"),x,y+90+i*10,c,false);
    }
    @Override public boolean isPauseScreen(){return false;}
}
