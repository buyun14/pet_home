package com.github.yzqdev.pethome.enchantment.combat;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.registry.PHDamageTypes;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.server.entity.RecallBallEntity;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.damagesource.DamageSource;

import java.util.UUID;

/** 受击方的免疫、护盾、虹吸与收回。返回是否拦截本次伤害。 */
public final class PetDefense {
    private PetDefense() {}

    public static boolean blocks(LivingEntity victim, LivingEntity attacker, DamageSource source, float amount) {
        if (!TameableUtils.isTamed(victim) || source.is(PHDamageTypes.SIPHON)) return false;
        var enchants = PetEnchantmentService.lookup(victim);

        boolean immune = false;
        int immunity = enchants.level(PHEnchantments.IMMUNITY_FRAME);
        if (immunity > 0) {
            if (TameableUtils.getImmuneTime(victim) <= 0) {
                TameableUtils.setImmuneTime(victim, 20 + immunity * 20);
            } else {
                immune = true;
            }
        }
        // 免疫窗口内仍按原规则结算烈焰护盾。拦截后不再虹吸、召回或触发攻击附魔。
        if (enchants.has(PHEnchantments.BLAZING_PROTECTION) && shield(victim, attacker, source, amount)) return true;
        if (immune) return true;
        // generic_kill 的伤害为 Float.MAX_VALUE，不能转移给主人。
        if (enchants.has(PHEnchantments.HEALTH_SIPHON) && !source.is(DamageTypes.GENERIC_KILL)
                && siphon(victim, attacker, source, amount)) return true;
        return enchants.has(PHEnchantments.TOTAL_RECALL) && victim.getHealth() - amount <= 2.0D && recall(victim);
    }

    private static boolean shield(LivingEntity victim, LivingEntity attacker, DamageSource source, float amount) {
        int bars = TameableUtils.getBlazingProtectionBars(victim);
        if (bars > 0) {
            if (!TameableUtils.hasSameOwnerAs(attacker, victim)) {
                attacker.igniteForTicks(20 * (5 + victim.getRandom().nextInt(3)));
                attacker.knockback(0.4, victim.getX() - attacker.getX(), victim.getZ() - attacker.getZ(), source, amount);
            }
            if (victim.level() instanceof ServerLevel serverLevel) {
                for (int i = 0; i < 3 + victim.getRandom().nextInt(3); i++) {
                    serverLevel.sendParticles(ParticleTypes.FLAME, victim.getRandomX(0.8F), victim.getRandomY(), victim.getRandomZ(0.8F), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            victim.playSound(PlatformServices.get().registry().blazingProtectionSound(), 1, victim.getVoicePitch());
            TameableUtils.setBlazingProtectionBars(victim, bars - 1);
            TameableUtils.setBlazingProtectionCooldown(victim, 600);
            return true;
        }
        return false;
    }

    private static boolean siphon(LivingEntity victim, LivingEntity attacker, DamageSource source, float amount) {
        Entity owner = TameableUtils.getOwnerOf(victim);
        if (owner != null && owner.isAlive() && owner.distanceTo(victim) < 100 && owner != victim) {
            if (owner.level() instanceof ServerLevel ownerLevel) {
                owner.hurtServer(ownerLevel, source, amount);
            }
            // 取消原始伤害会让原版跳过 resolveMobResponsibleForDamage（仇恨记录），宠物失去反击目标；
            // 此处手动补记，与未附魔时行为一致（复刻原版的 NO_ANGER 过滤）
            if (!source.is(DamageTypeTags.NO_ANGER)) {
                victim.setLastHurtByMob(attacker);
            }
            if (victim.level() instanceof ServerLevel victimLevel) {
                victim.hurtServer(victimLevel, PHDamageTypes.causeSiphonDamage(owner.level().registryAccess()), 0.0F);
            }
            return true;
        }
        return false;
    }

    private static boolean recall(LivingEntity victim) {
        UUID ownerUUID = TameableUtils.getOwnerUUIDOf(victim);
        if (ownerUUID != null) {
            if (victim instanceof Mob mob) mob.playAmbientSound();
            victim.playSound(SoundEvents.ENDER_CHEST_CLOSE, 1.0F, 1.5F);

            RecallBallEntity recallBall = PlatformServices.get().registry().recallBallEntity().create(victim.level(), EntitySpawnReason.EVENT);
            if (recallBall != null) {
                recallBall.setOwnerUUID(ownerUUID);
                // 26.1: addAdditionalSaveData 改为写入 ValueOutput
                TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, victim.registryAccess());
                PetLifecycleService.beforeCapture(victim);
                victim.saveWithoutId(output);
                CompoundTag tag = output.buildResult();
                recallBall.setContainedData(tag);
                recallBall.setContainedEntityType(BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString());
                recallBall.setPos(victim.getX(), Math.max(victim.getY(), victim.level().getMinY() + 1), victim.getZ());
                recallBall.setYRot(victim.getYRot());
                recallBall.setPermanentlyInvulnerable(true);

                victim.stopRiding();

                if (victim.level() instanceof ServerLevel victimLevel && victimLevel.addFreshEntity(recallBall)) {
                    // 罗盘档案标记「宝盒中」，位置改为宝盒落点（否则罗盘找不到实体、召回必失败）
                    PetLifecycleService.onPetCapturedByRecallBall(victim, recallBall);
                    // capture 需要宠物仍存活以便懒建档；先建档再 discard。
                    victim.discard();
                }
                return true;
            }
        }
        return false;
    }
}
