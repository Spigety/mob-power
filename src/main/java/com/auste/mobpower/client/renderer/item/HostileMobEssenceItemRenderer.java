package com.auste.mobpower.client.renderer.item;

import com.auste.mobpower.MobPower;
import com.auste.mobpower.item.HostileMobEssenceItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class HostileMobEssenceItemRenderer extends GeoItemRenderer<HostileMobEssenceItem> {
    public HostileMobEssenceItemRenderer() {
        super(new DefaultedItemGeoModel<>(new Identifier(MobPower.MOD_ID, "hostile_mob_essence")));
    }
}
