package com.ourmagic.cooking;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;

public final class CulinaryMastery {
    private CulinaryMastery(){}
    private static final String ROOT="OurMagicCulinaryMastery";
    public static final String QUALITY_KEY="OurMagicMealQuality";
    public enum Quality { RUINED, NORMAL, FINE, EXCELLENT, MASTERWORK }
    public static int effectDuration(int ticks,Quality quality){
        int percent=switch(quality){case RUINED->0;case NORMAL->100;case FINE->110;case EXCELLENT->125;case MASTERWORK->150;};
        return (int)Math.min(Integer.MAX_VALUE,Math.max(0L,((long)ticks*percent+50)/100));
    }
    public enum Rank {
        NOVICE(0,10,75,15,0,0),
        APPRENTICE(10,7,63,25,5,0),
        JOURNEYMAN(30,4,46,35,15,0),
        EXPERT(75,2,33,32,30,3),
        MASTER(150,0,15,25,50,10),
        GRANDMASTER(300,0,0,10,75,15);
        public final int threshold,ruined,normal,fine,excellent,masterwork;
        Rank(int threshold,int ruined,int normal,int fine,int excellent,int masterwork){
            this.threshold=threshold;this.ruined=ruined;this.normal=normal;this.fine=fine;this.excellent=excellent;this.masterwork=masterwork;
        }
        public static Rank forSuccesses(int count){
            Rank result=NOVICE;
            for(Rank rank:values())if(count>=rank.threshold)result=rank;
            return result;
        }
        public Quality roll(RandomSource random){
            int value=random.nextInt(100);
            if(value<ruined)return Quality.RUINED;
            value-=ruined;
            if(value<normal)return Quality.NORMAL;
            value-=normal;
            if(value<fine)return Quality.FINE;
            value-=fine;
            if(value<excellent)return Quality.EXCELLENT;
            return Quality.MASTERWORK;
        }
    }
    public record Stats(int successes,int failures,Quality best){
        public Rank rank(){return Rank.forSuccesses(successes);}
        public boolean discovered(){return successes>0;}
    }
    public static Stats stats(Player player,ResourceLocation recipe){
        CompoundTag root=player instanceof ServerPlayer sp?ledger(sp):player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT);
        return stats(root,recipe);
    }
    private static CompoundTag ledger(ServerPlayer player){
        var data=CulinarySavedData.get(player.getServer());
        if(!data.contains(player.getUUID()))data.write(player.getUUID(),player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT));
        return data.read(player.getUUID());
    }
    public static CompoundTag snapshot(ServerPlayer player){return ledger(player);}
    public static Stats stats(CompoundTag root,ResourceLocation recipe){
        CompoundTag data=root.getCompound(recipe.toString());
        return new Stats(Math.max(0,data.getInt("Successes")),Math.max(0,data.getInt("Failures")),parseQuality(data.getString("Best"),Quality.RUINED));
    }
    private static Quality parseQuality(String name,Quality fallback){
        try{return Quality.valueOf(name);}catch(IllegalArgumentException e){return fallback;}
    }
    public static Quality quality(ItemStack stack){
        return stack.hasTag()?parseQuality(stack.getTag().getString(QUALITY_KEY),Quality.NORMAL):Quality.NORMAL;
    }
    public static void mark(ItemStack stack,Quality quality){
        if(stack.isEmpty())return;
        if(quality==Quality.NORMAL){
            if(stack.hasTag())stack.removeTagKey(QUALITY_KEY);
        }else stack.getOrCreateTag().putString(QUALITY_KEY,quality.name());
    }
    public static void finishAt(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,java.util.UUID chef,ResourceLocation recipe,ItemStack result){
        finishAt(level,pos,chef,recipe,result,0);
    }
    public static void finishAt(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,java.util.UUID chef,ResourceLocation recipe,ItemStack result,int technique){
        if(!(level instanceof net.minecraft.server.level.ServerLevel server)||chef==null||result.isEmpty()||!result.isEdible())return;
        ServerPlayer player=server.getServer().getPlayerList().getPlayer(chef);
        if(player!=null)ledger(player);
        Quality q=completeBatch(server.getServer(),chef,player,recipe,result,server.getRandom(),false,technique);
        boolean ruined=q==Quality.RUINED;
        server.sendParticles(ruined?net.minecraft.core.particles.ParticleTypes.SMOKE:net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,pos.getX()+.5,pos.getY()+.7,pos.getZ()+.5,ruined?8:3,.2,.1,.2,.02);
        server.playSound(null,pos,ruined?net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH:net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,net.minecraft.sounds.SoundSource.BLOCKS,.4F,1.1F);
    }
    private static int increment(int n){return n==Integer.MAX_VALUE?n:n+1;}
    // Invoke exactly once for a completed batch, never for each served portion.
    public static Quality completeBatch(ServerPlayer chef,ResourceLocation recipe,ItemStack result){
        ledger(chef);
        return completeBatch(chef.getServer(),chef.getUUID(),chef,recipe,result,chef.getRandom());
    }
    public static Quality finishExperiment(net.minecraft.server.level.ServerLevel level,java.util.UUID chef,ResourceLocation recipe,ItemStack result,boolean ruined,boolean stirred){
        if(chef==null){mark(result,ruined?Quality.RUINED:Quality.NORMAL);return quality(result);}
        ServerPlayer player=level.getServer().getPlayerList().getPlayer(chef);
        if(player!=null)ledger(player);
        return completeBatch(level.getServer(),chef,player,recipe,result,level.getRandom(),ruined,stirred?1:-1);
    }
    private static Quality completeBatch(net.minecraft.server.MinecraftServer server,java.util.UUID id,ServerPlayer chef,ResourceLocation recipe,ItemStack result,RandomSource random){
        return completeBatch(server,id,chef,recipe,result,random,false,0);
    }
    private static Quality completeBatch(net.minecraft.server.MinecraftServer server,java.util.UUID id,ServerPlayer chef,ResourceLocation recipe,ItemStack result,RandomSource random,boolean forcedRuined,int technique){
        if(result.isEmpty())return Quality.NORMAL;
        var data=CulinarySavedData.get(server);
        CompoundTag root=data.read(id);
        Stats before=stats(root,recipe);
        Quality quality=forcedRuined?Quality.RUINED:before.rank().roll(random);
        if(technique<0&&before.rank().ordinal()>=Rank.MASTER.ordinal())technique=0;
        if(quality!=Quality.RUINED&&technique!=0)quality=Quality.values()[Math.max(Quality.NORMAL.ordinal(),Math.min(Quality.MASTERWORK.ordinal(),quality.ordinal()+technique))];
        int successes=quality==Quality.RUINED?before.successes():increment(before.successes());
        int failures=quality==Quality.RUINED?increment(before.failures()):before.failures();
        Quality best=quality.ordinal()>before.best().ordinal()?quality:before.best();
        CompoundTag entry=root.getCompound(recipe.toString());
        entry.putInt("Successes",successes);
        entry.putInt("Failures",failures);
        entry.putString("Best",best.name());
        if(result.hasTag()&&result.getTag().contains(ExperimentalCuisine.INGREDIENTS,9))entry.put(ExperimentalCuisine.INGREDIENTS,result.getTag().getList(ExperimentalCuisine.INGREDIENTS,8).copy());
        root.put(recipe.toString(),entry);
        data.write(id,root);
        mark(result,quality);
        if(before.rank().ordinal()>=Rank.EXPERT.ordinal()&&quality.ordinal()>=Quality.EXCELLENT.ordinal()){
            result.getOrCreateTag().putUUID("OurMagicSignatureChef",id);
            if(chef!=null)result.getOrCreateTag().putString("OurMagicSignatureName",chef.getGameProfile().getName());
            result.getOrCreateTag().putString("OurMagicSignatureRecipe",recipe.toString());
        }
        if(chef!=null&&!before.discovered()&&successes>0)chef.displayClientMessage(Component.translatable("message.ourmagic.culinary.discovered",result.getHoverName()),false);
        Rank after=Rank.forSuccesses(successes);
        if(chef!=null&&after!=before.rank())chef.displayClientMessage(Component.translatable("message.ourmagic.culinary.rank",result.getHoverName(),Component.translatable("rank.ourmagic.culinary."+after.name().toLowerCase(java.util.Locale.ROOT))),false);
        return quality;
    }
}
