package com.ourmagic.cooking;
import com.ourmagic.mana.PlayerMana;
import com.ourmagic.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
public final class CulinaryMagic {
    private CulinaryMagic(){}
    public static boolean spend(ServerPlayer player,int cost){
        var mana=PlayerMana.get(player);
        if(!mana.spend(cost))return false;
        ModNetwork.syncMana(player,mana);return true;
    }
}
