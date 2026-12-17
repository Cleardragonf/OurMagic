package com.ourmagic.runic;

import com.ourmagic.OurMagic;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import java.util.Locale;
import java.util.function.Consumer;

public enum MoltenMetals {
    COPPER(500,0xFFE08A48), GOLD(650,0xFFFFD34D), IRON(800,0xFFFFA16B),
    BRONZE(950,0xFFC28A4B), ARCANITE(1500,0xFFB88AFF), EMBERIUM(1800,0xFFFF522D), MITHRIL(1250,0xFF8EDCF2);
    public final int meltingPoint, tint;
    public final String id;
    public RegistryObject<FluidType> type;
    public RegistryObject<FlowingFluid> source, flowing;
    MoltenMetals(int temperature,int tint) {
        this.meltingPoint=temperature; this.tint=tint;
        this.id="molten_"+name().toLowerCase(Locale.ROOT);
    }
    private static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES,OurMagic.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.level.material.Fluid> FLUIDS=DeferredRegister.create(ForgeRegistries.FLUIDS,OurMagic.MOD_ID);
    public static void register(IEventBus bus) {
        for(MoltenMetals m:values()) {
            m.type=TYPES.register(m.id,()->new FluidType(FluidType.Properties.create().density(3000).viscosity(6000).temperature(m.meltingPoint+273).lightLevel(10)) {
                @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new IClientFluidTypeExtensions() {
                        @Override public ResourceLocation getStillTexture() { return new ResourceLocation("minecraft","block/lava_still"); }
                        @Override public ResourceLocation getFlowingTexture() { return new ResourceLocation("minecraft","block/lava_flow"); }
                        @Override public int getTintColor() { return m.tint; }
                    });
                }
            });
            m.source=FLUIDS.register(m.id,()->new ForgeFlowingFluid.Source(m.properties()));
            m.flowing=FLUIDS.register("flowing_"+m.id,()->new ForgeFlowingFluid.Flowing(m.properties()));
        }
        TYPES.register(bus); FLUIDS.register(bus);
    }
    private ForgeFlowingFluid.Properties properties() {
        return new ForgeFlowingFluid.Properties(type,source,flowing).tickRate(20);
    }
    public static MoltenMetals byId(String id) {
        for(var m:values()) if(m.id.equals(id)) return m;
        return null;
    }
    public Item blockItem() {
        return switch(this) {
            case COPPER -> Items.COPPER_BLOCK;
            case GOLD -> Items.GOLD_BLOCK;
            case IRON -> Items.IRON_BLOCK;
            default -> com.ourmagic.registry.ModItems.ALLOY_BLOCKS.get(this).get();
        };
    }
    public record Melt(MoltenMetals metal,int amount) {}
    public static Melt recipe(Item item) {
        if(item==Items.RAW_COPPER||item==Items.COPPER_ORE||item==Items.DEEPSLATE_COPPER_ORE) return new Melt(COPPER,288);
        if(item==Items.RAW_GOLD||item==Items.GOLD_ORE||item==Items.DEEPSLATE_GOLD_ORE) return new Melt(GOLD,288);
        if(item==Items.RAW_IRON||item==Items.IRON_ORE||item==Items.DEEPSLATE_IRON_ORE) return new Melt(IRON,288);
        if(item==Items.COPPER_INGOT) return new Melt(COPPER,144);
        if(item==Items.GOLD_INGOT) return new Melt(GOLD,144);
        if(item==Items.IRON_INGOT) return new Melt(IRON,144);
        for(var m:values()) if(item==m.blockItem()) return new Melt(m,1296);
        for(var entry:com.ourmagic.registry.ModItems.ALLOY_INGOTS.entrySet()) if(item==entry.getValue().get()) return new Melt(entry.getKey(),144);
        return null;
    }
}
