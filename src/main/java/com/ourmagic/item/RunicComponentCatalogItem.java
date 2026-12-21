package com.ourmagic.item;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
public final class RunicComponentCatalogItem extends Item {
 public RunicComponentCatalogItem(Properties p){super(p);}
 @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
  var stack=player.getItemInHand(hand);
  if(!player.getAbilities().instabuild)return InteractionResultHolder.fail(stack);
  if(level.isClientSide)DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ClientAccess.open());
  return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
 }
 @net.minecraftforge.api.distmarker.OnlyIn(Dist.CLIENT)
 private static final class ClientAccess {
  static void open(){net.minecraft.client.Minecraft.getInstance().setScreen(new com.ourmagic.client.RunicComponentCatalogScreen());}
 }
}
