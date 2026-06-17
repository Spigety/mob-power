package com.auste.mobpower.client;

import com.auste.mobpower.power.MobControlPower;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class MobPowerClient implements ClientModInitializer {
    private static final int PURPLE = 0xAA00FF;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(MobControlPower.SYNC_POWER_PACKET_ID, (client, handler, buf, responseSender) -> {
            int totalPower = buf.readInt();
            client.execute(() -> MobControlPower.setClientTotalPower(totalPower));
        });

        HudRenderCallback.EVENT.register(this::renderPowerHud);
    }

    private void renderPowerHud(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int mobControlPower = MobControlPower.getTotalPower(client.player);
        int remainingMobControlPower = MobControlPower.getRemainingPower(client.player);

        context.drawTextWithShadow(client.textRenderer, "mob control power: " + mobControlPower, 6, 6, PURPLE);
        context.drawTextWithShadow(client.textRenderer, "remaining mob control power: " + remainingMobControlPower, 6, 16, PURPLE);
    }
}
