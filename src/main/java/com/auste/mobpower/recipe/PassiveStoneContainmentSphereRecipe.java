package com.auste.mobpower.recipe;

import com.auste.mobpower.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.util.Identifier;

public class PassiveStoneContainmentSphereRecipe extends PassiveContainmentSphereRecipe {
    public PassiveStoneContainmentSphereRecipe(Identifier id, CraftingRecipeCategory category) {
        super(id, category);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.PASSIVE_STONE_CONTAINMENT_SPHERE;
    }

    @Override
    protected Item getResultItem() {
        return ModItems.STONE_CONTAINMENT_SPHERE;
    }

    @Override
    protected boolean matchesCenter(ItemStack stack) {
        return stack.isOf(ModItems.WOODEN_CONTAINMENT_SPHERE);
    }

    @Override
    protected boolean matchesSideIngredient(ItemStack stack) {
        return isCobblestone(stack);
    }

    @Override
    protected Ingredient getCenterRecipeBookIngredient() {
        return Ingredient.ofItems(ModItems.WOODEN_CONTAINMENT_SPHERE);
    }

    @Override
    protected Ingredient getSideRecipeBookIngredient() {
        return Ingredient.fromTag(COBBLESTONES);
    }
}
