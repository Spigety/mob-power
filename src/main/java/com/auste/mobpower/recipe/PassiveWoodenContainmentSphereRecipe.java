package com.auste.mobpower.recipe;

import com.auste.mobpower.item.ModItems;
import com.auste.mobpower.item.WoodenContainmentSphereItem;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;

public class PassiveWoodenContainmentSphereRecipe extends PassiveContainmentSphereRecipe {
    public PassiveWoodenContainmentSphereRecipe(Identifier id, CraftingRecipeCategory category) {
        super(id, category);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.PASSIVE_WOODEN_CONTAINMENT_SPHERE;
    }

    @Override
    protected Item getResultItem() {
        return ModItems.WOODEN_CONTAINMENT_SPHERE;
    }

    @Override
    protected boolean matchesCenter(ItemStack stack) {
        return isChest(stack);
    }

    @Override
    protected boolean matchesSideIngredient(ItemStack stack) {
        return isPlank(stack);
    }

    @Override
    protected Ingredient getCenterRecipeBookIngredient() {
        return Ingredient.ofItems(Items.CHEST);
    }

    @Override
    protected Ingredient getSideRecipeBookIngredient() {
        return Ingredient.fromTag(ItemTags.PLANKS);
    }

    @Override
    protected void applyCraftingData(ItemStack result, RecipeInputInventory inventory) {
        WoodenContainmentSphereItem.rememberCraftingPlanks(
            result,
            inventory.getStack(1),
            inventory.getStack(3),
            inventory.getStack(5),
            inventory.getStack(7)
        );
    }
}
