package com.auste.mobpower.client.renderer.item;

import com.auste.mobpower.MobPower;
import com.auste.mobpower.client.renderer.BoundGlintVertexConsumerProvider;
import com.auste.mobpower.enchantment.ModEnchantments;
import com.auste.mobpower.item.WoodenContainmentSphereItem;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class WoodenContainmentSphereItemRenderer extends GeoItemRenderer<WoodenContainmentSphereItem> {
    public WoodenContainmentSphereItemRenderer() {
        super(new DefaultedItemGeoModel<>(new Identifier(MobPower.MOD_ID, "wooden_containment_sphere")));
    }

    @Override
    public void render(
        ItemStack stack,
        ModelTransformationMode renderMode,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        int overlay
    ) {
        if (EnchantmentHelper.getLevel(ModEnchantments.BOUND, stack) > 0) {
            super.render(stack, renderMode, matrices, new BoundGlintVertexConsumerProvider(vertexConsumers), light, overlay);
            return;
        }

        super.render(stack, renderMode, matrices, vertexConsumers, light, overlay);
    }
}
