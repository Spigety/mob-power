package com.auste.mobpower.loot;

import com.auste.mobpower.item.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.item.ItemStack;

public final class MobPowerMobDrops {
    private static final float MOB_ESSENCE_DROP_CHANCE = 0.25F;
    private static final float PASSIVE_MOB_ESSENCE_DROP_CHANCE = 0.5F;
    private static final float HOSTILE_MOB_ESSENCE_DROP_CHANCE = 0.5F;

    private MobPowerMobDrops() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity.getWorld().isClient()) {
                return;
            }

            if (entity.getRandom().nextFloat() < MOB_ESSENCE_DROP_CHANCE) {
                entity.dropStack(new ItemStack(ModItems.MOB_ESSENCE));
            }

            if (entity instanceof PassiveEntity && entity.getRandom().nextFloat() < PASSIVE_MOB_ESSENCE_DROP_CHANCE) {
                entity.dropStack(new ItemStack(ModItems.PASSIVE_MOB_ESSENCE));
            }

            if (entity instanceof HostileEntity && entity.getRandom().nextFloat() < HOSTILE_MOB_ESSENCE_DROP_CHANCE) {
                entity.dropStack(new ItemStack(ModItems.HOSTILE_MOB_ESSENCE));
            }
        });
    }
}
