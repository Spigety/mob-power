package com.auste.mobpower;

import com.auste.mobpower.containment.ContainmentSphereEvents;
import com.auste.mobpower.containment.BoundMobBehavior;
import com.auste.mobpower.item.ModItems;
import com.auste.mobpower.enchantment.ModEnchantments;
import com.auste.mobpower.loot.MobPowerLoot;
import com.auste.mobpower.loot.MobPowerMobDrops;
import com.auste.mobpower.power.MobControlPower;
import com.auste.mobpower.recipe.ModRecipes;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MobPower implements ModInitializer {
    public static final String MOD_ID = "mob_power";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModEnchantments.register();
        ModRecipes.register();
        ModItems.register();
        ContainmentSphereEvents.register();
        BoundMobBehavior.register();
        MobPowerMobDrops.register();
        MobPowerLoot.register();
        MobControlPower.registerServerEvents();

        LOGGER.info("Mob Power loaded.");
    }
}
