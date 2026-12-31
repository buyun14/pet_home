package com.github.yzqdev.pethome.enchantment.combat;

import com.github.yzqdev.pethome.mixin.ArrowAccessor;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.registry.PHParticleRegistry;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** 投射物友伤、穿透保护与爆炸拆除。 */
public final class ImpactProtection {
    private ImpactProtection() {}

    public static void projectile(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult result)) return;
        Entity hit = result.getEntity();
        var projectile = event.getProjectile();
        if (projectile.getOwner() instanceof Player player && TameableUtils.isPetOf(player, hit)) {
            event.setCanceled(true);
        }
        if (!(hit instanceof LivingEntity pet) || !TameableUtils.isTamed(pet)) return;
        // 穿透箭继续命中同一实体会触发原版异常，先清穿透再丢弃。
        if (projectile instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            ((ArrowAccessor) arrow).invokeSetPierceLevel((byte) 0);
            arrow.discard();
            event.setCanceled(true);
            return;
        }
        if (!TameableUtils.hasEnchant(pet, PHEnchantments.DEFLECTION)) return;
        event.setCanceled(true);
        float xRot = projectile.getXRot();
        float yRot = projectile.yRotO;
        Vec3 offset = projectile.position().subtract(hit.position()).normalize().scale(hit.getBbWidth() + 0.5F);
        Vec3 pos = hit.position().add(offset);
        hit.level().addParticle(PHParticleRegistry.DEFLECTION_SHIELD.get(), pos.x, pos.y, pos.z, xRot, yRot, 0.0F);
        projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-0.2D));
        projectile.setYRot(yRot + 180);
        projectile.setXRot(xRot + 180);
    }

    public static void defuse(ExplosionEvent.Start event) {
        Vec3 center = event.getExplosion().center();
        AABB area = new AABB(center, center).inflate(30);
        var defusers = event.getLevel().getEntitiesOfClass(LivingEntity.class, area, pet -> {
            if (pet.isSpectator() || !TameableUtils.isTamed(pet)) return false;
            float radius = 10 * TameableUtils.getEnchantLevel(pet, PHEnchantments.DEFUSAL);
            return radius > 0 && pet.distanceToSqr(center) <= radius * radius;
        });
        if (!defusers.isEmpty()) {
            event.setCanceled(true);
            float pitch = 1.5F + event.getLevel().getRandom().nextFloat();
            event.getLevel().playSound(null, center.x, center.y, center.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, pitch);
            if (event.getLevel() instanceof ServerLevel serverLevel) {
                for (int i = 0; i < 5; i++) {
                    serverLevel.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 1.0F, center.z, 5, 0, 0F, 0, 0.2F);
                }
            }
        }
    }
}
