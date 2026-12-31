package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.List;

/** 护盾、免疫、供氧与治疗。 */
public final class SurvivalEffects {
    private SurvivalEffects() {}

    public static void rechargeShield(Mob pet, int level) {
        if (pet.level().isClientSide()) return;
        int bars = TameableUtils.getBlazingProtectionBars(pet);
        if (bars < 2 * level) {
            int cooldown = TameableUtils.getBlazingProtectionCooldown(pet);
            if (cooldown > 0) {
                cooldown--;
            } else {
                TameableUtils.setBlazingProtectionBars(pet, bars + 1);
                cooldown = 200;
            }
            TameableUtils.setBlazingProtectionCooldown(pet, cooldown);
        }
    }

    public static void immunity(Mob pet, int level) {
        if (pet.level().isClientSide()) return;
        int i = TameableUtils.getImmuneTime(pet);
        if (i > 0) {
            TameableUtils.setImmuneTime(pet, i - 1);
        }
    }

    public static void resistPoison(Mob pet, int level) {
        if (!pet.hasEffect(MobEffects.POISON)) return;
        pet.removeEffect(MobEffects.POISON);
    }

    public static void amphibious(Mob pet, int level) {
        pet.setAirSupply(pet.getMaxAirSupply());
    }

    public static void healingAura(Mob pet, int level) {
        if (pet.level().isClientSide()) return;
        int time = TameableUtils.getHealingAuraTime(pet);
        if (time > 0) {
            List<LivingEntity> hurtNearby = TameableUtils.getAuraHealables(pet);
            for (LivingEntity needsHealing : hurtNearby) {
                if (!needsHealing.hasEffect(MobEffects.REGENERATION)) {
                    needsHealing.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, level - 1));
                }
            }
            time--;
            if (time == 0) time = -600 - pet.getRandom().nextInt(600);
        } else if (time < 0) {
            time++;
        } else if ((pet.tickCount + pet.getId()) % 200 == 0 || TameableUtils.getHealingAuraImpulse(pet)) {
            List<LivingEntity> hurtNearby = TameableUtils.getAuraHealables(pet);
            if (!hurtNearby.isEmpty()) time = 200;
            TameableUtils.setHealingAuraImpulse(pet, false);
        }
        TameableUtils.setHealingAuraTime(pet, time);
    }
}
