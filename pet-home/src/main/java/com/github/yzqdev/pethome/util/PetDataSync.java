package com.github.yzqdev.pethome.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/** 服务端通过 NeoForge 附件同步。客户端预测只影响本地，不能回写整份宠物档案。 */
final class PetDataSync {
    private PetDataSync() {}

    static void sync(LivingEntity entity, CompoundTag tag) {
        CitadelEntityData.setCitadelTag(entity, tag);
    }
}
