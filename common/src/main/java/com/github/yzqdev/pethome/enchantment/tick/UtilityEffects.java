package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.server.entity.FollowingJukeboxEntity;
import com.github.yzqdev.pethome.server.entity.HighlightedBlockEntity;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 跟随、探索与拾取效果。 */
public final class UtilityEffects {
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.parse("c:ores"));

    private UtilityEffects() {}

    public static void nightVision(Mob pet, int level) {
        if (pet.tickCount % 40 != 0 || !TameableUtils.isTamed(pet)) return;
        var owner = TameableUtils.getOwnerOf(pet);
        if (owner != null && owner.distanceToSqr(pet) < 10 && owner instanceof Player petOwner) {
            if (!petOwner.hasEffect(MobEffects.NIGHT_VISION)) {
                petOwner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60 * 5));
            }
        }
    }

    public static void voidCloud(Mob pet, int level) {
        if (pet.isInWater() || pet.fallDistance <= 3.0F || pet.onGround()) return;
        Entity owner = TameableUtils.getOwnerOf(pet);
        boolean shouldMoveToOwnerXZ = owner != null && Math.abs(owner.getY() - pet.getY()) < 1;
        double targetX = shouldMoveToOwnerXZ ? owner.getX() : pet.getX();
        double targetY = Math.max(pet.level().getMinY() + 0.5F, owner == null ? 64F : owner.getY() < pet.getY() ? owner.getY() + 0.6F : owner.getY(1.0F) + pet.getBbHeight());
        if (owner != null && owner.getRootVehicle() == pet) {
            targetY = Math.min(pet.level().getMinY() + 0.5F, pet.getY() - 0.5F);
        }
        double targetZ = shouldMoveToOwnerXZ ? owner.getZ() : pet.getZ();
        if (pet.verticalCollision) {
            pet.setOnGround(true);
            targetX += (pet.getRandom().nextFloat() - 0.5F) * 4;
            targetZ += (pet.getRandom().nextFloat() - 0.5F) * 4;
        }
        Vec3 move = new Vec3(targetX - pet.getX(), targetY - pet.getY(), targetZ - pet.getZ());
        pet.setDeltaMovement(pet.getDeltaMovement().add(move.normalize().scale(0.15D)).multiply(0.5F, 0.5F, 0.5F));
        if (pet.level() instanceof ServerLevel) {
            TameableUtils.setFallDistance(pet, (float) pet.fallDistance);
            ((ServerLevel) pet.level()).sendParticles(ParticleTypes.REVERSE_PORTAL, pet.getRandomX(1.5F), pet.getY() - pet.getRandom().nextFloat(), pet.getRandomZ(1.5F), 0, 0, -0.2F, 0, 1.0D);
        }
    }

    public static void oreScenting(Mob pet, int level) {
        if (pet.level().isClientSide() || !pet.isAlive()) return;
        int interval = 100 + Math.max(150, 550 - level * 100);
        detectRandomOres(pet, interval, 5 + level * 2, level * 50, level * 3);
    }

    public static void linkedInventory(Mob pet, int level) {
        if (!pet.canPickUpLoot()) pet.setCanPickUpLoot(true);
    }

    public static void insight(Mob pet, int level) {
        if (pet.tickCount % 20 != 0 || !(pet.level() instanceof ServerLevel serverLevel)) return;
        if (serverLevel.getMaxLocalRawBrightness(pet.getOnPos().above()) < 9) {
            applyGlowingEffect(pet, level);
        }
    }

    public static void discJockey(Mob pet, int level) {
        if (pet.tickCount % 10 != 0 || pet.level().isClientSide()) return;
        UUID jukeboxUUID = TameableUtils.getPetJukeboxUUID(pet);
        boolean alive =
                jukeboxUUID != null
                        && pet.level() instanceof ServerLevel serverLevel
                        && serverLevel.getEntity(jukeboxUUID) instanceof FollowingJukeboxEntity;
        if (!alive) {
            FollowingJukeboxEntity follower =
                    PlatformServices.get().registry().followingJukeboxEntity()
                            .create(pet.level(), EntitySpawnReason.MOB_SUMMONED);
            if (follower != null) {
                follower.setFollowingUUID(pet.getUUID());
                follower.copyPosition(pet);
                pet.level().addFreshEntity(follower);
                TameableUtils.setPetJukeboxUUID(pet, follower.getUUID());
            }
        }
    }

    public static void detectRandomOres(LivingEntity attractor, int interval, int range, int effectLength, int maxOres) {
        int tick = (attractor.tickCount + attractor.getId()) % interval;
        if (tick <= 30) {
            attractor.xRotO = attractor.getXRot();
            attractor.setXRot((float) Math.sin(tick * 0.6F) * 30F);
            Vec3 look = attractor.getEyePosition().add(attractor.getViewVector(1.0F).scale(attractor.getBbWidth()));
            if (attractor.level() instanceof ServerLevel serverLevel) {
                for (int i = 0; i < 3; i++) {
                    double x = attractor.getRandomX(2.0F);
                    double y = attractor.position().y;
                    double z = attractor.getRandomZ(2.0F);
                    serverLevel.sendParticles(PlatformServices.get().registry().sniffParticle(), x, y, z, 0, look.x, look.y, look.z, 1.0D);
                }
            }
        }
        if (tick == 30) {
            List<BlockPos> ores = new ArrayList<>();
            BlockPos blockpos = attractor.blockPosition();
            int half = range / 2;
            scan:
            for (int i = 0; i <= half && i >= -half; i = (i <= 0 ? 1 : 0) - i) {
                for (int j = 0; j <= range && j >= -range; j = (j <= 0 ? 1 : 0) - j) {
                    for (int k = 0; k <= range && k >= -range; k = (k <= 0 ? 1 : 0) - k) {
                        BlockPos offset = blockpos.offset(j, i, k);
                        BlockState state = attractor.level().getBlockState(offset);
                        if (state.is(ORES)) {
                            if (ores.size() < maxOres) {
                                ores.add(offset);
                            } else {
                                break scan;
                            }
                        }
                    }
                }
            }
            if (attractor.level() instanceof ServerLevel serverLevel) {
                for (BlockPos ore : ores) {
                    HighlightedBlockEntity highlight = PlatformServices.get().registry().highlightedBlockEntity().create(serverLevel, EntitySpawnReason.EVENT);
                    if (highlight != null) {
                        highlight.setPos(Vec3.atBottomCenterOf(ore));
                        highlight.setLifespan(effectLength);
                        highlight.setXRot(0);
                        highlight.setYRot(0);
                        serverLevel.addFreshEntity(highlight);
                    }
                }
            }
        }
    }

    public static void applyGlowingEffect(LivingEntity livingEntity, int enchantLevel) {
        var range = enchantLevel * 15;
        livingEntity.level().getEntitiesOfClass(LivingEntity.class, new AABB(livingEntity.getX() - range, livingEntity.getY() - range, livingEntity.getZ() - range,
                livingEntity.getX() + range, livingEntity.getY() + range, livingEntity.getZ() + range)).stream().filter(i -> i instanceof Enemy).forEach((entity) -> entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0)));
    }

    public static void xpTransfer(LivingEntity living) {
        for (ExperienceOrb experienceorb : living.level().getEntitiesOfClass(ExperienceOrb.class, living.getBoundingBox().inflate(3D))) {

            Vec3 vec3 = new Vec3(living.getX() - experienceorb.getX(), living.getY() + (double) living.getEyeHeight() / 2.0D - experienceorb.getY(), living.getZ() - experienceorb.getZ());
            double d0 = vec3.lengthSqr();
            if (d0 < 2.0D) {
                Entity owner = TameableUtils.getOwnerOf(living);
                if (owner instanceof Player player) {
                    player.giveExperiencePoints(experienceorb.getValue());
                }
                experienceorb.discard();

            }
            if (d0 < 64.0D) {
                double d1 = 1.0D - Math.sqrt(d0) / 8.0D;
                experienceorb.setDeltaMovement(experienceorb.getDeltaMovement().add(vec3.normalize().scale(d1 * d1 * 0.5D)));
            }
        }
    }
}
