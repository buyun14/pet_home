package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.enchantment.PetEnchantCache;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;

/** 挂载数据的生命周期与同步由加载器管理。读取不得创建空附件，缓存不得存盘或广播。 */
public interface PlatformPetData {
    @Nullable CompoundTag existing(LivingEntity entity);
    void replace(LivingEntity entity, CompoundTag tag);
    PetEnchantCache enchantCache(LivingEntity entity);

    @Nullable Integer healingTime(LivingEntity entity);
    void setHealingTime(LivingEntity entity, int time);
    @Nullable Integer frozenTime(LivingEntity entity);
    void setFrozenTime(LivingEntity entity, int time);

    EntityDataSerializer<CompoundTag> compoundSerializer();
    EntityDataSerializer<Optional<UUID>> optionalUuidSerializer();

    /** 仅写入实体附加数据，供卸载时识别其他模组的跟随指令。 */
    void writeAdditionalData(LivingEntity pet, ValueOutput output);
}
