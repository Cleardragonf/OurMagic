package com.ourmagic.client;

import com.ourmagic.magic.creation.CreationSpell;
import com.ourmagic.magic.creation.SustainedCasting;
import com.ourmagic.magic.SpellIngredients;
import com.ourmagic.network.CraftSpellPacket;
import com.ourmagic.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import java.util.List;

public final class CreationDesignerScreen extends Screen {
    private static final int GOLD=0xFFE8C77D, TEXT=0xFFE4DDF2, MUTED=0xFFAAA2BC, GREEN=0xFF88E6B5, RED=0xFFFF8989;
    private final Screen parent;
    private final InteractionHand hand;
    private String operation="place", material="minecraft:dirt", source="inventory", shape="plane", direction="player_facing", fallback="none", movement="stationary";
    private int w=4,h=4,d=1,speed=1;
    private EditBox block;
    private Button operationButton,sourceButton,shapeButton,dirButton,fallbackButton,movementButton,speedButton,depthButton;
    private Button wandButton,paperButton,grimoireButton;
    private int left,top,panelWidth,column;
    private boolean compact;
    public CreationDesignerScreen(Screen parent,InteractionHand hand) {
        super(Component.literal("Creation Spell Designer"));
        this.parent=parent;this.hand=hand;
    }
    private boolean admin(){return minecraft!=null&&minecraft.player!=null&&minecraft.player.hasPermissions(2);}
    private static String next(String value,String... options){return options[(List.of(options).indexOf(value)+1)%options.length];}
    private static String label(String value){return value.replace('_',' ');}
    private Button button(int x,int y,int width,String title,Button.OnPress action){
        return addRenderableWidget(Button.builder(Component.literal(title),action).bounds(x,y,width,18).build());
    }
    @Override protected void init(){
        panelWidth=Math.min(450,width-12);
        compact=panelWidth<340;
        column=(panelWidth-28)/3;
        left=(width-panelWidth)/2;top=Math.max(4,(height-222)/2);
        int a=left+8,b=a+column+6,c=b+column+6,y=top+35;
        operationButton=button(a,y,column,"",v->{operation=next(operation,"place","dig","fill");if(operation.equals("dig")){source="inventory";material="all";}else if(material.equals("all"))material="minecraft:dirt";block.setValue(material);refresh();});
        block=new EditBox(font,a,y+24,column,18,Component.literal("Block ID"));
        block.setMaxLength(100);block.setValue(material);block.setResponder(value->{material=value;refresh();});addRenderableWidget(block);
        sourceButton=button(a,y+47,column,"",v->{source=next(source,"inventory","magic");refresh();});
        button(a,y+70,column,"Material >",v->{material=operation.equals("dig")?next(material,"all","minecraft:dirt","minecraft:stone","minecraft:sand","minecraft:cobblestone"):next(material,"minecraft:dirt","minecraft:stone","minecraft:cobblestone","minecraft:oak_planks","minecraft:glass","minecraft:sand");block.setValue(material);refresh();});
        shapeButton=button(b,y,column,"",v->{shape=next(shape,"plane","blob","sphere","cylinder","hollow");if(shape.equals("plane"))d=1;refresh();});
        dimension(b,y+24,0);dimension(b,y+47,1);depthButton=dimension(b,y+70,2);
        dirButton=button(b,y+93,column,"",v->{direction=next(direction,"player_facing","north","south","east","west");refresh();});
        speedButton=button(c,y,column,"",v->{speed=admin()?speed%20+1:1;refresh();});
        fallbackButton=button(c,y+24,column,"",v->{fallback=next(fallback,"none","health","hunger","xp","hunger>health","xp>health","hunger>xp>health");refresh();});
        movementButton=button(c,y+47,column,"",v->{movement=admin()?next(movement,"stationary","slow","walk","free"):"stationary";refresh();});
        int by=top+199, bw=(panelWidth-22)/4;
        wandButton=button(a,by,bw,"Wand",v->craft(CraftSpellPacket.Target.WAND));
        paperButton=button(a+bw+2,by,bw,"Paper",v->craft(CraftSpellPacket.Target.PAPER));
        grimoireButton=button(a+2*(bw+2),by,bw,"Grimoire",v->craft(CraftSpellPacket.Target.GRIMOIRE));
        button(a+3*(bw+2),by,bw,"Back",v->onClose());
        refresh();
    }
    private Button dimension(int x,int y,int axis){
        int small=18,mid=column-2*small-2;
        button(x,y,small,"-",v->{change(axis,-1);});
        Button center=button(x+small+1,y,mid,dimLabel(axis),v->{set(axis,-get(axis));refresh();});
        button(x+small+mid+2,y,small,"+",v->{change(axis,1);});
        return center;
    }
    private int get(int axis){return axis==0?w:axis==1?h:d;}
    private void set(int axis,int n){if(axis==0)w=n;else if(axis==1)h=n;else if(!shape.equals("plane"))d=n;}
    private void change(int axis,int delta){int n=get(axis), sign=Integer.signum(n);set(axis,sign*Math.max(1,Math.min(16,Math.abs(n)+delta)));refresh();}
    private String dimLabel(int axis){return (axis==0?"W ":axis==1?"H ":"D ")+get(axis);}
    private String recipe(){return operation+"{block="+material+(operation.equals("dig")?"":",source="+source)+"}@"+w+"x"+h+"x"+(shape.equals("plane")?1:d)+"{shape="+shape+",dir="+direction+"}@sustain{speed="+speed+",fallback="+fallback+",movement="+movement+"}@target";}
    private void refresh(){
        if(wandButton==null)return;
        operationButton.setMessage(Component.literal(label(operation)));
        sourceButton.setMessage(Component.literal("Source: "+source));sourceButton.active=!operation.equals("dig");
        shapeButton.setMessage(Component.literal(label(shape)));
        dirButton.setMessage(Component.literal(direction.equals("player_facing")?"Player facing":direction));
        fallbackButton.setMessage(Component.literal(fallback.equals("none")?"No fallback":fallback));
        movementButton.setMessage(Component.literal(movement));movementButton.active=admin();
        speedButton.setMessage(Component.literal(speed+" block/s"));speedButton.active=admin();
        var spell=CreationSpell.parse(recipe());
        boolean allowed=spell!=null&&allowed(spell)&&hasIngredients();
        wandButton.active=paperButton.active=grimoireButton.active=allowed;
    }
    private boolean allowed(CreationSpell spell){return admin()||spell.volume()<=256&&spell.speed()==1&&spell.movement().equals("stationary")&&(spell.source().equals("inventory")||spell.permittedMagic());}
    private boolean hasIngredients(){return minecraft!=null&&minecraft.player!=null&&SpellIngredients.has(minecraft.player.getInventory(),recipe());}
    private void craft(CraftSpellPacket.Target target){var s=CreationSpell.parse(recipe());if(s!=null&&allowed(s)&&hasIngredients())ModNetwork.CHANNEL.sendToServer(new CraftSpellPacket(hand,recipe(),target));}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){super.tick();refresh();}
    private void fitted(GuiGraphics g,String s,int x,int y,int max,int color){g.drawString(font,font.plainSubstrByWidth(s,max),x,y,color,false);}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        g.fill(left,top,left+panelWidth,top+222,0xF0161522);
        g.fill(left+1,top+1,left+panelWidth-1,top+23,0xFF30263E);
        g.drawCenteredString(font,title,width/2,top+7,GOLD);
        int a=left+8,b=a+column+6,c=b+column+6,y=top+26;
        fitted(g,"Operation / block",a,y,column,GOLD);fitted(g,"Geometry",b,y,column,GOLD);fitted(g,"Sustain",c,y,column,GOLD);
        super.render(g,mx,my,partial);
        // Dimension captions are drawn from current state; central buttons toggle the sign.
        for(int axis=0;axis<3;axis++){
            int yy=top+35+24+axis*23;
            g.fill(b+19,yy+2,b+column-19,yy+16,0xFF34303F);
            g.drawCenteredString(font,dimLabel(axis),b+column/2,yy+5,TEXT);
        }
        var spell=CreationSpell.parse(recipe());
        int yy=top+150;
        g.fill(left+7,yy-4,left+panelWidth-7,top+195,0xFF242034);
        if(spell==null){fitted(g,"Invalid block or geometry (max 1024 cells)",a,yy,panelWidth-16,RED);}
        else{
            List<BlockPos> cells=SustainedCasting.geometry(spell,BlockPos.ZERO,Direction.NORTH);
            int count=cells.size(), seconds=count*Math.max(1,20/spell.speed())/20;
            fitted(g,count+" cells | ~"+seconds+"s | up to "+count*spell.manaCost()+" mana",a,yy,panelWidth-100,GREEN);
            String status=!allowed(spell)?"Requires operator permission":!hasIngredients()?"Needs 2 amethyst + 4 redstone":"Ready | click dimension to reverse direction";
            fitted(g,status,a,yy+11,panelWidth-100,allowed(spell)&&hasIngredients()?MUTED:RED);
            // Top-view footprint uses the exact server geometry, with signed offsets.
            int size=2, ox=left+panelWidth-44,oz=yy+17;
            for(BlockPos pos:cells)g.fill(ox+pos.getX()*size,oz+pos.getZ()*size,ox+pos.getX()*size+size,oz+pos.getZ()*size+size,operation.equals("dig")?RED:GREEN);
            g.fill(ox,oz,ox+2,oz+2,GOLD);
        }
        fitted(g,"2 amethyst + 4 redstone | mana costs provisional",a,yy+23,panelWidth-16,MUTED);
        if(mx>=left&&mx<left+panelWidth&&my>=yy-4&&my<top+195)g.renderTooltip(font,Component.literal(recipe()),mx,my);
    }
}
