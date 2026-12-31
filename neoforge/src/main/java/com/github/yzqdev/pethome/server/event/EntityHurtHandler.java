package com.github.yzqdev.pethome.server.event;

import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.enchantment.combat.DamageEffects;
import com.github.yzqdev.pethome.enchantment.combat.ImpactProtection;
import com.github.yzqdev.pethome.enchantment.combat.PetDefense;
import com.github.yzqdev.pethome.enchantment.combat.PetOffense;
import com.github.yzqdev.pethome.util.FriendlyFireCommon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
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
        if (PetDefense.blocks(event.getEntity(), attacker, event.getSource(), event.getAmount())) {
            event.setCanceled(true);
        } else if (!event.isCanceled()) {
            PetOffense.apply(event.getEntity(), attacker, event.getAmount());
        }
    }

    @SubscribeEvent
    public static void onEntityHurtPre(LivingDamageEvent.Pre event) {
        float current = event.getNewDamage();
        float result = DamageEffects.beforeDamage(event.getEntity(), event.getSource(), event.getOriginalDamage(), current);
        if (result != current) event.setNewDamage(result);
    }

    @SubscribeEvent
    public static void onEntityHurt(LivingDamageEvent.Post event) {
        DamageEffects.afterDamage(event.getEntity(), event.getSource(), event.getOriginalDamage());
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
        if (event.getRayTraceResult() instanceof EntityHitResult hit
                && ImpactProtection.projectile(event.getProjectile(), hit.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start event) {
        if (ImpactProtection.defuse(event.getLevel(), event.getExplosion().center())) event.setCanceled(true);
    }
}
