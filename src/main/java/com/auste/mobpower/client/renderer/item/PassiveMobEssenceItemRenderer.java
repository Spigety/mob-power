package com.auste.mobpower.client.renderer.item;

import com.auste.mobpower.MobPower;
import com.auste.mobpower.item.PassiveMobEssenceItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class PassiveMobEssenceItemRenderer extends GeoItemRenderer<PassiveMobEssenceItem> {
    public PassiveMobEssenceItemRenderer() {
        super(new DefaultedItemGeoModel<>(new Identifier(MobPower.MOD_ID, "passive_mob_essence")));
    }
}
