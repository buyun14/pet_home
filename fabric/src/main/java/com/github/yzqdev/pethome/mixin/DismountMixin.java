package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.server.entity.GiantBubbleEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class DismountMixin {
    // 只拦截泡内乘客主动下车，破泡后仍可脱离。
    @Inject(method = "stopRiding", at = @At("HEAD"), cancellable = true)
    private void pet_home$stayInBubble(CallbackInfo ci) {
        if (((Entity) (Object) this).getVehicle() instanceof GiantBubbleEntity bubble && bubble.isAlive()) ci.cancel();
    }
}
