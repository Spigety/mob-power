package com.auste.mobpower.loot;

import com.auste.mobpower.item.ModItems;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;

public final class MobPowerLoot {
    private static final float CHEST_CHANCE = 0.8F;

    private MobPowerLoot() {
    }

    public static void register() {
        LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
            if (!source.isBuiltin() || !id.getPath().startsWith("chests/")) {
                return;
            }

            LootPool.Builder pool = LootPool.builder()
                .rolls(UniformLootNumberProvider.create(1.0F, 3.0F))
                .conditionally(RandomChanceLootCondition.builder(CHEST_CHANCE))
                .with(ItemEntry.builder(ModItems.MOB_ESSENCE)
                    .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 20.0F))));

            tableBuilder.pool(pool);
        });
    }
}
