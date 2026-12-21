package com.ourmagic.block;
import com.ourmagic.block.entity.FoodDisplayEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class FoodDisplayBlock extends Block implements EntityBlock {
 private final boolean platter;
 private static final java.util.Set<String> MEALS=java.util.Set.of("vegetable_soup","beef_stew","chicken_soup","fish_stew","forest_mushroom_soup","potato_soup","basil_garden_soup","rosemary_beef_stew","mint_forest_soup","chili_fish_stew","garlic_chicken_soup","ginger_vegetable_broth","carrot_salad","berry_mix","hearty_sandwich","chicken_sandwich","fish_sandwich","honey_toast","potato_hash","roasted_vegetables","berry_pastry","pumpkin_bread","trail_mix","fried_egg","crispy_potatoes","seared_steak","fried_fish","grilled_carrot","fried_mushroom");
 private static final java.util.Set<String> INGREDIENTS=java.util.Set.of("tomato","onion","cabbage","lettuce","corn","cucumber","pear","cherry","peach","orange","lemon","garlic","basil","rosemary","mint","ginger","chili_pepper","chopped_garlic","chopped_basil","chopped_rosemary","chopped_mint","chopped_ginger","chopped_chili_pepper","dried_garlic","dried_basil","dried_rosemary","dried_mint","dried_ginger","dried_chili_pepper");
 public FoodDisplayBlock(Properties p,boolean platter){super(p);this.platter=platter;}
 @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return platter?Block.box(1,0,1,15,2,15):Block.box(2,0,2,14,8,14);}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new FoodDisplayEntity(p,s);}
 private boolean accepts(ItemStack stack){
  var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());if(id==null)return false;
  if(platter)return stack.isEdible();
  return (id.getNamespace().equals("ourmagic")&&INGREDIENTS.contains(id.getPath()))||(id.getNamespace().equals("minecraft")&&java.util.Set.of("apple","carrot","potato","beetroot","wheat","melon_slice","sweet_berries").contains(id.getPath()));
 }
 @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
  if(hand!=InteractionHand.MAIN_HAND||!(l.getBlockEntity(p) instanceof FoodDisplayEntity display))return InteractionResult.PASS;
  if(!l.isClientSide){ItemStack held=player.getItemInHand(hand);
   if(platter&&held.is(com.ourmagic.registry.ModItems.KITCHEN_KNIFE.get())&&display.carve()){
    if(!player.getAbilities().instabuild)held.hurtAndBreak(1,player,p1->p1.broadcastBreakEvent(hand));
   }else if(held.isEmpty()){ItemStack out=display.take();if(!out.isEmpty()&&!player.getInventory().add(out))player.drop(out,false);}
   else if(accepts(held)&&display.insert(held)){if(!player.getAbilities().instabuild)held.shrink(1);}
   else player.displayClientMessage(Component.translatable("message.ourmagic.food_display.hint"),true);
  }
  return InteractionResult.sidedSuccess(l.isClientSide);
 }
 @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState replacement,boolean moving){
  if(!s.is(replacement.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof FoodDisplayEntity display){ItemStack item;while(!(item=display.take()).isEmpty())Block.popResource(l,p,item);}
  super.onRemove(s,l,p,replacement,moving);
 }
}

