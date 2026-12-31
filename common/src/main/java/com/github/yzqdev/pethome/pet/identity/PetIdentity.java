package com.github.yzqdev.pethome.pet.identity;

import com.github.yzqdev.pethome.util.CitadelEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;
import javax.annotation.Nullable;

/** 宠物永久身份随实体附件保存，不以当前实体 UUID 替代。 */
public final class PetIdentity {
    private PetIdentity() {}

    /** 宠物永久身份在 citadel 数据里的键（三侧同名） */
    public static final String PET_ID_TAG = "PetId";

    /** 只读 PetId（{@code PetId} 键，UUID 字符串）；未初始化或格式非法返回 {@code null}，不生成新 id。 */
    @Nullable
    public static UUID getPetId(LivingEntity pet) {
        CompoundTag tag = CitadelEntityData.getExistingCitadelTagOrNull(pet);
        if (tag == null) {
            return null;
        }
        String id = tag.getStringOr(PET_ID_TAG, "");
        try {
            return id.isEmpty() ? null : UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 写入 PetId 到宠物 citadel 数据（随附件持久化；宠物床复活时随完整 NBT 回到新实体） */
    public static UUID ensurePetId(LivingEntity pet) {
        UUID petId = getPetId(pet);
        if (petId != null) {
            return petId;
        }
        petId = UUID.randomUUID();
        CompoundTag tag = CitadelEntityData.getOrCreateCitadelTag(pet);
        tag.putString(PET_ID_TAG, petId.toString());
        CitadelEntityData.setCitadelTag(pet, tag);
        return petId;
    }
}
