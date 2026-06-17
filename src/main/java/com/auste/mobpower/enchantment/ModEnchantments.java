package com.auste.mobpower.enchantment;

import com.auste.mobpower.MobPower;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEnchantments {
    public static final Enchantment CONTAINED = Registry.register(
        Registries.ENCHANTMENT,
        new Identifier(MobPower.MOD_ID, "contained"),
        new ContainedEnchantment()
    );
    public static final Enchantment BOUND = Registry.register(
        Registries.ENCHANTMENT,
        new Identifier(MobPower.MOD_ID, "bound"),
        new BoundEnchantment()
    );
    public static final Enchantment PASSIVE = Registry.register(
        Registries.ENCHANTMENT,
        new Identifier(MobPower.MOD_ID, "passive"),
        new PassiveEnchantment()
    );
    public static final Enchantment HOSTILE = Registry.register(
        Registries.ENCHANTMENT,
        new Identifier(MobPower.MOD_ID, "hostile"),
        new HostileEnchantment()
    );

    private ModEnchantments() {
    }

    public static void register() {
    }
}
