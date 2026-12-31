package com.github.yzqdev.pethome.enchantment.combat;

import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.registry.PHEffects;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** 伤害计算前的暴力附魔与结算后的混乱、分担、麻痹。 */
public final class DamageEffects {
    private DamageEffects() {}

    public static void beforeDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)
                || !PetEnchantmentService.hasEnchant(attacker, PHEnchantments.VIOLENT)) return;
        var monster = event.getEntity();
        var chance = monster.level().getRandom().nextFloat();
        // 26.x 伤害管线禁止在 Pre 里把受害者杀死：LivingEntity.actuallyHurt 在 CommonHooks.onLivingDamagePre
        // 返回后立即 Preconditions.checkArgument(!this.dead, ...)，此处 die() 会抛 IllegalArgumentException
        // 并冒泡成 "Ticking entity" 崩溃。改为把伤害抬到必死值，由 hurtServer 在管线末端按原版流程
        // die(source)（图腾保护/掉落/死亡音效/Death 事件均照常），效果等价于旧实现的即死。
        if (chance < 0.01) {
            event.setNewDamage(monster.getHealth() + 1.0F);
        } else if (chance < 0.11) {
            monster.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 5));
        } else if (chance < 0.21) {
            paralyze(monster, 20);
        } else if (chance < 0.41) {
            event.setNewDamage(event.getOriginalDamage() + 3);
        } else if (chance < 0.60) {
            monster.igniteForTicks(20 * 5);
        } else if (chance < 0.7) {
            if (monster.getHealth() > 30) {
                event.setNewDamage(monster.getHealth() / 3);
            } else {
                event.setNewDamage(event.getOriginalDamage() + 5);
            }

        } else if (chance < 0.8) {
            monster.addEffect(new MobEffectInstance(PHEffects.DRUNK, 20 * 5));
        } else {
            monster.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 1 * 20, 50, false, false));
            monster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1 * 20, 50, false, false));
        }
    }

    public static void afterDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        var hurtEntity = event.getEntity();
        var enchants = PetEnchantmentService.lookup(hurtEntity);
        if (enchants.has(PHEnchantments.CHAOS)) {
            attacker.addEffect(new MobEffectInstance(PHEffects.DRUNK, 120, 1));
        }
        if (enchants.has(PHEnchantments.SHARE)) {
            var enemies = TameableUtils.getNearbyMobs(hurtEntity, 20).stream().filter(Enemy.class::isInstance).toList();
            if (enemies.size() > 1 && hurtEntity.level() instanceof ServerLevel level) {
                float damage = (float) (event.getOriginalDamage() * 0.3);
                for (var enemy : enemies) enemy.hurtServer(level, event.getSource(), damage);
            }
        }
        int paralysis = enchants.level(PHEnchantments.PARALYSIS);
        if (paralysis > 0) paralyze(attacker, paralysis * 20);
    }

    private static void paralyze(LivingEntity target, int duration) {
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 100, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, duration, 100, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 100, false, false));
    }
}
