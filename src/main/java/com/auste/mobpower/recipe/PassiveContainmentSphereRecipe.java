package com.auste.mobpower.recipe;

import com.auste.mobpower.enchantment.ModEnchantments;
import com.auste.mobpower.item.ModItems;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

public abstract class PassiveContainmentSphereRecipe extends SpecialCraftingRecipe {
    protected static final TagKey<net.minecraft.item.Item> COBBLESTONES = TagKey.of(
        RegistryKeys.ITEM,
        new Identifier("c", "cobblestones")
    );

    protected PassiveContainmentSphereRecipe(Identifier id, CraftingRecipeCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(RecipeInputInventory inventory, World world) {
        if (inventory.getWidth() != 3 || inventory.getHeight() != 3) {
            return false;
        }

        return isPassiveEssence(inventory.getStack(0))
            && isPassiveEssence(inventory.getStack(2))
            && isPassiveEssence(inventory.getStack(6))
            && isPassiveEssence(inventory.getStack(8))
            && matchesSideIngredient(inventory.getStack(1))
            && matchesSideIngredient(inventory.getStack(3))
            && matchesSideIngredient(inventory.getStack(5))
            && matchesSideIngredient(inventory.getStack(7))
            && matchesCenter(inventory.getStack(4));
    }

    @Override
    public ItemStack craft(RecipeInputInventory inventory, DynamicRegistryManager registryManager) {
        ItemStack result = new ItemStack(getResultItem());
        result.addEnchantment(ModEnchantments.PASSIVE, 1);
        applyCraftingData(result, inventory);
        return result;
    }

    @Override
    public boolean fits(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public DefaultedList<Ingredient> getIngredients() {
        DefaultedList<Ingredient> ingredients = DefaultedList.ofSize(9, Ingredient.EMPTY);
        Ingredient essence = Ingredient.ofItems(ModItems.PASSIVE_MOB_ESSENCE);
        Ingredient sideIngredient = getSideRecipeBookIngredient();

        ingredients.set(0, essence);
        ingredients.set(1, sideIngredient);
        ingredients.set(2, essence);
        ingredients.set(3, sideIngredient);
        ingredients.set(4, getCenterRecipeBookIngredient());
        ingredients.set(5, sideIngredient);
        ingredients.set(6, essence);
        ingredients.set(7, sideIngredient);
        ingredients.set(8, essence);
        return ingredients;
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return false;
    }

    @Override
    public ItemStack getOutput(DynamicRegistryManager registryManager) {
        ItemStack result = new ItemStack(getResultItem());
        result.addEnchantment(ModEnchantments.PASSIVE, 1);
        return result;
    }

    protected abstract net.minecraft.item.Item getResultItem();

    protected abstract boolean matchesCenter(ItemStack stack);

    protected abstract boolean matchesSideIngredient(ItemStack stack);

    protected abstract Ingredient getCenterRecipeBookIngredient();

    protected abstract Ingredient getSideRecipeBookIngredient();

    protected void applyCraftingData(ItemStack result, RecipeInputInventory inventory) {
    }

    protected boolean isPlank(ItemStack stack) {
        return stack.isIn(ItemTags.PLANKS);
    }

    protected boolean isCobblestone(ItemStack stack) {
        return stack.isIn(COBBLESTONES);
    }

    protected boolean isChest(ItemStack stack) {
        return stack.isOf(Items.CHEST);
    }

    private boolean isPassiveEssence(ItemStack stack) {
        return stack.isOf(ModItems.PASSIVE_MOB_ESSENCE);
    }
}
