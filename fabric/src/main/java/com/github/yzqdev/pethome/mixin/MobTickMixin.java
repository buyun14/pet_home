package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.pet.PetTicks;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
abstract class MobTickMixin {
    // Fabric 没有逐 Mob 的前置 Tick 事件。只处理本 Tick 实际参与更新的生物。
    @Inject(method = "tick", at = @At("HEAD"))
    private void pet_home$beforeTick(CallbackInfo ci) {
        PetTicks.beforeMobTick((Mob) (Object) this);
    }
}
