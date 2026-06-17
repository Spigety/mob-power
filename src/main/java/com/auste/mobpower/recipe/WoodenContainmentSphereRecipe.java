package com.auste.mobpower.recipe;

import com.auste.mobpower.item.ModItems;
import com.auste.mobpower.item.WoodenContainmentSphereItem;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

public class WoodenContainmentSphereRecipe extends SpecialCraftingRecipe {
    public WoodenContainmentSphereRecipe(Identifier id, CraftingRecipeCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(RecipeInputInventory inventory, World world) {
        if (inventory.getWidth() != 3 || inventory.getHeight() != 3) {
            return false;
        }

        return isMobEssence(inventory.getStack(0))
            && isMobEssence(inventory.getStack(2))
            && isMobEssence(inventory.getStack(6))
            && isMobEssence(inventory.getStack(8))
            && isPlank(inventory.getStack(1))
            && isPlank(inventory.getStack(3))
            && isPlank(inventory.getStack(5))
            && isPlank(inventory.getStack(7))
            && inventory.getStack(4).isOf(Items.CHEST);
    }

    @Override
    public ItemStack craft(RecipeInputInventory inventory, DynamicRegistryManager registryManager) {
        ItemStack result = new ItemStack(ModItems.WOODEN_CONTAINMENT_SPHERE);
        WoodenContainmentSphereItem.rememberCraftingPlanks(
            result,
            inventory.getStack(1),
            inventory.getStack(3),
            inventory.getStack(5),
            inventory.getStack(7)
        );
        return result;
    }

    @Override
    public boolean fits(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public DefaultedList<Ingredient> getIngredients() {
        DefaultedList<Ingredient> ingredients = DefaultedList.ofSize(9, Ingredient.EMPTY);
        Ingredient mobEssence = Ingredient.ofItems(ModItems.MOB_ESSENCE);
        Ingredient planks = Ingredient.fromTag(ItemTags.PLANKS);

        ingredients.set(0, mobEssence);
        ingredients.set(1, planks);
        ingredients.set(2, mobEssence);
        ingredients.set(3, planks);
        ingredients.set(4, Ingredient.ofItems(Items.CHEST));
        ingredients.set(5, planks);
        ingredients.set(6, mobEssence);
        ingredients.set(7, planks);
        ingredients.set(8, mobEssence);
        return ingredients;
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return false;
    }

    @Override
    public ItemStack getOutput(DynamicRegistryManager registryManager) {
        return new ItemStack(ModItems.WOODEN_CONTAINMENT_SPHERE);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.WOODEN_CONTAINMENT_SPHERE;
    }

    private boolean isMobEssence(ItemStack stack) {
        return stack.isOf(ModItems.MOB_ESSENCE);
    }

    private boolean isPlank(ItemStack stack) {
        return stack.isIn(ItemTags.PLANKS);
    }
}
