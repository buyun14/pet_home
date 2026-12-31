package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.mixin.ArrowAccessor;
import com.github.yzqdev.pethome.mixin.RabbitAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.neoforged.neoforge.event.EventHooks;

final class NeoForgeEntityHooks implements PlatformEntityHooks {
    @Override
    public boolean canConvert(LivingEntity original, EntityType<? extends LivingEntity> target) {
        return EventHooks.canLivingConvert(original, target, timer -> {});
    }

    @Override
    public void onConvert(LivingEntity original, LivingEntity replacement) {
        EventHooks.onLivingConvert(original, replacement);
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
