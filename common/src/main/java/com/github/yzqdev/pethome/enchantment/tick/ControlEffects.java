package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.server.entity.GiantBubbleEntity;
import com.github.yzqdev.pethome.server.entity.PsychicWallEntity;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** 诅咒、引导、念力墙与磁力。 */
public final class ControlEffects {
    private ControlEffects() {}

    public static void blight(Mob pet, int level) {
        destroyRandomPlants(pet);
    }

    public static void infamy(Mob pet, int level) {
        aggroRandomMonsters(pet);
    }

    public static void intimidation(Mob pet, int level) {
        scareRandomMonsters(pet, level);
    }

    public static void shepherd(Mob pet, int level) {
        attractAnimals(pet, level * 3);
    }

    public static void psychicWall(Mob pet, int level) {
        if (pet.level().isClientSide()) return;
        int cooldown = TameableUtils.getPsychicWallCooldown(pet);
        if (cooldown > 0) {
            TameableUtils.setPsychicWallCooldown(pet, cooldown - 1);
        } else {
            Entity blocking = null;
            Entity blockingFrom = null;
            if (pet.getTarget() != null) {
                blocking = pet.getTarget();
                blockingFrom = pet;
            } else if (TameableUtils.getOwnerOf(pet) instanceof LivingEntity owner) {
                if (owner.getLastHurtByMob() != null && owner.getLastHurtByMob().isAlive() && !TameableUtils.hasSameOwnerAs(pet, owner.getLastHurtByMob())) {
                    blocking = owner.getLastHurtByMob();
                    blockingFrom = owner;
                } else if (owner.getLastHurtMob() != null && owner.getLastHurtMob().isAlive() && !TameableUtils.hasSameOwnerAs(pet, owner.getLastHurtMob())) {
                    blocking = owner.getLastHurtMob();
                    blockingFrom = owner;
                }
            }
            if (blocking != null) {
                int width = level + 1;
                float yAdd = blocking.getBbHeight() * 0.5F + width * 0.5F;
                Vec3 avg = blockingFrom.position().add(0, yAdd, 0).add(blocking.position().add(0, yAdd, 0)).scale(0.5D);
                avg = new Vec3(avg.x, Math.floor(avg.y), avg.z);
                Vec3 rotationFrom = avg.subtract(blockingFrom.position().add(0, yAdd, 0));

                Direction dir = Direction.getApproximateNearest(rotationFrom.x, rotationFrom.y, rotationFrom.z);
                PsychicWallEntity wall = PlatformServices.get().registry().psychicWallEntity().create(pet.level(), EntitySpawnReason.EVENT);
                wall.setPos(avg.x, avg.y, avg.z);
                wall.setBlockWidth(width);
                wall.setCreatorId(pet.getUUID());
                wall.setLifespan(level * 100);
                wall.setWallDirection(dir);

                if (pet.level() instanceof ServerLevel petLevel) {
                    petLevel.addFreshEntity(wall);
                }
                TameableUtils.setPsychicWallCooldown(pet, level * 200 + 40);
            }
        }
    }

    /** magnetic 附魔：服务端维护攻击目标并互相吸近；客户端画磁力拉线粒子。目标不能骑在巨泡上（防循环）。 */
    public static void magnetic(Mob mob, int level) {
        Entity sucking = TameableUtils.getPetAttackTarget(mob);
        if (!mob.level().isClientSide()) {
            if (mob.getTarget() == null || !mob.getTarget().isAlive() || mob.distanceTo(mob.getTarget()) < 0.5F + mob.getBbWidth() || mob.getRootVehicle() instanceof GiantBubbleEntity) {
                if (TameableUtils.getPetAttackTargetID(mob) != -1) TameableUtils.setPetAttackTarget(mob, -1);
            } else {
                TameableUtils.setPetAttackTarget(mob, mob.getTarget().getId());
            }
        } else if (sucking != null) {
            double dist = mob.distanceTo(sucking);
            Vec3 start = mob.position().add(0, mob.getBbHeight() * 0.5F, 0);
            Vec3 end = sucking.position().add(0, sucking.getBbHeight() * 0.5F, 0).subtract(start);
            for (float step = mob.getBbWidth() + 0.8F; step < (int) Math.ceil(dist); step++) {
                Vec3 vec = start.add(end.scale(step / dist));
                mob.level().addParticle(PlatformServices.get().registry().magnetParticle(), vec.x + 0.5 * (mob.getRandom().nextFloat() - 0.5), vec.y + 0.5 * (mob.getRandom().nextFloat() - 0.5), vec.z + 0.5 * (mob.getRandom().nextFloat() - 0.5), 0, 0, 0);
            }
        }
        if (sucking != null) {
            if (mob.tickCount % 15 == 0) mob.playSound(PlatformServices.get().registry().magnetLoopSound(), 1F, 1F);
            mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.88D, 1.0D, 0.88D));
            Vec3 move = new Vec3(mob.getX() - sucking.getX(), mob.getY() - (double) sucking.getEyeHeight() / 2.0D - sucking.getY(), mob.getZ() - sucking.getZ());
            sucking.setDeltaMovement(sucking.getDeltaMovement().add(move.normalize().scale(mob.onGround() ? 0.15D : 0.05D)));
        }
    }

    public static void destroyRandomPlants(LivingEntity living) {
        if ((living.tickCount + living.getId()) % 200 != 0 || !(living.level() instanceof ServerLevel level)
                || !level.getGameRules().get(GameRules.MOB_GRIEFING)) return;

        BlockPos center = living.blockPosition();
        RandomSource random = living.getRandom();
        int remaining = 2 + random.nextInt(2);
        // 随机起点，避免限额总被同一侧的植物占用。只访问已加载区块。
        int start = random.nextInt(75);
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 75 && remaining > 0; i++) {
            int index = (start + i) % 75;
            pos.setWithOffset(center, index % 5 - 2, index / 25 - 1, index / 5 % 5 - 2);
            if (random.nextInt(4) != 0 || !level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            BlockState replacement;
            if (state.is(BlockTags.FLOWERS) || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.CROPS)) {
                replacement = Blocks.AIR.defaultBlockState();
            } else if (state.is(Blocks.FARMLAND)
                    || (state.is(BlockTags.DIRT) && !state.is(Blocks.DIRT) && !state.is(Blocks.COARSE_DIRT))) {
                replacement = (random.nextBoolean() ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState();
            } else {
                continue;
            }
            if (!level.setBlockAndUpdate(pos.immutable(), replacement)) continue;
            remaining--;
            for (int j = 0; j < 1 + random.nextInt(2); j++) {
                level.sendParticles(PlatformServices.get().registry().blightParticle(),
                        pos.getX() + random.nextFloat(), pos.getY() + (replacement.isAir() ? random.nextFloat() : 1),
                        pos.getZ() + random.nextFloat(), 0, 0.0D, 0.08D, 0.0D, 1.0D);
            }
        }
    }

    public static void aggroRandomMonsters(LivingEntity attractor) {
        if (attractor.level().isClientSide()) {
            return;
        }
        if ((attractor.tickCount + attractor.getId()) % 400 == 0) {
            Predicate<Entity> notOnTeamAndMonster = (animal) -> animal instanceof Enemy && !TameableUtils.hasSameOwnerAs((LivingEntity) animal, attractor) && animal.distanceTo(attractor) > 3 + attractor.getBbWidth() * 1.6F;
            List<Mob> list = attractor.level().getEntitiesOfClass(Mob.class, attractor.getBoundingBox().inflate(20, 8, 20), EntitySelector.NO_SPECTATORS.and(notOnTeamAndMonster));
            list.sort(Comparator.comparingDouble(attractor::distanceToSqr));
            if (!list.isEmpty()) {
                list.get(0).setTarget(attractor);
            }
        }
    }

    public static void scareRandomMonsters(LivingEntity scary, int level) {
        if (scary.level().isClientSide()) {
            return;
        }
        boolean interval = (scary.tickCount + scary.getId()) % Math.max(140, 600 - level * 200) == 0;
        if (interval || scary.hurtTime == 4 || TameableUtils.getIntimidationCooldown(scary) > 0) {
            Predicate<Entity> notOnTeamAndMonster = (animal) -> animal instanceof Monster && !TameableUtils.hasSameOwnerAs((LivingEntity) animal, scary) && animal.distanceTo(scary) > 3 + scary.getBbWidth() * 1.6F;
            List<PathfinderMob> list = scary.level().getEntitiesOfClass(PathfinderMob.class, scary.getBoundingBox().inflate(10 * level, 8 * level, 10 * level), EntitySelector.NO_SPECTATORS.and(notOnTeamAndMonster));
            list.sort(Comparator.comparingDouble(scary::distanceToSqr));
            if (!list.isEmpty()) {
                if (TameableUtils.getIntimidationCooldown(scary) > 0 && !interval) {
                    TameableUtils.setIntimidationCooldown(scary, TameableUtils.getIntimidationCooldown(scary) - 1);
                } else {
                    Vec3 rots = list.get(0).getEyePosition().subtract(scary.getEyePosition()).normalize();
                    float f = Mth.sqrt((float) (rots.x * rots.x + rots.z * rots.z));
                    double yRot = Math.atan2(-rots.z, -rots.x) * (double) (180F / (float) Math.PI) + 90F;
                    double xRot = Math.atan2(-rots.y, f) * (double) (180F / (float) Math.PI);
                    if (scary.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(PlatformServices.get().registry().intimidationParticle(), scary.getX(), scary.getY(), scary.getZ(), 0, scary.getId(), xRot, yRot, 1.0D);
                    }
                    TameableUtils.setIntimidationCooldown(scary, 70 * level);
                    if (scary instanceof Mob) {
                        ((Mob) scary).playAmbientSound();
                    }
                }
                for (PathfinderMob monster : list) {
                    Vec3 vec = LandRandomPos.getPosAway(monster, 11 * level, 7, scary.position());
                    if (vec != null) {
                        monster.getNavigation().moveTo(vec.x, vec.y, vec.z, 1.5D);
                    }
                }
            }
        }
    }

    public static void attractAnimals(LivingEntity attractor, int max) {
        if (attractor.level().isClientSide()) {
            return;
        }
        if ((attractor.tickCount + attractor.getId()) % 8 == 0) {
            Predicate<Entity> notOnTeam = (animal) -> !TameableUtils.hasSameOwnerAs((LivingEntity) animal, attractor) && animal.distanceTo(attractor) > 3 + attractor.getBbWidth() * 1.6F;
            List<Animal> list = attractor.level().getEntitiesOfClass(Animal.class, attractor.getBoundingBox().inflate(16, 8, 16), EntitySelector.NO_SPECTATORS.and(notOnTeam));
            list.sort(Comparator.comparingDouble(attractor::distanceToSqr));
            for (int i = 0; i < Math.min(max, list.size()); i++) {
                Animal e = list.get(i);
                e.setTarget(null);
                e.setLastHurtByMob(null);
                e.getNavigation().moveTo(attractor, 1.1D);
            }

        }
    }
}
