package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.enchantment.combat.ImpactProtection;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
abstract class ProjectileImpactMixin {
    // 命中事件早于伤害事件，穿透箭需要在 onHit 前清除穿透并丢弃。
    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void pet_home$protect(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        if (hit instanceof EntityHitResult entityHit
                && ImpactProtection.projectile((Projectile) (Object) this, entityHit.getEntity())) {
            cir.setReturnValue(ProjectileDeflection.NONE);
        }
    }
}
