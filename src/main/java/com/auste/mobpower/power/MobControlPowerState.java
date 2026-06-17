package com.auste.mobpower.power;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

public class MobControlPowerState extends PersistentState {
    private static final String STATE_KEY = "mob_power_control_power";
    private static final String PLAYERS_KEY = "Players";
    private static final String TOTAL_POWER_KEY = "TotalPower";
    private static final String TICK_PROGRESS_KEY = "TickProgress";

    private final Map<UUID, PlayerPowerData> playerData = new HashMap<>();

    public static MobControlPowerState get(MinecraftServer server) {
        return server.getWorld(World.OVERWORLD)
            .getPersistentStateManager()
            .getOrCreate(MobControlPowerState::fromNbt, MobControlPowerState::new, STATE_KEY);
    }

    public static MobControlPowerState fromNbt(NbtCompound nbt) {
        MobControlPowerState state = new MobControlPowerState();
        NbtCompound players = nbt.getCompound(PLAYERS_KEY);

        for (String uuidString : players.getKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                NbtCompound playerNbt = players.getCompound(uuidString);
                state.playerData.put(uuid, new PlayerPowerData(
                    Math.max(0, playerNbt.getInt(TOTAL_POWER_KEY)),
                    Math.max(0, playerNbt.getInt(TICK_PROGRESS_KEY))
                ));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed UUID keys from hand-edited data.
            }
        }

        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound players = new NbtCompound();

        for (Map.Entry<UUID, PlayerPowerData> entry : this.playerData.entrySet()) {
            PlayerPowerData data = entry.getValue();
            NbtCompound playerNbt = new NbtCompound();
            playerNbt.putInt(TOTAL_POWER_KEY, data.totalPower);
            playerNbt.putInt(TICK_PROGRESS_KEY, data.tickProgress);
            players.put(entry.getKey().toString(), playerNbt);
        }

        nbt.put(PLAYERS_KEY, players);
        return nbt;
    }

    public int getTotalPower(ServerPlayerEntity player) {
        return getData(player).totalPower;
    }

    public boolean tickOnlinePlayer(ServerPlayerEntity player) {
        PlayerPowerData data = getData(player);
        data.tickProgress++;

        boolean totalChanged = false;
        if (data.tickProgress >= MobControlPower.TICKS_PER_POWER) {
            data.totalPower += data.tickProgress / MobControlPower.TICKS_PER_POWER;
            data.tickProgress %= MobControlPower.TICKS_PER_POWER;
            totalChanged = true;
        }

        markDirty();
        return totalChanged;
    }

    private PlayerPowerData getData(ServerPlayerEntity player) {
        return this.playerData.computeIfAbsent(player.getUuid(), uuid -> new PlayerPowerData(
            Math.max(0, player.age / MobControlPower.TICKS_PER_POWER),
            Math.max(0, player.age % MobControlPower.TICKS_PER_POWER)
        ));
    }

    private static final class PlayerPowerData {
        private int totalPower;
        private int tickProgress;

        private PlayerPowerData(int totalPower, int tickProgress) {
            this.totalPower = totalPower;
            this.tickProgress = tickProgress;
        }
    }
}
