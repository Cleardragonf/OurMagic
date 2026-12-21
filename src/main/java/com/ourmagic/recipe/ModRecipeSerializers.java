package com.ourmagic.recipe;

import com.ourmagic.OurMagic;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipeSerializers {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, OurMagic.MOD_ID);

    public static final RegistryObject<RecipeSerializer<WandCraftingRecipe>> WAND = SERIALIZERS.register("wand", WandCraftingRecipe.Serializer::new);

    public static final RegistryObject<RecipeSerializer<HiddenTalismanRecipe>> HIDDEN_TALISMAN = SERIALIZERS.register("hidden_talisman", HiddenTalismanRecipe.Serializer::new);

    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeType<?>> TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, OurMagic.MOD_ID);
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<CuttingRecipe>> CUTTING_TYPE = TYPES.register("cutting", () -> new net.minecraft.world.item.crafting.RecipeType<CuttingRecipe>() {
        @Override public String toString() { return "ourmagic:cutting"; }
    });
    public static final RegistryObject<RecipeSerializer<CuttingRecipe>> CUTTING = SERIALIZERS.register("cutting", CuttingRecipe.Serializer::new);

    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<PotRecipe>> POT_TYPE = TYPES.register("pot_cooking", () -> new net.minecraft.world.item.crafting.RecipeType<PotRecipe>() {});
    public static final RegistryObject<RecipeSerializer<PotRecipe>> POT = SERIALIZERS.register("pot_cooking", PotRecipe.Serializer::new);

    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<FryingRecipe>> FRYING_TYPE = TYPES.register("frying", () -> new net.minecraft.world.item.crafting.RecipeType<FryingRecipe>() {});
    public static final RegistryObject<RecipeSerializer<FryingRecipe>> FRYING = SERIALIZERS.register("frying", FryingRecipe.Serializer::new);
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<BakingRecipe>> BAKING_TYPE = TYPES.register("baking", () -> new net.minecraft.world.item.crafting.RecipeType<BakingRecipe>() {});
    public static final RegistryObject<RecipeSerializer<BakingRecipe>> BAKING = SERIALIZERS.register("baking", BakingRecipe.Serializer::new);
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<SmokingRecipe>> SMOKING_TYPE = TYPES.register("smokehouse", () -> new net.minecraft.world.item.crafting.RecipeType<SmokingRecipe>() {});
    public static final RegistryObject<RecipeSerializer<SmokingRecipe>> SMOKING = SERIALIZERS.register("smokehouse", SmokingRecipe.Serializer::new);
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<PreparationRecipe>> PREPARATION_TYPE =
            TYPES.register("preparation", () -> new net.minecraft.world.item.crafting.RecipeType<PreparationRecipe>() {
                @Override public String toString() { return "ourmagic:preparation"; }
            });
    public static final RegistryObject<RecipeSerializer<PreparationRecipe>> PREPARATION =
            SERIALIZERS.register("preparation", PreparationRecipe.Serializer::new);

    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<CulinaryProcessingRecipe>> CULINARY_PROCESSING_TYPE = TYPES.register("culinary_processing", () -> new net.minecraft.world.item.crafting.RecipeType<CulinaryProcessingRecipe>() {});
    public static final RegistryObject<RecipeSerializer<CulinaryProcessingRecipe>> CULINARY_PROCESSING = SERIALIZERS.register("culinary_processing", CulinaryProcessingRecipe.Serializer::new);
    private ModRecipeSerializers() {
    }

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
        TYPES.register(bus);
    }
}
