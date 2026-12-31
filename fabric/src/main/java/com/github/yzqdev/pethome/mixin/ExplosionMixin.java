package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.enchantment.combat.ImpactProtection;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerExplosion.class)
abstract class ExplosionMixin {
    // 方块破坏回调已晚于爆炸伤害，拆除附魔需要在结算前生效。
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void pet_home$defuse(CallbackInfoReturnable<Integer> cir) {
        ServerExplosion explosion = (ServerExplosion) (Object) this;
        if (ImpactProtection.defuse(explosion.level(), explosion.center())) cir.setReturnValue(0);
    }
}
