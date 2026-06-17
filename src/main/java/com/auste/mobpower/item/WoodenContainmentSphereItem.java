package com.auste.mobpower.item;

import com.auste.mobpower.client.renderer.item.WoodenContainmentSphereItemRenderer;
import com.auste.mobpower.enchantment.ModEnchantments;
import com.auste.mobpower.power.MobControlPower;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.client.render.item.BuiltinModelItemRenderer;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.RenderProvider;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class WoodenContainmentSphereItem extends Item implements GeoItem {
    private static final String CONTAINED_ENTITY_KEY = "ContainedEntity";
    private static final String CONTAINED_MOB_NAME_KEY = "ContainedMobName";
    private static final String CONTROL_LEVEL_KEY = "ContainedMobControlLevel";
    private static final String MAX_HEALTH_KEY = "ContainedMobMaxHealth";
    private static final String RELEASED_KEY = "ContainedMobReleased";
    private static final String RELEASED_UUID_KEY = "ReleasedEntityUuid";
    private static final String BOUND_OWNER_UUID_KEY = "BoundOwnerUuid";
    private static final String BOUND_OWNER_NAME_KEY = "BoundOwnerName";
    private static final String HEAL_START_TIME_KEY = "ContainedMobHealStartTime";
    private static final String HEAL_END_TIME_KEY = "ContainedMobHealEndTime";
    private static final String HEAL_START_HEALTH_KEY = "ContainedMobHealStartHealth";
    private static final String DEAD_RECOVERY_KEY = "ContainedMobDeadRecovery";
    private static final String CRAFTING_PLANKS_KEY = "CraftingPlanks";
    private static final String ENTITY_ID_KEY = "id";
    private static final String CREEPER_ENTITY_ID = "minecraft:creeper";
    private static final float REQUIRED_HEALTH_RATIO = 0.25F;
    private static final float CONTAINMENT_CHANCE = 0.5F;
    private static final float PASSIVE_CONTAINMENT_BONUS = 0.10F;
    private static final int BROKEN_DROP_COUNT = 5;
    private static final int TICKS_PER_MINUTE = 20 * 60;
    private static final int TICKS_PER_HEART_HEALED = TICKS_PER_MINUTE;
    private static final String HEALTH_NBT_KEY = "Health";

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Supplier<Object> renderProvider = GeoItem.makeRenderer(this);

    public WoodenContainmentSphereItem(Settings settings) {
        super(settings);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void createRenderer(Consumer<Object> consumer) {
        consumer.accept(new RenderProvider() {
            private WoodenContainmentSphereItemRenderer renderer;

            @Override
            public BuiltinModelItemRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new WoodenContainmentSphereItemRenderer();
                }

                return this.renderer;
            }
        });
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (user.isSneaking() && isBoundTo(stack, user) && isReleased(stack)) {
            return recallBoundReleasedMob(stack, user.getWorld(), user);
        }

        if (isReleasedContainedMob(stack, entity)) {
            if (!user.getWorld().isClient()) {
                if (!canPlayerUseBoundSphere(stack, user)) {
                    user.sendMessage(Text.translatable("message.mob_power.bound_owner_only"), true);
                    return ActionResult.FAIL;
                }

                captureMob(stack, entity);
            }

            return ActionResult.success(user.getWorld().isClient());
        }

        if (user.isSneaking() && hasContainedMob(stack) && !isReleased(stack) && !isBound(stack)) {
            return bindSphere(stack, user);
        }

        if (hasContainedMob(stack) || !canAttemptCapture(entity)) {
            return ActionResult.PASS;
        }

        if (user.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }

        if (entity.getHealth() > entity.getMaxHealth() * getRequiredHealthRatio(entity)) {
            return ActionResult.FAIL;
        }

        if (entity.getRandom().nextFloat() >= getContainmentChance(stack, entity)) {
            onContainmentFailed(stack, user, entity);
            return ActionResult.SUCCESS;
        }

        onContainmentSucceeded(stack);
        captureMob(stack, entity);
        return ActionResult.SUCCESS;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        ItemStack stack = context.getStack();

        if (player == null) {
            return ActionResult.PASS;
        }

        if (player.isSneaking()) {
            ActionResult sneakResult = useSneaking(stack, context.getWorld(), player);
            if (sneakResult.isAccepted()) {
                return sneakResult;
            }
        }

        if (!canRelease(stack)) {
            return ActionResult.PASS;
        }

        BlockPos spawnPos = context.getBlockPos().offset(context.getSide());
        return releaseContainedMob(
            stack,
            context.getWorld(),
            player,
            spawnPos.getX() + 0.5D,
            spawnPos.getY(),
            spawnPos.getZ() + 0.5D
        );
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (user.isSneaking()) {
            ActionResult sneakResult = useSneaking(stack, world, user);
            if (sneakResult.isAccepted()) {
                return TypedActionResult.success(stack, world.isClient());
            }

            if (sneakResult == ActionResult.FAIL) {
                return TypedActionResult.fail(stack);
            }
        }

        if (!canRelease(stack)) {
            return TypedActionResult.pass(stack);
        }

        Vec3d look = user.getRotationVec(1.0F);
        Vec3d spawnPos = user.getPos().add(look.multiply(2.0D));
        ActionResult result = releaseContainedMob(stack, world, user, spawnPos.x, user.getY(), spawnPos.z);

        return result.isAccepted() ? TypedActionResult.success(stack, world.isClient()) : TypedActionResult.fail(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.mob_power.wooden_containment_sphere.containment_chance")
            .formatted(Formatting.DARK_PURPLE));

        appendContainedStatusTooltip(stack, world, tooltip);
    }

    protected void appendContainedStatusTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip) {
        int controlLevel = getControlLevel(stack);
        if (controlLevel > 0) {
            tooltip.add(Text.translatable("tooltip.mob_power.wooden_containment_sphere.control_level", controlLevel)
                .formatted(Formatting.GRAY));
        }

        int recoveryMinutes = getRecoveryMinutes(stack, world);
        if (recoveryMinutes > 0) {
            Formatting color = isDeadRecovering(stack) ? Formatting.RED : Formatting.DARK_PURPLE;
            tooltip.add(Text.translatable("tooltip.mob_power.wooden_containment_sphere.heal_timer", recoveryMinutes)
                .formatted(color));
        }

        if (hasContainedMob(stack) && isReleased(stack)) {
            tooltip.add(Text.translatable("tooltip.mob_power.wooden_containment_sphere.released")
                .formatted(Formatting.GRAY));
        }
    }

    protected boolean canAttemptCapture(LivingEntity entity) {
        return entity instanceof PassiveEntity;
    }

    protected float getRequiredHealthRatio(LivingEntity entity) {
        return REQUIRED_HEALTH_RATIO;
    }

    protected float getContainmentChance(ItemStack stack, LivingEntity entity) {
        float chance = CONTAINMENT_CHANCE;
        if (entity instanceof PassiveEntity && EnchantmentHelper.getLevel(ModEnchantments.PASSIVE, stack) > 0) {
            chance += PASSIVE_CONTAINMENT_BONUS;
        }

        return Math.min(1.0F, chance);
    }

    protected void onContainmentFailed(ItemStack stack, PlayerEntity user, LivingEntity entity) {
        breakSphere(stack, user, entity);
    }

    protected void onContainmentSucceeded(ItemStack stack) {
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return hasContainedMob(stack) || super.hasGlint(stack);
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

    public static int getBoundControlLevelFor(ItemStack stack, UUID playerUuid) {
        if (!(stack.getItem() instanceof WoodenContainmentSphereItem) || !isBound(stack) || !isBoundTo(stack, playerUuid)) {
            return 0;
        }

        return getControlLevel(stack);
    }

    public static Optional<UUID> getReleasedBoundEntityUuidFor(ItemStack stack, UUID playerUuid) {
        if (!(stack.getItem() instanceof WoodenContainmentSphereItem) || !isBound(stack) || !isBoundTo(stack, playerUuid) || !isReleased(stack)) {
            return Optional.empty();
        }

        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.containsUuid(RELEASED_UUID_KEY)) {
            return Optional.empty();
        }

        return Optional.of(nbt.getUuid(RELEASED_UUID_KEY));
    }

    public static void rememberCraftingPlanks(
        ItemStack stack,
        ItemStack top,
        ItemStack left,
        ItemStack right,
        ItemStack bottom
    ) {
        NbtList plankIds = new NbtList();
        addCraftingPlank(plankIds, top);
        addCraftingPlank(plankIds, left);
        addCraftingPlank(plankIds, right);
        addCraftingPlank(plankIds, bottom);

        if (!plankIds.isEmpty()) {
            stack.getOrCreateNbt().put(CRAFTING_PLANKS_KEY, plankIds);
        }
    }

    public static boolean markReleasedMobDead(ItemStack stack, UUID deadEntityUuid, LivingEntity entity, ServerWorld world) {
        if (!(stack.getItem() instanceof WoodenContainmentSphereItem) || !isReleased(stack)) {
            return false;
        }

        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.containsUuid(RELEASED_UUID_KEY) || !nbt.getUuid(RELEASED_UUID_KEY).equals(deadEntityUuid)) {
            return false;
        }

        NbtCompound entityNbt = new NbtCompound();
        entity.saveNbt(entityNbt);
        entityNbt.putFloat(HEALTH_NBT_KEY, 0.0F);

        float maxHealth = Math.max(1.0F, entity.getMaxHealth());
        nbt.put(CONTAINED_ENTITY_KEY, entityNbt);
        nbt.putFloat(MAX_HEALTH_KEY, maxHealth);
        nbt.putInt(CONTROL_LEVEL_KEY, Math.max(getControlLevel(stack), controlLevelFromHealth(maxHealth)));
        nbt.putBoolean(RELEASED_KEY, false);
        nbt.remove(RELEASED_UUID_KEY);
        setRecovery(nbt, entityNbt, world.getTime(), 0.0F, maxHealth, true);
        updateStackName(stack);
        return true;
    }

    public static boolean markReleasedCreeperExploded(ItemStack stack, UUID releasedEntityUuid, ServerWorld world) {
        if (!(stack.getItem() instanceof WoodenContainmentSphereItem) || !isReleased(stack)) {
            return false;
        }

        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.containsUuid(RELEASED_UUID_KEY) || !nbt.getUuid(RELEASED_UUID_KEY).equals(releasedEntityUuid)) {
            return false;
        }

        NbtCompound entityNbt = nbt.getCompound(CONTAINED_ENTITY_KEY).copy();
        if (!CREEPER_ENTITY_ID.equals(entityNbt.getString(ENTITY_ID_KEY))) {
            return false;
        }

        float maxHealth = nbt.getFloat(MAX_HEALTH_KEY);
        if (maxHealth <= 0.0F) {
            maxHealth = Math.max(entityNbt.getFloat(HEALTH_NBT_KEY), getControlLevel(stack));
        }

        maxHealth = Math.max(1.0F, maxHealth);
        entityNbt.putFloat(HEALTH_NBT_KEY, 0.0F);
        nbt.put(CONTAINED_ENTITY_KEY, entityNbt);
        nbt.putFloat(MAX_HEALTH_KEY, maxHealth);
        nbt.putInt(CONTROL_LEVEL_KEY, Math.max(getControlLevel(stack), controlLevelFromHealth(maxHealth)));
        nbt.putBoolean(RELEASED_KEY, false);
        nbt.remove(RELEASED_UUID_KEY);
        setRecovery(nbt, entityNbt, world.getTime(), 0.0F, maxHealth, true);
        updateStackName(stack);
        return true;
    }

    private static ActionResult useSneaking(ItemStack stack, World world, PlayerEntity user) {
        if (isBoundTo(stack, user) && isReleased(stack)) {
            return recallBoundReleasedMob(stack, world, user);
        }

        if (hasContainedMob(stack) && !isReleased(stack) && !isBound(stack)) {
            return bindSphere(stack, user);
        }

        return ActionResult.PASS;
    }

    private static ActionResult bindSphere(ItemStack stack, PlayerEntity user) {
        if (user.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }

        int controlLevel = getOrCreateControlLevel(stack, user.getWorld());
        if (controlLevel <= 0 || controlLevel > MobControlPower.getRemainingPower(user)) {
            user.sendMessage(Text.translatable("message.mob_power.not_enough_control_power"), true);
            return ActionResult.FAIL;
        }

        NbtCompound nbt = stack.getOrCreateNbt();
        nbt.putUuid(BOUND_OWNER_UUID_KEY, user.getUuid());
        nbt.putString(BOUND_OWNER_NAME_KEY, user.getName().getString());

        if (EnchantmentHelper.getLevel(ModEnchantments.BOUND, stack) <= 0) {
            stack.addEnchantment(ModEnchantments.BOUND, 1);
        }

        updateStackName(stack);
        user.sendMessage(Text.translatable("message.mob_power.bound"), true);
        return ActionResult.SUCCESS;
    }

    private static void captureMob(ItemStack stack, LivingEntity entity) {
        NbtCompound entityNbt = new NbtCompound();
        entity.saveNbt(entityNbt);

        float maxHealth = Math.max(1.0F, entity.getMaxHealth());
        float currentHealth = Math.max(0.0F, Math.min(entity.getHealth(), maxHealth));
        entityNbt.putFloat(HEALTH_NBT_KEY, currentHealth);

        String mobName = getBaseMobName(stack, entity.getName().getString());
        NbtCompound stackNbt = stack.getOrCreateNbt();
        stackNbt.put(CONTAINED_ENTITY_KEY, entityNbt);
        stackNbt.putString(CONTAINED_MOB_NAME_KEY, mobName);
        stackNbt.putInt(CONTROL_LEVEL_KEY, controlLevelFromHealth(maxHealth));
        stackNbt.putFloat(MAX_HEALTH_KEY, maxHealth);
        stackNbt.putBoolean(RELEASED_KEY, false);
        stackNbt.remove(RELEASED_UUID_KEY);
        setRecovery(stackNbt, entityNbt, entity.getWorld().getTime(), currentHealth, maxHealth, false);

        if (EnchantmentHelper.getLevel(ModEnchantments.CONTAINED, stack) <= 0) {
            stack.addEnchantment(ModEnchantments.CONTAINED, 1);
        }

        updateStackName(stack);
        entity.discard();
    }

    private static ActionResult releaseContainedMob(
        ItemStack stack,
        World world,
        PlayerEntity user,
        double x,
        double y,
        double z
    ) {
        if (!canRelease(stack)) {
            return ActionResult.PASS;
        }

        if (!canPlayerUseBoundSphere(stack, user)) {
            if (!world.isClient()) {
                user.sendMessage(Text.translatable("message.mob_power.bound_owner_only"), true);
            }

            return ActionResult.FAIL;
        }

        if (isDeadRecovering(stack) && getRecoveryMinutes(stack, world) > 0) {
            if (!world.isClient()) {
                user.sendMessage(Text.translatable("message.mob_power.mob_still_recovering"), true);
            }

            return ActionResult.FAIL;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        if (!(world instanceof ServerWorld serverWorld) || !updateStoredRecovery(stack, serverWorld)) {
            return ActionResult.FAIL;
        }

        NbtCompound entityNbt = stack.getSubNbt(CONTAINED_ENTITY_KEY);
        if (entityNbt == null) {
            return ActionResult.FAIL;
        }

        Entity entity = EntityType.loadEntityWithPassengers(entityNbt.copy(), serverWorld, loadedEntity -> {
            loadedEntity.refreshPositionAndAngles(x, y, z, user.getYaw(), 0.0F);
            return loadedEntity;
        });

        if (entity == null || !serverWorld.spawnNewEntityAndPassengers(entity)) {
            return ActionResult.FAIL;
        }

        NbtCompound stackNbt = stack.getOrCreateNbt();
        stackNbt.putBoolean(RELEASED_KEY, true);
        stackNbt.putUuid(RELEASED_UUID_KEY, entity.getUuid());

        return ActionResult.SUCCESS;
    }

    private static ActionResult recallBoundReleasedMob(ItemStack stack, World world, PlayerEntity user) {
        if (!isBoundTo(stack, user) || !isReleased(stack)) {
            return ActionResult.PASS;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        if (!(world instanceof ServerWorld serverWorld)) {
            return ActionResult.FAIL;
        }

        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.containsUuid(RELEASED_UUID_KEY)) {
            return ActionResult.FAIL;
        }

        Entity entity = findEntity(serverWorld.getServer(), nbt.getUuid(RELEASED_UUID_KEY));
        if (!(entity instanceof LivingEntity livingEntity)) {
            return ActionResult.FAIL;
        }

        captureMob(stack, livingEntity);
        return ActionResult.SUCCESS;
    }

    private static Entity findEntity(MinecraftServer server, UUID uuid) {
        for (ServerWorld serverWorld : server.getWorlds()) {
            Entity entity = serverWorld.getEntity(uuid);
            if (entity != null) {
                return entity;
            }
        }

        return null;
    }

    protected void breakSphere(ItemStack stack, PlayerEntity user, LivingEntity entity) {
        Item[] possibleDrops = getBrokenDropOptions(stack, entity);

        for (int i = 0; i < BROKEN_DROP_COUNT; i++) {
            Item drop = possibleDrops[entity.getRandom().nextInt(possibleDrops.length)];
            entity.dropStack(new ItemStack(drop));
        }

        if (!user.getAbilities().creativeMode) {
            stack.decrement(1);
        }
    }

    protected Item[] getBrokenDropOptions(ItemStack stack, LivingEntity entity) {
        Item[] plankDrops = getCraftingPlankDrops(stack);
        Item[] drops = new Item[2 + plankDrops.length];
        drops[0] = getEssenceDrop(stack);
        drops[1] = Items.CHEST;
        System.arraycopy(plankDrops, 0, drops, 2, plankDrops.length);
        return drops;
    }

    protected Item getEssenceDrop(ItemStack stack) {
        if (EnchantmentHelper.getLevel(ModEnchantments.HOSTILE, stack) > 0) {
            return ModItems.HOSTILE_MOB_ESSENCE;
        }

        if (EnchantmentHelper.getLevel(ModEnchantments.PASSIVE, stack) > 0) {
            return ModItems.PASSIVE_MOB_ESSENCE;
        }

        return ModItems.MOB_ESSENCE;
    }

    private static void addCraftingPlank(NbtList plankIds, ItemStack stack) {
        if (!stack.isEmpty()) {
            plankIds.add(NbtString.of(Registries.ITEM.getId(stack.getItem()).toString()));
        }
    }

    private static Item[] getCraftingPlankDrops(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(CRAFTING_PLANKS_KEY, NbtElement.LIST_TYPE)) {
            return getFallbackPlankDrops();
        }

        NbtList plankIds = nbt.getList(CRAFTING_PLANKS_KEY, NbtElement.STRING_TYPE);
        List<Item> planks = new ArrayList<>();
        for (int i = 0; i < plankIds.size(); i++) {
            try {
                Registries.ITEM.getOrEmpty(new Identifier(plankIds.getString(i))).ifPresent(item -> {
                    if (item != Items.AIR) {
                        planks.add(item);
                    }
                });
            } catch (RuntimeException ignored) {
            }
        }

        return planks.isEmpty() ? getFallbackPlankDrops() : planks.toArray(Item[]::new);
    }

    private static Item[] getFallbackPlankDrops() {
        return new Item[] {
            Items.OAK_PLANKS,
            Items.SPRUCE_PLANKS,
            Items.BIRCH_PLANKS,
            Items.JUNGLE_PLANKS,
            Items.ACACIA_PLANKS,
            Items.DARK_OAK_PLANKS,
            Items.MANGROVE_PLANKS,
            Items.CHERRY_PLANKS,
            Items.BAMBOO_PLANKS,
            Items.CRIMSON_PLANKS,
            Items.WARPED_PLANKS
        };
    }

    private static boolean isReleasedContainedMob(ItemStack stack, LivingEntity entity) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !isReleased(stack) || !nbt.containsUuid(RELEASED_UUID_KEY)) {
            return false;
        }

        UUID releasedUuid = nbt.getUuid(RELEASED_UUID_KEY);
        return entity.getUuid().equals(releasedUuid);
    }

    private static boolean canRelease(ItemStack stack) {
        return hasContainedMob(stack) && !isReleased(stack);
    }

    private static boolean canPlayerUseBoundSphere(ItemStack stack, PlayerEntity player) {
        return !isBound(stack) || isBoundTo(stack, player);
    }

    private static boolean hasContainedMob(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.contains(CONTAINED_ENTITY_KEY, NbtElement.COMPOUND_TYPE);
    }

    private static boolean isReleased(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.getBoolean(RELEASED_KEY);
    }

    private static boolean isBound(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.containsUuid(BOUND_OWNER_UUID_KEY);
    }

    private static boolean isBoundTo(ItemStack stack, PlayerEntity player) {
        return isBoundTo(stack, player.getUuid());
    }

    private static boolean isBoundTo(ItemStack stack, UUID playerUuid) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.containsUuid(BOUND_OWNER_UUID_KEY) && nbt.getUuid(BOUND_OWNER_UUID_KEY).equals(playerUuid);
    }

    private static int getControlLevel(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt == null ? 0 : Math.max(0, nbt.getInt(CONTROL_LEVEL_KEY));
    }

    private static int getOrCreateControlLevel(ItemStack stack, World world) {
        int controlLevel = getControlLevel(stack);
        if (controlLevel > 0) {
            return controlLevel;
        }

        NbtCompound nbt = stack.getNbt();
        if (nbt == null) {
            return 0;
        }

        float maxHealth = nbt.getFloat(MAX_HEALTH_KEY);
        if (maxHealth <= 0.0F && world instanceof ServerWorld serverWorld) {
            NbtCompound entityNbt = nbt.getCompound(CONTAINED_ENTITY_KEY);
            Entity entity = EntityType.loadEntityWithPassengers(entityNbt.copy(), serverWorld, loadedEntity -> loadedEntity);
            if (entity instanceof LivingEntity livingEntity) {
                maxHealth = livingEntity.getMaxHealth();
            }
        }

        if (maxHealth <= 0.0F) {
            NbtCompound entityNbt = nbt.getCompound(CONTAINED_ENTITY_KEY);
            maxHealth = Math.max(1.0F, entityNbt.getFloat(HEALTH_NBT_KEY));
        }

        controlLevel = controlLevelFromHealth(maxHealth);
        nbt.putFloat(MAX_HEALTH_KEY, maxHealth);
        nbt.putInt(CONTROL_LEVEL_KEY, controlLevel);
        return controlLevel;
    }

    private static int controlLevelFromHealth(float health) {
        return Math.max(1, (int) Math.ceil(health));
    }

    private static void setRecovery(
        NbtCompound stackNbt,
        NbtCompound entityNbt,
        long currentTime,
        float currentHealth,
        float maxHealth,
        boolean deadRecovery
    ) {
        int recoveryMinutes = deadRecovery
            ? (int) Math.ceil(maxHealth)
            : (int) Math.ceil(Math.max(0.0F, maxHealth - currentHealth) / 2.0F);
        if (recoveryMinutes <= 0) {
            clearRecovery(stackNbt);
            entityNbt.putFloat(HEALTH_NBT_KEY, maxHealth);
            return;
        }

        stackNbt.putLong(HEAL_START_TIME_KEY, currentTime);
        stackNbt.putLong(HEAL_END_TIME_KEY, currentTime + (long) recoveryMinutes * TICKS_PER_HEART_HEALED);
        stackNbt.putFloat(HEAL_START_HEALTH_KEY, currentHealth);
        stackNbt.putBoolean(DEAD_RECOVERY_KEY, deadRecovery);
    }

    private static boolean updateStoredRecovery(ItemStack stack, World world) {
        NbtCompound stackNbt = stack.getNbt();
        if (stackNbt == null || !stackNbt.contains(HEAL_END_TIME_KEY)) {
            return true;
        }

        NbtCompound entityNbt = stackNbt.getCompound(CONTAINED_ENTITY_KEY);
        long now = world.getTime();
        long endTime = stackNbt.getLong(HEAL_END_TIME_KEY);
        float maxHealth = Math.max(1.0F, stackNbt.getFloat(MAX_HEALTH_KEY));

        if (now >= endTime) {
            entityNbt.putFloat(HEALTH_NBT_KEY, maxHealth);
            clearRecovery(stackNbt);
            return true;
        }

        if (stackNbt.getBoolean(DEAD_RECOVERY_KEY)) {
            entityNbt.putFloat(HEALTH_NBT_KEY, 0.0F);
            return false;
        }

        long elapsedHealingSteps = Math.max(0L, (now - stackNbt.getLong(HEAL_START_TIME_KEY)) / TICKS_PER_HEART_HEALED);
        float healedHealth = stackNbt.getFloat(HEAL_START_HEALTH_KEY) + elapsedHealingSteps * 2.0F;
        entityNbt.putFloat(HEALTH_NBT_KEY, Math.max(1.0F, Math.min(maxHealth, healedHealth)));
        return true;
    }

    private static void clearRecovery(NbtCompound stackNbt) {
        stackNbt.remove(HEAL_START_TIME_KEY);
        stackNbt.remove(HEAL_END_TIME_KEY);
        stackNbt.remove(HEAL_START_HEALTH_KEY);
        stackNbt.remove(DEAD_RECOVERY_KEY);
    }

    private static int getRecoveryMinutes(ItemStack stack, @Nullable World world) {
        if (world == null) {
            return 0;
        }

        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(HEAL_END_TIME_KEY)) {
            return 0;
        }

        long remainingTicks = nbt.getLong(HEAL_END_TIME_KEY) - world.getTime();
        return Math.max(0, (int) Math.ceil(remainingTicks / (double) TICKS_PER_HEART_HEALED));
    }

    private static boolean isDeadRecovering(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.getBoolean(DEAD_RECOVERY_KEY);
    }

    private static void updateStackName(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null) {
            return;
        }

        String mobName = nbt.getString(CONTAINED_MOB_NAME_KEY);
        if (mobName.isBlank()) {
            return;
        }

        if (isBound(stack)) {
            String ownerName = nbt.getString(BOUND_OWNER_NAME_KEY);
            stack.setCustomName(Text.literal(ownerName.isBlank() ? mobName : ownerName + " " + mobName));
            return;
        }

        stack.setCustomName(Text.literal(mobName));
    }

    private static String getBaseMobName(ItemStack stack, String fallbackName) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null) {
            return fallbackName;
        }

        String storedName = nbt.getString(CONTAINED_MOB_NAME_KEY);
        return storedName.isBlank() ? fallbackName : storedName;
    }
}
