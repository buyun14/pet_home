package com.github.yzqdev.pethome.pet.lifecycle;

import com.github.yzqdev.pethome.pet.PetLookup;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

/** 按主人核实旧档案并刷新容器位置，生成供只读展示的快照。 */
public final class PetRecordMaintenance {
    private PetRecordMaintenance() {}

    /** 仅供当前主线程操作使用，不跨 tick 持有实体引用。 */
    public record View(PetRecord record, @Nullable LivingEntity live) {}

    public static List<View> reconcile(ServerPlayer player) {
        PHWorldData data = PHWorldData.get(player.level());
        if (data == null) return List.of();
        List<View> views = new ArrayList<>();
        for (PetRecord record : data.getPetRecordsFor(player.getUUID())) {
            if (record.inBall()) {
                Entity container = PetLookup.findEntityByEntityUuid(player, record.ballUuid());
                if (container != null && container.isAlive()) {
                    record = PetLifecycleService.updateContainerPosition(data, record, container);
                }
                views.add(new View(record, null));
                continue;
            }
            Entity entity = PetLookup.findEntityByEntityUuid(player, record.entityUuid());
            if (entity instanceof LivingEntity pet && pet.isAlive()) {
                if (!record.ownerId().equals(TameableUtils.getOwnerUUIDOf(pet))) {
                    // 外部模组也可能改变归属。核对永久身份后才更新或移除旧主档案。
                    if (record.petId().equals(PetIdentity.getPetId(pet))) {
                        if (TameableUtils.isTamed(pet) && TameableUtils.getOwnerUUIDOf(pet) != null) {
                            PetLifecycleService.updateRecord(pet);
                        } else {
                            data.removePetRecord(record.petId());
                        }
                    }
                    continue;
                }
                views.add(new View(record, pet));
            } else if (!record.alive() && !waitingForBed(data, record)) {
                // 兼容旧存档中拆床后遗留的死亡记录。普通未加载宠物永不在此清理。
                data.removePetRecord(record.petId());
            } else {
                views.add(new View(record, null));
            }
        }
        return views;
    }

    private static boolean waitingForBed(PHWorldData data, PetRecord record) {
        try {
            return data.hasRespawnRequestFor(UUID.fromString(record.entityUuid()));
        } catch (IllegalArgumentException invalidId) {
            // 无法核实旧实体身份时保留档案。
            return true;
        }
    }
}
