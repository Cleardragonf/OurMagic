package com.ourmagic.magic.creation;

import com.ourmagic.magic.Spell;
import com.ourmagic.wand.WandData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import java.util.regex.*;

public record CreationSpell(String key, String operation, Block block, String source, int width, int height, int depth, String shape, String direction, int speed, String fallback, String movement) implements Spell {
    private static final Pattern RECIPE = Pattern.compile("(place|dig|fill)\\{([^{}]+)\\}@(-?\\d+)x(-?\\d+)(?:x(-?\\d+))?\\{([^{}]+)\\}@(?:sustain\\{([^{}]+)\\}@)?target");
    public static boolean matches(String key) { return key != null && (key.startsWith("place{") || key.startsWith("dig{") || key.startsWith("fill{")); }
    public static CreationSpell parse(String key) {
        if (!matches(key) || key.length() > 256) return null;
        try {
            Matcher m = RECIPE.matcher(key.trim().toLowerCase(Locale.ROOT));
            if (!m.matches()) return null;
            var op = params(m.group(2), Set.of("block","source"));
            var geo = params(m.group(6), Set.of("shape","dir"));
            var sustain = params(m.group(7), Set.of("speed","fallback","movement"));
            String action = m.group(1), material = op.getOrDefault("block", "");
            Block block = material.equals("all") && action.equals("dig") ? null : ForgeRegistries.BLOCKS.getValue(new ResourceLocation(material));
            if (block == Blocks.AIR || block == null && !(material.equals("all") && action.equals("dig"))) return null;
            if (block!=null&&CreationBlocks.forbidden(block)) return null;
            String source = op.getOrDefault("source","inventory"), shape = geo.getOrDefault("shape","blob"), dir = geo.getOrDefault("dir","player_facing");
            String fallback = sustain.getOrDefault("fallback","none"), movement = sustain.getOrDefault("movement","stationary");
            int w = Integer.parseInt(m.group(3)), h = Integer.parseInt(m.group(4)), d = m.group(5)==null?1:Integer.parseInt(m.group(5)), speed = Integer.parseInt(sustain.getOrDefault("speed","1"));
            if (w==0 || h==0 || d==0 || Math.abs((long)w)>16 || Math.abs((long)h)>16 || Math.abs((long)d)>16 || Math.abs(w*h*d)>1024 || speed<1 || speed>20) return null;
            if (!Set.of("inventory","magic").contains(source) || !Set.of("blob","plane","sphere","cylinder","hollow").contains(shape) || !Set.of("player_facing","north","south","east","west").contains(dir) || !Set.of("stationary","slow","walk","free").contains(movement)) return null;
            if (shape.equals("plane") && Math.abs(d)!=1) return null;
            for (String resource : fallback.split(">",-1)) if (!Set.of("none","health","hunger","xp").contains(resource)) return null;
            return new CreationSpell(key,action,block,source,w,h,d,shape,dir,speed,fallback,movement);
        } catch (RuntimeException ex) { return null; }
    }
    private static Map<String,String> params(String text, Set<String> allowed) {
        Map<String,String> values = new HashMap<>();
        if (text == null) return values;
        for (String part : text.split(",",-1)) {
            String[] pair=part.split("=",-1);
            if(pair.length!=2 || !allowed.contains(pair[0]) || pair[1].isBlank() || values.putIfAbsent(pair[0],pair[1])!=null) throw new IllegalArgumentException();
        }
        return values;
    }
    public boolean canCraft(ServerPlayer player) {
        return player.hasPermissions(2) || (source.equals("inventory") || permittedMagic()) && speed <= 1 && movement.equals("stationary") && volume() <= 256;
    }
    public boolean permittedMagic() { return block == Blocks.DIRT || block == Blocks.COBBLESTONE || block == Blocks.STONE || block == Blocks.SAND; }
    public int volume() { return Math.abs(width*height*depth); }
    @Override public int manaCost() { return source.equals("magic") && !operation.equals("dig") ? 5 : 2; }
    @Override public int cooldownTicks() { return 40; }
    @Override public boolean supportsChanting() { return false; }
    @Override public boolean cast(Level level, ServerPlayer player, ItemStack wand, WandData data) { return SustainedCasting.start(player,wand,data,this); }
}
