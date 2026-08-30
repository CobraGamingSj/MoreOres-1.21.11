package org.cobra.moreores.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.minecraft.recipe.display.RecipeDisplay;
import net.minecraft.recipe.display.SlotDisplay;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;
import org.cobra.moreores.block.ModBlocks;
import org.cobra.moreores.recipe.book.ModRecipeBookCategories;
import org.cobra.moreores.recipe.display.GemPolishingRecipeDisplay;
import org.cobra.moreores.recipe.input.GemPurifyingRecipeInput;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public record GemPurifierRecipe(Ingredient ingredient, ItemStack result) implements Recipe<GemPurifyingRecipeInput> {

    @Nullable
    private static IngredientPlacement ingredientPlacement;

    @Override
    public ItemStack craft(GemPurifyingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return this.result.copy();
    }

    @Override
    public boolean matches(GemPurifyingRecipeInput input, World world) {
        if (world.isClient()) return false;
        return this.ingredient().test(input.inputStack());
    }

    @Override
    public RecipeSerializer<? extends Recipe<GemPurifyingRecipeInput>> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<? extends Recipe<GemPurifyingRecipeInput>> getType() {
        return Type.INSTANCE;
    }

    @Override
    public List<RecipeDisplay> getDisplays() {
        return List.of(
                new GemPolishingRecipeDisplay(
                        Ingredient.toDisplay(Optional.of(this.ingredient())),
                        new SlotDisplay.StackSlotDisplay(this.result()),
                        new SlotDisplay.ItemSlotDisplay(ModBlocks.GEM_PURIFIER_BLOCK.asItem())
                )
        );
    }

    @Override
    public IngredientPlacement getIngredientPlacement() {
        if (ingredientPlacement == null) {
            ingredientPlacement = IngredientPlacement.forSingleSlot(this.ingredient());
        }
        return ingredientPlacement;
    }

    @Override
    public RecipeBookCategory getRecipeBookCategory() {
        return ModRecipeBookCategories.GEM_POLISHING;
    }

    public static class Type implements RecipeType<GemPurifierRecipe> {

        //RECIPE PROPERTIES
        public static final Type INSTANCE = new Type();
        public static final String ID = "gem_polishing"; //Recipe ID
    }

    public static class Serializer implements RecipeSerializer<GemPurifierRecipe> {

        //RECIPE PROPERTIES
        public static final Serializer INSTANCE = new Serializer();
        public static final String ID = "gem_polishing"; //Recipe ID

        //CODEC
        private static final MapCodec<GemPurifierRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC.fieldOf("ingredientGem").forGetter(GemPurifierRecipe::ingredient),
                ItemStack.VALIDATED_CODEC.fieldOf("resultGem").forGetter(GemPurifierRecipe::result)
        ).apply(instance, GemPurifierRecipe::new));

        @Override
        public MapCodec<GemPurifierRecipe> codec() {
            return CODEC;
        }

        @Override
        public PacketCodec<RegistryByteBuf, GemPurifierRecipe> packetCodec() {
            return PacketCodec.ofStatic(Serializer::write, Serializer::read);
        }

        private static void write(RegistryByteBuf buf, GemPurifierRecipe recipe) {
            Ingredient.PACKET_CODEC.encode(buf, recipe.ingredient());
            ItemStack.PACKET_CODEC.encode(buf, recipe.result());
        }

        private static GemPurifierRecipe read(RegistryByteBuf buf) {
            Ingredient ingredient = Ingredient.PACKET_CODEC.decode(buf);
            ItemStack result = ItemStack.PACKET_CODEC.decode(buf);
            return new GemPurifierRecipe(ingredient, result);
        }
    }
}
