package net.purple_network.simplecities.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;
import net.purple_network.simplecities.Registries.BlockRegistry;
import net.purple_network.simplecities.Registries.ItemRegistry;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider implements IConditionBuilder {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ItemRegistry.PENCIL.get())
                .pattern("   ")
                .pattern("PSP")
                .pattern(" D ")
                .define('P', Items.PAPER)
                .define('D', Items.BLACK_DYE)
                .define('S', Items.STICK)
                .unlockedBy("has_dye", has(Items.BLACK_DYE)).save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, BlockRegistry.MARKET_BLOCK.get())
                .pattern("RWR")
                .pattern("FCF")
                .pattern("PPP")
                .define('P', Tags.Items.STRIPPED_WOODS)
                .define('C', Items.CHEST)
                .define('F', Tags.Items.FENCES_WOODEN)
                .define('R', Items.RED_WOOL)
                .define('W', Items.WHITE_WOOL)
                .unlockedBy("has_dye", has(Items.BLACK_DYE)).save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, new ItemStack(BlockRegistry.ASPHALTE_BLOCK.get(), 8))
                .pattern("DCD")
                .pattern("CSC")
                .pattern("DCD")
                .define('C', Tags.Items.CONCRETE_POWDERS)
                .define('D', Items.BLACK_DYE)
                .define('S', Items.SLIME_BALL)
                .unlockedBy("has_concrete_powder", has(Tags.Items.CONCRETE_POWDERS)).save(recipeOutput);
    }
}

