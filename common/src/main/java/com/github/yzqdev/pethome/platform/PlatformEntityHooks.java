package com.github.yzqdev.pethome.platform;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

/** 转化事件和需要平台访问器的实体操作。 */
public interface PlatformEntityHooks {
    boolean canConvert(LivingEntity original, EntityType<? extends LivingEntity> target);
    void onConvert(LivingEntity original, LivingEntity replacement);
    void makeRabbitEvil(Rabbit rabbit);
    void clearPiercing(AbstractArrow arrow);
}
