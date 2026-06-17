package com.auste.mobpower.containment;

import com.auste.mobpower.item.WoodenContainmentSphereItem;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class ContainmentSphereEvents {
    private ContainmentSphereEvents() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity.getWorld() instanceof ServerWorld serverWorld)) {
                return;
            }

            markMatchingSphereDead(entity, serverWorld);
        });
    }

    private static void markMatchingSphereDead(LivingEntity entity, ServerWorld serverWorld) {
        UUID entityUuid = entity.getUuid();

        for (ServerPlayerEntity player : serverWorld.getServer().getPlayerManager().getPlayerList()) {
            for (int slot = 0; slot < player.getInventory().size(); slot++) {
                ItemStack stack = player.getInventory().getStack(slot);
                if (WoodenContainmentSphereItem.markReleasedMobDead(stack, entityUuid, entity, serverWorld)) {
                    player.getInventory().markDirty();
                    return;
                }
            }
        }
    }
}
