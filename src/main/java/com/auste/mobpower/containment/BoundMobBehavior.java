package com.auste.mobpower.containment;

import com.auste.mobpower.item.WoodenContainmentSphereItem;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.entity.projectile.thrown.EggEntity;

public final class BoundMobBehavior {
    private static final int MINING_HELP_DELAY_TICKS = 40;
    private static final int MINING_TARGET_TIMEOUT_TICKS = 160;
    private static final double MINING_MOVE_SPEED = 1.15D;
    private static final double COMBAT_MOVE_SPEED = 1.25D;
    private static final double MINING_REACH_DISTANCE_SQUARED = 9.0D;
    private static final double MELEE_DISTANCE_SQUARED = 6.25D;
    private static final double HOSTILE_SEARCH_RANGE = 18.0D;
    private static final double PLAYER_ATTACK_TARGET_RANGE = 40.0D;

    private static final Map<UUID, MiningTarget> MINING_TARGETS = new HashMap<>();
    private static final Map<UUID, UUID> PLAYER_ATTACK_TARGETS = new HashMap<>();
    private static final Map<UUID, Float> BLOCK_PROGRESS = new HashMap<>();

    private BoundMobBehavior() {
    }

    public static void register() {
        AttackBlockCallback.EVENT.register(BoundMobBehavior::onAttackBlock);
        AttackEntityCallback.EVENT.register(BoundMobBehavior::onAttackEntity);
        ServerTickEvents.END_WORLD_TICK.register(BoundMobBehavior::tickWorld);
    }

    private static ActionResult onAttackBlock(PlayerEntity player, World world, Hand hand, BlockPos pos, Direction direction) {
        if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            UUID playerUuid = serverPlayer.getUuid();
            MiningTarget current = MINING_TARGETS.get(playerUuid);
            long time = world.getTime();

            if (current == null || !current.pos.equals(pos)) {
                MINING_TARGETS.put(playerUuid, new MiningTarget(pos.toImmutable(), time, time, 0.0F));
            } else {
                current.lastHitTime = time;
            }
        }

        return ActionResult.PASS;
    }

    private static ActionResult onAttackEntity(
        PlayerEntity player,
        World world,
        Hand hand,
        Entity entity,
        EntityHitResult hitResult
    ) {
        if (!world.isClient() && entity instanceof LivingEntity livingEntity && !(livingEntity instanceof PlayerEntity)) {
            PLAYER_ATTACK_TARGETS.put(player.getUuid(), livingEntity.getUuid());
        }

        return ActionResult.PASS;
    }

    private static void tickWorld(ServerWorld world) {
        long time = world.getTime();
        MINING_TARGETS.entrySet().removeIf(entry -> time - entry.getValue().lastHitTime > MINING_TARGET_TIMEOUT_TICKS);

        for (ServerPlayerEntity player : world.getPlayers()) {
            tickPlayerBoundMobs(world, player);
        }
    }

    private static void tickPlayerBoundMobs(ServerWorld world, ServerPlayerEntity player) {
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            Optional<UUID> releasedUuid = WoodenContainmentSphereItem.getReleasedBoundEntityUuidFor(stack, player.getUuid());
            if (releasedUuid.isEmpty()) {
                continue;
            }

            UUID releasedEntityUuid = releasedUuid.get();
            Entity entity = world.getServer().getOverworld().getEntity(releasedEntityUuid);
            if (entity == null) {
                entity = findEntity(world, releasedEntityUuid);
            }

            if (entity == null) {
                if (WoodenContainmentSphereItem.markReleasedCreeperExploded(stack, releasedEntityUuid, world)) {
                    player.getInventory().markDirty();
                }

                continue;
            }

            if (entity instanceof MobEntity mob && mob.isAlive()) {
                tickBoundMob(world, player, mob);
            }
        }
    }

    private static Entity findEntity(ServerWorld currentWorld, UUID uuid) {
        for (ServerWorld serverWorld : currentWorld.getServer().getWorlds()) {
            Entity entity = serverWorld.getEntity(uuid);
            if (entity != null) {
                return entity;
            }
        }

        return null;
    }

    private static void tickBoundMob(ServerWorld world, ServerPlayerEntity owner, MobEntity mob) {
        if (mob.getWorld() != world) {
            return;
        }

        pacifyAgainstPlayers(mob);

        LivingEntity target = findCombatTarget(world, owner, mob);
        if (target != null) {
            fightTarget(world, mob, target);
            return;
        }

        helpMine(world, owner, mob);
    }

    private static LivingEntity findCombatTarget(ServerWorld world, ServerPlayerEntity owner, MobEntity mob) {
        UUID playerTargetUuid = PLAYER_ATTACK_TARGETS.get(owner.getUuid());
        if (playerTargetUuid != null) {
            Entity playerTarget = findEntity(world, playerTargetUuid);
            if (playerTarget instanceof LivingEntity livingTarget && !(livingTarget instanceof PlayerEntity) && livingTarget.isAlive()
                && livingTarget != owner
                && livingTarget.squaredDistanceTo(owner) <= PLAYER_ATTACK_TARGET_RANGE * PLAYER_ATTACK_TARGET_RANGE) {
                return livingTarget;
            }
        }

        Box searchBox = mob.getBoundingBox().expand(HOSTILE_SEARCH_RANGE);
        LivingEntity nearestHostile = null;
        double nearestDistance = Double.MAX_VALUE;

        for (Entity entity : world.getOtherEntities(mob, searchBox, entity -> entity instanceof HostileEntity)) {
            if (entity instanceof LivingEntity hostile && hostile.isAlive() && mob.canSee(hostile)) {
                if (shouldPassiveIgnoreBoundHostile(world, owner, mob, hostile)) {
                    continue;
                }

                double distance = hostile.squaredDistanceTo(mob);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearestHostile = hostile;
                }
            }
        }

        return nearestHostile;
    }

    private static void fightTarget(ServerWorld world, MobEntity mob, LivingEntity target) {
        if (target instanceof PlayerEntity) {
            pacifyAgainstPlayers(mob);
            return;
        }

        mob.setTarget(target);
        mob.getLookControl().lookAt(target, 30.0F, 30.0F);

        if (mob.squaredDistanceTo(target) > MELEE_DISTANCE_SQUARED) {
            mob.getNavigation().startMovingTo(target, COMBAT_MOVE_SPEED);
            return;
        }

        mob.getNavigation().stop();

        if ((world.getTime() + mob.getId()) % 20L == 0L) {
            target.damage(world.getDamageSources().mobAttack(mob), getAttackDamage(mob));
        }

        if (mob instanceof ChickenEntity && world.getRandom().nextInt(35) == 0) {
            shootEgg(world, mob, target);
        }

        if (isCowLike(mob) && world.getRandom().nextInt(35) == 0) {
            shootMilk(world, mob, target);
        }
    }

    private static boolean shouldPassiveIgnoreBoundHostile(
        ServerWorld world,
        ServerPlayerEntity owner,
        MobEntity mob,
        LivingEntity target
    ) {
        if (!(mob instanceof PassiveEntity) || !(target instanceof HostileEntity) || !isReleasedBoundMob(world, target.getUuid())) {
            return false;
        }

        return !isTargetingOwner(target, owner);
    }

    private static boolean isTargetingOwner(LivingEntity target, ServerPlayerEntity owner) {
        return target instanceof MobEntity targetMob
            && targetMob.getTarget() != null
            && targetMob.getTarget().getUuid().equals(owner.getUuid());
    }

    private static boolean isReleasedBoundMob(ServerWorld world, UUID entityUuid) {
        for (ServerPlayerEntity player : world.getServer().getPlayerManager().getPlayerList()) {
            for (int slot = 0; slot < player.getInventory().size(); slot++) {
                Optional<UUID> releasedUuid = WoodenContainmentSphereItem.getReleasedBoundEntityUuidFor(
                    player.getInventory().getStack(slot),
                    player.getUuid()
                );
                if (releasedUuid.isPresent() && releasedUuid.get().equals(entityUuid)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void shootEgg(ServerWorld world, MobEntity mob, LivingEntity target) {
        EggEntity egg = new EggEntity(world, mob);
        Vec3d direction = target.getPos().add(0.0D, target.getHeight() * 0.5D, 0.0D).subtract(mob.getPos()).normalize();
        egg.setVelocity(direction.x, direction.y + 0.1D, direction.z, 1.5F, 1.0F);
        world.spawnEntity(egg);
        target.damage(world.getDamageSources().thrown(egg, mob), 2.0F);
    }

    private static void shootMilk(ServerWorld world, MobEntity mob, LivingEntity target) {
        Vec3d targetPos = target.getPos().add(0.0D, target.getHeight() * 0.5D, 0.0D);
        world.spawnParticles(ParticleTypes.CLOUD, targetPos.x, targetPos.y, targetPos.z, 18, 0.25D, 0.25D, 0.25D, 0.02D);
        target.damage(world.getDamageSources().mobAttack(mob), 3.0F);
    }

    private static float getAttackDamage(MobEntity mob) {
        try {
            return Math.max(1.0F, (float) mob.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE));
        } catch (IllegalArgumentException ignored) {
            return 1.0F;
        }
    }

    private static void pacifyAgainstPlayers(MobEntity mob) {
        if (mob.getTarget() instanceof PlayerEntity) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    private static void helpMine(ServerWorld world, ServerPlayerEntity owner, MobEntity mob) {
        MiningTarget target = MINING_TARGETS.get(owner.getUuid());
        if (target == null || world.getTime() - target.startTime < MINING_HELP_DELAY_TICKS) {
            return;
        }

        BlockState state = world.getBlockState(target.pos);
        if (state.isAir() || state.getHardness(world, target.pos) < 0.0F) {
            clearMiningTarget(owner.getUuid(), mob, world, target);
            return;
        }

        Vec3d blockCenter = Vec3d.ofCenter(target.pos);
        mob.getLookControl().lookAt(blockCenter);

        if (mob.squaredDistanceTo(blockCenter) > MINING_REACH_DISTANCE_SQUARED) {
            mob.getNavigation().startMovingTo(blockCenter.x, blockCenter.y, blockCenter.z, MINING_MOVE_SPEED);
            return;
        }

        mob.getNavigation().stop();
        boolean hasHands = hasHands(mob);
        float playerDelta = state.calcBlockBreakingDelta(owner, world, target.pos);
        float helperDelta = playerDelta * (hasHands ? 1.0F : 0.5F);
        float playerBoost = playerDelta * (hasHands ? 0.10F : 0.05F);
        float progress = BLOCK_PROGRESS.getOrDefault(mob.getUuid(), 0.0F) + helperDelta + playerBoost;

        if (progress >= 1.0F) {
            world.breakBlock(target.pos, true, mob, 512);
            clearMiningTarget(owner.getUuid(), mob, world, target);
            return;
        }

        BLOCK_PROGRESS.put(mob.getUuid(), progress);
        world.setBlockBreakingInfo(mob.getId(), target.pos, Math.min(9, (int) (progress * 10.0F)));
    }

    private static void clearMiningTarget(UUID ownerUuid, MobEntity mob, ServerWorld world, MiningTarget target) {
        MINING_TARGETS.remove(ownerUuid);
        BLOCK_PROGRESS.remove(mob.getUuid());
        world.setBlockBreakingInfo(mob.getId(), target.pos, -1);
    }

    private static boolean hasHands(MobEntity mob) {
        String name = mob.getClass().getSimpleName().toLowerCase();
        return name.contains("villager")
            || name.contains("allay")
            || name.contains("piglin")
            || name.contains("zombie")
            || name.contains("skeleton")
            || name.contains("witch")
            || name.contains("illager");
    }

    private static boolean isCowLike(MobEntity mob) {
        String name = mob.getClass().getSimpleName().toLowerCase();
        return name.contains("cow") || name.contains("mooshroom");
    }

    private static final class MiningTarget {
        private final BlockPos pos;
        private final long startTime;
        private long lastHitTime;

        private MiningTarget(BlockPos pos, long startTime, long lastHitTime, float progress) {
            this.pos = pos;
            this.startTime = startTime;
            this.lastHitTime = lastHitTime;
        }
    }
}
