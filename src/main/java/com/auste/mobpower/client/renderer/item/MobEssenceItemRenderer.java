package com.auste.mobpower.client.renderer.item;

import com.auste.mobpower.MobPower;
import com.auste.mobpower.item.MobEssenceItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class MobEssenceItemRenderer extends GeoItemRenderer<MobEssenceItem> {
    public MobEssenceItemRenderer() {
        super(new DefaultedItemGeoModel<>(new Identifier(MobPower.MOD_ID, "mob_essence")));
    }
}
