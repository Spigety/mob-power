package com.auste.mobpower.power;

import com.auste.mobpower.MobPower;
import com.auste.mobpower.item.WoodenContainmentSphereItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class MobControlPower {
    public static final int TICKS_PER_POWER = 20 * 15;
    public static final Identifier SYNC_POWER_PACKET_ID = new Identifier(MobPower.MOD_ID, "sync_mob_control_power");

    private static int clientTotalPower;

    private MobControlPower() {
    }

    public static void registerServerEvents() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> syncToClient(handler.getPlayer()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            MobControlPowerState state = MobControlPowerState.get(server);

            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                boolean totalChanged = state.tickOnlinePlayer(player);
                if (totalChanged) {
                    syncToClient(player);
                }
            }
        });
    }

    public static int getTotalPower(PlayerEntity player) {
        if (player.getWorld().isClient()) {
            return clientTotalPower;
        }

        if (player instanceof ServerPlayerEntity serverPlayer) {
            return MobControlPowerState.get(serverPlayer.getServer()).getTotalPower(serverPlayer);
        }

        return 0;
    }

    public static void setClientTotalPower(int totalPower) {
        clientTotalPower = Math.max(0, totalPower);
    }

    public static int getUsedPower(PlayerEntity player) {
        int usedPower = 0;
        PlayerInventory inventory = player.getInventory();

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            usedPower += WoodenContainmentSphereItem.getBoundControlLevelFor(stack, player.getUuid());
        }

        return usedPower;
    }

    public static int getRemainingPower(PlayerEntity player) {
        return Math.max(0, getTotalPower(player) - getUsedPower(player));
    }

    private static void syncToClient(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        int totalPower = MobControlPowerState.get(server).getTotalPower(player);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(totalPower);
        ServerPlayNetworking.send(player, SYNC_POWER_PACKET_ID, buf);
    }
}
