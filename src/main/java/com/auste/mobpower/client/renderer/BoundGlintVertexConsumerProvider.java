package com.auste.mobpower.client.renderer;

import com.auste.mobpower.MobPower;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

public class BoundGlintVertexConsumerProvider implements VertexConsumerProvider {
    private static final Identifier BOUND_GLINT_TEXTURE = new Identifier(
        MobPower.MOD_ID,
        "textures/misc/bound_glint.png"
    );
    private final VertexConsumerProvider delegate;

    public BoundGlintVertexConsumerProvider(VertexConsumerProvider delegate) {
        this.delegate = delegate;
    }

    @Override
    public VertexConsumer getBuffer(RenderLayer layer) {
        if (!isItemGlintLayer(layer)) {
            return this.delegate.getBuffer(layer);
        }

        float offset = (Util.getMeasuringTimeMs() % 3000L) / 3000.0F;
        return this.delegate.getBuffer(RenderLayer.getEnergySwirl(BOUND_GLINT_TEXTURE, offset, offset));
    }

    private static boolean isItemGlintLayer(RenderLayer layer) {
        return layer == RenderLayer.getGlint()
            || layer == RenderLayer.getDirectGlint()
            || layer == RenderLayer.getGlintTranslucent();
    }
}
