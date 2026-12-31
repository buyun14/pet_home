package com.github.yzqdev.pethome.enchantment.combat;

import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.registry.PHEntityRegistry;
import com.github.yzqdev.pethome.registry.PHParticleRegistry;
import com.github.yzqdev.pethome.registry.PHSoundRegistry;
import com.github.yzqdev.pethome.server.entity.ChainLightningEntity;
import com.github.yzqdev.pethome.server.entity.GiantBubbleEntity;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** 受击方未拦截时，按原顺序应用宠物攻击附魔。 */
public final class PetOffense {
    private PetOffense() {}

    public static void apply(LivingIncomingDamageEvent event, LivingEntity attacker) {
        if (!TameableUtils.isTamed(attacker)) return;
        var victim = event.getEntity();
        var enchants = PetEnchantmentService.lookup(attacker);
        int lightning = enchants.level(PHEnchantments.CHAIN_LIGHTNING);
        if (lightning > 0) chainLightning(victim, attacker, lightning);
        int vampire = enchants.level(PHEnchantments.VAMPIRE);
        if (vampire > 0 && attacker.getHealth() < attacker.getMaxHealth()) {
            drain(victim, attacker, event.getAmount(), vampire);
        }
        int bubbling = enchants.level(PHEnchantments.BUBBLING);
        if (bubbling > 0) bubble(victim, bubbling);
        if (enchants.has(PHEnchantments.FROST_FANG)) freeze(victim, attacker);
        if (enchants.has(PHEnchantments.WARPING_BITE)) warp(victim, attacker);

        // 未附魔宠物的有效攻击也能触发附近治疗者。
        for (LivingEntity healer : TameableUtils.getNearbyHealers(victim)) {
            TameableUtils.setHealingAuraImpulse(healer, true);
        }
    }

    private static void chainLightning(LivingEntity victim, LivingEntity attacker, int lightningLevel) {
        ChainLightningEntity lightning = PHEntityRegistry.CHAIN_LIGHTNING.get().create(victim.level(), EntitySpawnReason.EVENT);
        if (lightning != null) {
            lightning.setCreatorEntityID(attacker.getId());
            lightning.setFromEntityID(attacker.getId());
            lightning.setToEntityID(victim.getId());
            lightning.copyPosition(victim);
            lightning.setChainsLeft(3 + lightningLevel * 3);

            if (victim.level() instanceof ServerLevel victimLevel) {
                victimLevel.addFreshEntity(lightning);
            }
            victim.playSound(PHSoundRegistry.CHAIN_LIGHTNING.get(), 1F, 1F);
        }
    }

    private static void drain(LivingEntity victim, LivingEntity attacker, float amount, int vampireLevel) {
        float healAmount = Mth.clamp(amount * vampireLevel * 0.5F, 1F, 10F);
        attacker.heal(healAmount);
        if (victim.level() instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 5 + victim.getRandom().nextInt(3); i++) {
                double f1 = victim.getRandomX(0.7F);
                double f2 = victim.getY(0.4F + victim.getRandom().nextFloat() * 0.2F);
                double f3 = victim.getRandomZ(0.7F);
                Vec3 motion = attacker.getEyePosition().subtract(f1, f2, f3).normalize().scale(0.2F);
                serverLevel.sendParticles(PHParticleRegistry.VAMPIRE.get(), f1, f2, f3, 1, motion.x, motion.y, motion.z, 0.2F);
            }
        }
    }

    private static void bubble(LivingEntity victim, int bubblingLevel) {
        if (!(victim.getRootVehicle() instanceof GiantBubbleEntity) && (victim.onGround() || victim.isInWater() || victim.isInLava())) {
            GiantBubbleEntity bubble = PHEntityRegistry.GIANT_BUBBLE.get().create(victim.level(), EntitySpawnReason.EVENT);
            if (bubble != null) {
                bubble.copyPosition(victim);
                victim.startRiding(bubble, true, false);
                bubble.setpopsIn(bubblingLevel * 40 + 40);

                if (victim.level() instanceof ServerLevel victimLevel) {
                    victimLevel.addFreshEntity(bubble);
                }
                victim.playSound(PHSoundRegistry.GIANT_BUBBLE_INFLATE.get(), 1F, 1F);
            }
        }
    }

    private static void freeze(LivingEntity victim, LivingEntity attacker) {
        victim.setTicksFrozen(victim.getTicksRequiredToFreeze() + 200);
        Vec3 vec3 = victim.getEyePosition().subtract(attacker.getEyePosition()).normalize().scale(attacker.getBbWidth() + 0.5F);
        Vec3 particlePos = attacker.getEyePosition().add(vec3);
        if (victim.level() instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 3 + attacker.getRandom().nextInt(3); i++) {
                float f1 = 0.2F * (attacker.getRandom().nextFloat() - 1.0F);
                float f2 = 0.2F * (attacker.getRandom().nextFloat() - 1.0F);
                float f3 = 0.2F * (attacker.getRandom().nextFloat() - 1.0F);
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, particlePos.x + f1, particlePos.y + f2, particlePos.z + f3, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        TameableUtils.setFrozenTimeTag(victim, 60);
    }

    private static void warp(LivingEntity victim, LivingEntity attacker) {
        for (int i = 0; i < 16; ++i) {
            double d3 = victim.getX() + (attacker.getRandom().nextDouble() - 0.5D) * 16.0D;
            double d4 = Mth.clamp(victim.getY() + (double) (attacker.getRandom().nextInt(16) - 8), victim.level().getMinY(), victim.level().getMinY() + ((ServerLevel) victim.level()).getLogicalHeight() - 1);
            double d5 = victim.getZ() + (attacker.getRandom().nextDouble() - 0.5D) * 16.0D;
            if (victim.randomTeleport(d3, d4, d5, true, net.minecraft.tags.BlockTags.ENDERMAN_DOES_NOT_TELEPORT_TO)) {
                SoundEvent soundevent = victim instanceof Fox ? SoundEvents.FOX_TELEPORT : SoundEvents.CHORUS_FRUIT_TELEPORT;
                victim.playSound(soundevent, 1.0F, 1.0F);
                break;
            }
        }
    }
}
