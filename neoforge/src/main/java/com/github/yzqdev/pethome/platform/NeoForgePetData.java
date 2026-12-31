package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.enchantment.PetEnchantCache;
import com.github.yzqdev.pethome.mixin.EntityInvoker;
import com.github.yzqdev.pethome.util.PHAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;

/** 保留原附件类型、序列化器和追踪者同步机制。 */
final class NeoForgePetData implements PlatformPetData {
    @Override
    public @Nullable CompoundTag existing(LivingEntity entity) {
        return entity.getExistingDataOrNull(PHAttachments.PETHOME_DATA);
    }

    @Override
    public void replace(LivingEntity entity, CompoundTag tag) {
        entity.setData(PHAttachments.PETHOME_DATA, tag);
    }

    @Override
    public PetEnchantCache enchantCache(LivingEntity entity) {
        return entity.getData(PHAttachments.ENCHANT_CACHE);
    }

    @Override
    public @Nullable Integer healingTime(LivingEntity entity) {
        return entity.getExistingDataOrNull(PHAttachments.HEALING_AURA_TIME);
    }

    @Override
    public void setHealingTime(LivingEntity entity, int time) {
        entity.setData(PHAttachments.HEALING_AURA_TIME, time);
    }

    @Override
    public @Nullable Integer frozenTime(LivingEntity entity) {
        return entity.getExistingDataOrNull(PHAttachments.FROZEN_TIME);
    }

    @Override
    public void setFrozenTime(LivingEntity entity, int time) {
        entity.setData(PHAttachments.FROZEN_TIME, time);
    }

    @Override
    public EntityDataSerializer<CompoundTag> compoundSerializer() {
        return PHAttachments.COMPOUND_TAG.get();
    }

    @Override
    public EntityDataSerializer<Optional<UUID>> optionalUuidSerializer() {
        return PHAttachments.OPTIONAL_UUID.get();
    }

    @Override
    public void writeAdditionalData(LivingEntity pet, ValueOutput output) {
        ((EntityInvoker) pet).pet_home$invokeAddAdditionalSaveData(output);
    }
}
