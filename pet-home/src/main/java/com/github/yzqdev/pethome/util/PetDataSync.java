package com.github.yzqdev.pethome.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;

/** 服务端通过 NeoForge 附件同步。客户端预测只影响本地，不能回写整份宠物档案。 */
public final class PetDataSync {
    private PetDataSync() {}

    /** 附魔整表替换。保留旧存档项圈标志、冷却键及写回语义。 */
    public static void replaceEnchantments(LivingEntity pet, ListTag enchants) {
        CompoundTag tag = CitadelEntityData.getOrCreateCitadelTag(pet);
        tag.put(PetDataKeys.ENCHANTMENT_TAG, enchants);
        tag.putInt(PetDataKeys.COLLAR_SWAP_COOLDOWN, 20);
        tag.putBoolean(PetDataKeys.COLLAR_TAG, true);
        sync(pet, tag);
    }

    static void sync(LivingEntity entity, CompoundTag tag) {
        CitadelEntityData.setCitadelTag(entity, tag);
    }
}
