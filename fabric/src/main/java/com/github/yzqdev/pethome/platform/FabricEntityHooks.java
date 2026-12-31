package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.mixin.ArrowAccessor;
import com.github.yzqdev.pethome.mixin.RabbitAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

final class FabricEntityHooks implements PlatformEntityHooks {
    @Override
    public boolean canConvert(LivingEntity original, EntityType<? extends LivingEntity> target) {
        return true;
    }

    @Override
    public void onConvert(LivingEntity original, LivingEntity replacement) {
        // Fabric 没有对应的通用转化事件。
    }

    @Override
    public void makeRabbitEvil(Rabbit rabbit) {
        ((RabbitAccessor) rabbit).invokeSetVariant(Rabbit.Variant.EVIL);
    }

    @Override
    public void clearPiercing(AbstractArrow arrow) {
        ((ArrowAccessor) arrow).invokeSetPierceLevel((byte) 0);
    }
}
