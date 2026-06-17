package com.auste.mobpower.recipe;

import com.auste.mobpower.MobPower;
import net.minecraft.recipe.SpecialRecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModRecipes {
    public static final SpecialRecipeSerializer<WoodenContainmentSphereRecipe> WOODEN_CONTAINMENT_SPHERE =
        Registry.register(
            Registries.RECIPE_SERIALIZER,
            new Identifier(MobPower.MOD_ID, "wooden_containment_sphere"),
            new SpecialRecipeSerializer<>(WoodenContainmentSphereRecipe::new)
        );
    public static final SpecialRecipeSerializer<PassiveWoodenContainmentSphereRecipe> PASSIVE_WOODEN_CONTAINMENT_SPHERE =
        Registry.register(
            Registries.RECIPE_SERIALIZER,
            new Identifier(MobPower.MOD_ID, "passive_wooden_containment_sphere"),
            new SpecialRecipeSerializer<>(PassiveWoodenContainmentSphereRecipe::new)
        );
    public static final SpecialRecipeSerializer<PassiveStoneContainmentSphereRecipe> PASSIVE_STONE_CONTAINMENT_SPHERE =
        Registry.register(
            Registries.RECIPE_SERIALIZER,
            new Identifier(MobPower.MOD_ID, "passive_stone_containment_sphere"),
            new SpecialRecipeSerializer<>(PassiveStoneContainmentSphereRecipe::new)
        );
    public static final SpecialRecipeSerializer<HostileWoodenContainmentSphereRecipe> HOSTILE_WOODEN_CONTAINMENT_SPHERE =
        Registry.register(
            Registries.RECIPE_SERIALIZER,
            new Identifier(MobPower.MOD_ID, "hostile_wooden_containment_sphere"),
            new SpecialRecipeSerializer<>(HostileWoodenContainmentSphereRecipe::new)
        );
    public static final SpecialRecipeSerializer<HostileStoneContainmentSphereRecipe> HOSTILE_STONE_CONTAINMENT_SPHERE =
        Registry.register(
            Registries.RECIPE_SERIALIZER,
            new Identifier(MobPower.MOD_ID, "hostile_stone_containment_sphere"),
            new SpecialRecipeSerializer<>(HostileStoneContainmentSphereRecipe::new)
        );

    private ModRecipes() {
    }

    public static void register() {
    }
}
