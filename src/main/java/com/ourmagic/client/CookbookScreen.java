package com.ourmagic.client;

import com.ourmagic.recipe.*;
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
    private static final int W=300,H=206,ROWS=7;
    private int left,top,category,offset;
    private EditBox search;
    private List<Recipe<?>> recipes=List.of();
    private Recipe<?> selected;
    private final List<Button> entries=new ArrayList<>();
    private static final String[] TABS={"preparation","boiling","frying","meals"};
    public CookbookScreen(){super(Component.translatable("screen.ourmagic.cookbook"));}
    public static void open(){Minecraft.getInstance().setScreen(new CookbookScreen());}
    private static Component tr(String key,Object... args){return Component.translatable("screen.ourmagic.cookbook."+key,args);}
    @Override protected void init(){
        String previous=search==null?"":search.getValue();
        left=(width-W)/2;top=(height-H)/2;entries.clear();
        for(int i=0;i<4;i++){final int tab=i;addRenderableWidget(Button.builder(tr(TABS[i]),b->{category=tab;offset=0;selected=null;refresh();}).bounds(left+5+i*73,top+18,71,20).build());}
        search=new EditBox(font,left+8,top+43,W-16,18,tr("search"));
        search.setMaxLength(80);search.setValue(previous);search.setResponder(s->{offset=0;selected=null;refresh();});addRenderableWidget(search);
        for(int i=0;i<ROWS;i++){final int row=i;entries.add(addRenderableWidget(Button.builder(Component.empty(),b->{int index=offset+row;if(index<recipes.size())selected=recipes.get(index);}).bounds(left+8,top+65+i*17,132,16).build()));}
        addRenderableWidget(Button.builder(Component.literal("<"),b->{offset=Math.max(0,offset-ROWS);updateRows();}).bounds(left+8,top+185,25,16).build());
        addRenderableWidget(Button.builder(Component.literal(">"),b->{offset=Math.min(Math.max(0,recipes.size()-ROWS),offset+ROWS);updateRows();}).bounds(left+115,top+185,25,16).build());
        refresh();
    }
    private ItemStack output(Recipe<?> recipe){return recipe.getResultItem(minecraft.level.registryAccess());}
    private void refresh(){
        if(minecraft==null||minecraft.level==null)return;
        String query=search.getValue().toLowerCase(Locale.ROOT).trim();
        List<Recipe<?>> all=new ArrayList<>();
        for(Recipe<?> recipe:minecraft.level.getRecipeManager().getRecipes()){
            boolean match=switch(category){
                case 0 -> recipe instanceof CuttingRecipe;
                case 1 -> recipe instanceof PotRecipe;
                case 2 -> recipe instanceof FryingRecipe;
                default -> recipe.getType()==RecipeType.CRAFTING && recipe.getId().getNamespace().equals("ourmagic") && recipe.getId().getPath().startsWith("cooking/") && output(recipe).isEdible();
            };
            if(!match)continue;
            ItemStack result=output(recipe);
            if(result.isEmpty())continue;
            if(result.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)||recipe.getId().toString().contains(query)||recipe.getIngredients().stream().flatMap(i->java.util.Arrays.stream(i.getItems())).anyMatch(s->s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)))all.add(recipe);
        }
        all.sort(Comparator.comparing((Recipe<?> x)->output(x).getHoverName().getString()).thenComparing(x->x.getId().toString()));
        recipes=all;offset=Math.min(offset,Math.max(0,recipes.size()-ROWS));
        if(!recipes.contains(selected))selected=recipes.isEmpty()?null:recipes.get(0);
        updateRows();
    }
    private void updateRows(){
        for(int i=0;i<entries.size();i++){Button b=entries.get(i);int index=offset+i;b.visible=index<recipes.size();if(b.visible)b.setMessage(Component.literal(font.plainSubstrByWidth(output(recipes.get(index)).getHoverName().getString(),122)));}
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){
        if(x>=left&&x<left+145&&y>=top+65&&y<top+185){offset=Math.max(0,Math.min(Math.max(0,recipes.size()-ROWS),offset+(delta>0?-1:1)));updateRows();return true;}
        return super.mouseScrolled(x,y,delta);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        g.fill(left,top,left+W,top+H,0xff503923);
        g.fill(left+3,top+3,left+W-3,top+H-3,0xffe8d6ad);
        g.drawCenteredString(font,title,left+W/2,top+6,0xff503923);
        g.fill(left+144,top+64,left+145,top+201,0xffad9368);
        super.render(g,mx,my,partial);
        if(selected==null){g.drawString(font,tr("empty"),left+151,top+70,0xff503923,false);return;}
        ItemStack result=output(selected);
        int x=left+151,y=top+67;
        g.renderItem(result,x,y);
        g.drawString(font,font.plainSubstrByWidth(result.getHoverName().getString(),115),x+20,y+4,0xff503923,false);
        ItemStack station=selected instanceof CuttingRecipe?new ItemStack(ModItems.CUTTING_BOARD.get()):selected instanceof PotRecipe?new ItemStack(ModItems.COOKING_POT.get()):selected instanceof FryingRecipe?new ItemStack(ModItems.SKILLET.get()):new ItemStack(Items.CRAFTING_TABLE);
        g.drawString(font,tr("station",station.getHoverName()),x,y+22,0xff503923,false);
        int ticks=selected instanceof PotRecipe p?p.ticks():selected instanceof FryingRecipe?160:0;
        int yield=selected instanceof PotRecipe p?p.portions():result.getCount();
        g.drawString(font,tr("time",ticks/20.0),x,y+34,0xff503923,false);
        g.drawString(font,tr("yield",yield),x,y+46,0xff503923,false);
        var food=result.getItem().getFoodProperties(result,null);
        if(food!=null)g.drawString(font,tr("hunger",food.getNutrition()),x,y+58,0xff503923,false);
        g.drawString(font,tr("ingredients"),x,y+70,0xff503923,false);
        ItemStack hover=ItemStack.EMPTY;
        int index=0;
        for(Ingredient ingredient:selected.getIngredients()){
            ItemStack[] options=ingredient.getItems();if(options.length==0)continue;
            int ix=x+(index%7)*19,iy=y+82+(index/7)*19;index++;
            ItemStack item=options[(int)((System.currentTimeMillis()/1500)%options.length)];
            g.renderItem(item,ix,iy);
            if(mx>=ix&&mx<ix+16&&my>=iy&&my<iy+16)hover=item;
        }
        if(selected instanceof PotRecipe)g.drawString(font,tr("bowl"),x,y+122,0xff503923,false);
        if(selected instanceof CuttingRecipe)g.drawString(font,tr("knife"),x,y+122,0xff503923,false);
        if(mx>=x&&mx<x+16&&my>=y&&my<y+16)hover=result;
        if(!hover.isEmpty())g.renderTooltip(font,hover,mx,my);
    }
    @Override public boolean isPauseScreen(){return false;}
}
