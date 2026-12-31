package com.github.yzqdev.pethome.server.event;

import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.enchantment.combat.DamageEffects;
import com.github.yzqdev.pethome.enchantment.combat.ImpactProtection;
import com.github.yzqdev.pethome.enchantment.combat.PetDefense;
import com.github.yzqdev.pethome.enchantment.combat.PetOffense;
import com.github.yzqdev.pethome.util.FriendlyFireCommon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** 保留 NeoForge 的伤害阶段和优先级，友伤保护先于附魔结算。 */
@EventBusSubscriber(modid = PetHomeMod.MODID)
public class EntityHurtHandler {
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (FriendlyFireCommon.preventAttack(event.getEntity(), event.getSource(), event.getAmount())) {
            event.setCanceled(true);
            clearAggro(event.getEntity(), event.getSource().getEntity());
            return;
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        PetDefense.apply(event, attacker);
        if (!event.isCanceled()) PetOffense.apply(event, attacker);
    }

    @SubscribeEvent
    public static void onEntityHurtPre(LivingDamageEvent.Pre event) {
        DamageEffects.beforeDamage(event);
    }

    @SubscribeEvent
    public static void onEntityHurt(LivingDamageEvent.Post event) {
        DamageEffects.afterDamage(event);
        if (FriendlyFireCommon.preventAttack(event.getEntity(), event.getSource(), event.getHealthDamage())) {
            clearAggro(event.getEntity(), event.getSource().getEntity());
        }
    }

    private static void clearAggro(LivingEntity victim, Entity attacker) {
        victim.setLastHurtByMob(null);
        if (attacker instanceof LivingEntity living) living.setLastHurtByMob(null);
    }

    @SubscribeEvent
    public static void onProjectileImpactEvent(ProjectileImpactEvent event) {
        ImpactProtection.projectile(event);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start event) {
        ImpactProtection.defuse(event);
    }
}
