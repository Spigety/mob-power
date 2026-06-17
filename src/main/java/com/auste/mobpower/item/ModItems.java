package com.auste.mobpower.item;

import com.auste.mobpower.MobPower;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final MobEssenceItem MOB_ESSENCE = register("mob_essence", new MobEssenceItem(new Item.Settings()));
    public static final PassiveMobEssenceItem PASSIVE_MOB_ESSENCE = register(
        "passive_mob_essence",
        new PassiveMobEssenceItem(new Item.Settings())
    );
    public static final HostileMobEssenceItem HOSTILE_MOB_ESSENCE = register(
        "hostile_mob_essence",
        new HostileMobEssenceItem(new Item.Settings())
    );
    public static final WoodenContainmentSphereItem WOODEN_CONTAINMENT_SPHERE = register(
        "wooden_containment_sphere",
        new WoodenContainmentSphereItem(new Item.Settings().maxCount(1))
    );
    public static final StoneContainmentSphereItem STONE_CONTAINMENT_SPHERE = register(
        "stone_containment_sphere",
        new StoneContainmentSphereItem(new Item.Settings().maxCount(1))
    );

    private ModItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(MOB_ESSENCE);
            entries.add(PASSIVE_MOB_ESSENCE);
            entries.add(HOSTILE_MOB_ESSENCE);
            entries.add(WOODEN_CONTAINMENT_SPHERE);
            entries.add(STONE_CONTAINMENT_SPHERE);
        });
    }

    private static <T extends Item> T register(String name, T item) {
        return Registry.register(Registries.ITEM, new Identifier(MobPower.MOD_ID, name), item);
    }
}
