package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.enchantment.combat.DamageEffects;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class LivingDamageMixin {
    // ALLOW_DAMAGE 只能取消。按本次调用保留原伤害，在减伤后调整数值，不递归触发 hurtServer。
    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void pet_home$remember(ServerLevel level, DamageSource source, float damage, CallbackInfo ci,
                                   @Share("original") LocalFloatRef original) {
        original.set(damage);
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float pet_home$adjust(float current, ServerLevel level, DamageSource source, float damage,
                                  @Share("original") LocalFloatRef original) {
        return DamageEffects.beforeDamage((LivingEntity) (Object) this, source, original.get(), current);
    }

    // 宠物床会恢复装备，必须在生成实体掉落物之前拦截。
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void pet_home$keepEquipment(CallbackInfo ci) {
        LivingEntity pet = (LivingEntity) (Object) this;
        if (TameableUtils.isTamed(pet) && TameableUtils.getPetBedPos(pet) != null) ci.cancel();
    }
}
