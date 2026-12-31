package com.github.yzqdev.pethome.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;

/** 服务端通过平台附件同步。客户端预测只影响本地，不能回写整份宠物档案。 */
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

    /**
     * 单独更新计时器。替换顶层对象以触发平台同步，复用只读的附魔列表。
     * 附魔变动必须整表替换，其他字段（包括未知嵌套数据）保留副本语义。
     */
    static void setTimer(LivingEntity pet, String key, int ticks) {
        CompoundTag current = CitadelEntityData.getExistingCitadelTagOrNull(pet);
        if (current != null && current.get(key) instanceof IntTag value && value.intValue() == ticks) return;
        CompoundTag next = new CompoundTag();
        if (current != null) {
            for (var entry : current.entrySet()) {
                String name = entry.getKey();
                if (name.equals(key)) continue;
                var tag = entry.getValue();
                next.put(name, name.equals(PetDataKeys.ENCHANTMENT_TAG) ? tag : tag.copy());
            }
        }
        next.putInt(key, ticks);
        sync(pet, next);
    }

    static void sync(LivingEntity entity, CompoundTag tag) {
        CitadelEntityData.setCitadelTag(entity, tag);
    }
}
