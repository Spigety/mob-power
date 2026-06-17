package com.auste.mobpower.item;

import com.auste.mobpower.client.renderer.item.StoneContainmentSphereItemRenderer;
import com.auste.mobpower.enchantment.ModEnchantments;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.client.render.item.BuiltinModelItemRenderer;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.RenderProvider;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class StoneContainmentSphereItem extends WoodenContainmentSphereItem {
    private static final float REQUIRED_HEALTH_RATIO = 0.5F;
    private static final float PASSIVE_CONTAINMENT_CHANCE = 0.5F;
    private static final float HOSTILE_CONTAINMENT_CHANCE = 0.25F;
    private static final float NEUTRAL_CONTAINMENT_CHANCE = 0.10F;
    private static final float ENCHANTMENT_CONTAINMENT_BONUS = 0.10F;
    private static final String FAILED_ATTEMPTS_KEY = "StoneContainmentFailedAttempts";
    private static final int FAILED_ATTEMPTS_BEFORE_BREAK = 2;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Supplier<Object> renderProvider = GeoItem.makeRenderer(this);

    public StoneContainmentSphereItem(Settings settings) {
        super(settings);
    }

    @Override
    public void createRenderer(Consumer<Object> consumer) {
        consumer.accept(new RenderProvider() {
            private StoneContainmentSphereItemRenderer renderer;

            @Override
            public BuiltinModelItemRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new StoneContainmentSphereItemRenderer();
                }

                return this.renderer;
            }
        });
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.mob_power.stone_containment_sphere.containment_chance")
            .formatted(Formatting.DARK_PURPLE));

        appendContainedStatusTooltip(stack, world, tooltip);
    }

    @Override
    protected boolean canAttemptCapture(LivingEntity entity) {
        return !(entity instanceof PlayerEntity);
    }

    @Override
    protected float getRequiredHealthRatio(LivingEntity entity) {
        return REQUIRED_HEALTH_RATIO;
    }

    @Override
    protected float getContainmentChance(ItemStack stack, LivingEntity entity) {
        float chance;
        if (entity instanceof PassiveEntity) {
            chance = PASSIVE_CONTAINMENT_CHANCE;
            if (EnchantmentHelper.getLevel(ModEnchantments.PASSIVE, stack) > 0) {
                chance += ENCHANTMENT_CONTAINMENT_BONUS;
            }
        } else if (entity instanceof HostileEntity) {
            chance = HOSTILE_CONTAINMENT_CHANCE;
            if (EnchantmentHelper.getLevel(ModEnchantments.HOSTILE, stack) > 0) {
                chance += ENCHANTMENT_CONTAINMENT_BONUS;
            }
        } else {
            chance = NEUTRAL_CONTAINMENT_CHANCE;
        }

        return Math.min(1.0F, chance);
    }

    @Override
    protected void onContainmentFailed(ItemStack stack, PlayerEntity user, LivingEntity entity) {
        NbtCompound nbt = stack.getOrCreateNbt();
        int failedAttempts = nbt.getInt(FAILED_ATTEMPTS_KEY) + 1;
        if (failedAttempts >= FAILED_ATTEMPTS_BEFORE_BREAK) {
            nbt.remove(FAILED_ATTEMPTS_KEY);
            super.onContainmentFailed(stack, user, entity);
            return;
        }

        nbt.putInt(FAILED_ATTEMPTS_KEY, failedAttempts);
    }

    @Override
    protected void onContainmentSucceeded(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt != null) {
            nbt.remove(FAILED_ATTEMPTS_KEY);
        }
    }

    @Override
    protected Item[] getBrokenDropOptions(ItemStack stack, LivingEntity entity) {
        return new Item[] {
            getEssenceDrop(stack),
            ModItems.WOODEN_CONTAINMENT_SPHERE,
            Items.COBBLESTONE,
            Items.MOSSY_COBBLESTONE,
            Items.COBBLED_DEEPSLATE,
            Items.BLACKSTONE
        };
    }

    @Override
    public Supplier<Object> getRenderProvider() {
        return this.renderProvider;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
