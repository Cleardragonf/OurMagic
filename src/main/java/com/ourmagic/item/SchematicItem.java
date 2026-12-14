package com.ourmagic.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

public final class SchematicItem extends Item {
    public static final String STRUCTURE = "UtilityStructure", USES = "Uses";
    public SchematicItem(Properties properties) { super(properties); }
    @Override public boolean isFoil(ItemStack stack) { return stack.hasTag() && stack.getTag().getInt(USES) > 0; }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (!stack.hasTag() || !stack.getTag().contains(STRUCTURE)) { lines.add(Component.literal("Blank schematic")); return; }
        var tag = stack.getTag();
        var shape = tag.getCompound(STRUCTURE);
        lines.add(Component.literal(shape.getInt("W")+" x "+shape.getInt("H")+" x "+shape.getInt("D")+" blocks"));
        lines.add(Component.literal("Uses remaining: "+tag.getInt(USES)));
        lines.add(Component.literal("Hold in offhand or carry one schematic in inventory; cast Paste at a block."));
    }
}
