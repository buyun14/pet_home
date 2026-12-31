package com.github.yzqdev.pethome.pet.lifecycle;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.PetResidence;
import com.github.yzqdev.pethome.server.entity.ModifiedToBeTameable;
import com.github.yzqdev.pethome.server.entity.RecallBallEntity;
import com.github.yzqdev.pethome.storage.LanternRequest;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import com.github.yzqdev.pethome.storage.RespawnRequest;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.UUID;
import javax.annotation.Nullable;

/** 服务端宠物生命周期。物品、方块和事件共享同一套档案更新操作。 */
public final class PetLifecycleService {
    private PetLifecycleService() {}

    public static void onJoin(LivingEntity pet) {
        if (pet.level().isClientSide() || !pet.isAlive() || !TameableUtils.isTamed(pet)) return;
        // 来源区块可能正是被灯笼的票据加载，join 本身不能证明已经安全到家。
        updateRecord(pet);
    }

    public static void onLeave(LivingEntity pet) {
        // 区块降级时 tracking end 可早于 UNLOADED_TO_CHUNK。传送、收存、删除、死亡均不是走失。
        var reason = pet.getRemovalReason();
        if (pet.level().isClientSide() || (reason != null && reason != Entity.RemovalReason.UNLOADED_TO_CHUNK)
                || pet.getHealth() <= 0 || !TameableUtils.isTamed(pet) || !TameableUtils.shouldUnloadToLantern(pet)
                || pet.isVehicle() || pet.isPassenger() || (pet instanceof Mob mob && mob.isLeashed())) return;
        UUID ownerId = TameableUtils.getOwnerUUIDOf(pet);
        PHWorldData data = PHWorldData.get(pet.level());
        if (ownerId == null || data == null) return;
        UUID petId = PetIdentity.getPetId(pet);
        PetRecord record = petId == null ? null : data.getPetRecord(petId);
        if (record != null && (record.inBall() || !record.alive() || !record.ownerId().equals(ownerId))) return;
        if (pet.isAlive()) updateRecord(pet);
        String dimension = pet.level().dimension().identifier().toString();
        var previous = data.getLanternRequest(pet.getUUID());
        if (previous != null && ownerId.equals(previous.getOwnerUUID()) && dimension.equals(previous.getDimension())
                && previous.getChunkPosition().equals(pet.blockPosition())) return;
        String name = pet.hasCustomName() ? pet.getCustomName().getString() : "";
        var request = new LanternRequest(pet.getUUID(),
                BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).toString(), ownerId,
                pet.blockPosition(), pet.level().getOverworldClockTime(), name, dimension,
                previous != null && previous.getOwnerUUID().equals(ownerId) && previous.isPaused());
        if (previous != null) request.inheritRetry(previous);
        data.addLanternRequest(request);
    }

    /** 捕网、召回宝盒必须在序列化实体前分配身份，否则刚驯服的宠物放出后会建立第二份档案。 */
    public static void beforeCapture(Entity target) {
        if (target instanceof LivingEntity pet && !pet.level().isClientSide()
                && TameableUtils.isTamed(pet) && TameableUtils.getOwnerUUIDOf(pet) != null) {
            PetIdentity.ensurePetId(pet);
        }
    }

    /** 转让时保留 PetId，旧主人不再能查询或召回该宠物。 */
    public static void transfer(LivingEntity pet, UUID ownerId) {
        if (pet.level().isClientSide() || !TameableUtils.isTamed(pet)) return;
        setOwnerOf(pet, ownerId);
        onJoin(pet);
    }

    /** 设置宠物主人 UUID：本模组改造实体与原版 TamableAnimal 两类归属载体兼容。 */
    private static void setOwnerOf(Entity pet, UUID ownerUuid) {
        if (pet instanceof ModifiedToBeTameable modified) {
            modified.setTame(true);
            modified.setTameOwnerUUID(ownerUuid);
        } else if (pet instanceof TamableAnimal tamableAnimal) {
            tamableAnimal.setOwnerReference(EntityReference.of(ownerUuid));
        }
    }

    /** 调用方负责交互确认，服务端再次核实归属。 */
    public static boolean release(Player player, LivingEntity pet) {
        if (pet.level().isClientSide() || !TameableUtils.isPetOf(player, pet)) return false;
        UUID petId = PetIdentity.getPetId(pet);
        TameableUtils.clearEnchants(pet);
        TameableUtils.removePetBedPos(pet);
        if (pet instanceof TamableAnimal tamableAnimal) {
            tamableAnimal.setTame(false, false);
            // 26.1: TamableAnimal 不再有 setOwnerUUID
            tamableAnimal.setOwnerReference(null);
            tamableAnimal.setOrderedToSit(false);
            tamableAnimal.setInSittingPose(false);
        }
        if (pet instanceof ModifiedToBeTameable modified) {
            modified.setTame(false);
            modified.setTameOwnerUUID(null);
        }
        PHWorldData data = PHWorldData.get(pet.level());
        if (data != null) {
            data.removeMatchingLanternRequests(pet.getUUID());
            if (petId != null) data.removePetRecord(petId);
        }
        return true;
    }

    /** 死亡时保存完整实体数据。未绑定床或关闭复活时清除档案。 */
    public static void onPetDeath(LivingEntity pet) {
        if (pet.level().isClientSide() || !TameableUtils.isTamed(pet)) return;
        PHWorldData data = PHWorldData.get(pet.level());
        if (data == null) return;
        data.removeMatchingLanternRequests(pet.getUUID());
        UUID petId = PetIdentity.getPetId(pet);
        BlockPos bed = TameableUtils.getPetBedPos(pet);
        if (bed == null || !PlatformServices.get().config().petBedRespawns()) {
            if (petId != null) data.removePetRecord(petId);
            return;
        }

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, pet.registryAccess());
        pet.saveWithoutId(output);
        String name = pet.hasCustomName() ? pet.getCustomName().getString() : "";
        data.addRespawnRequest(new RespawnRequest(BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).toString(),
                TameableUtils.getPetBedDimension(pet), output.buildResult(), bed, pet.level().getOverworldClockTime(), name));
        PetRecord record = petId == null ? null : data.getPetRecord(petId);
        if (record != null && record.alive()) data.putPetRecord(record.awaitingRespawn());
    }

    /**
     * 更新宠物档案：懒初始化（首次驯服生成 PetId + 建档）+ 实时字段刷新。
     * 入口：EntityJoinLevelEvent（加载/维度切换/复活）与 EntityTickHandler 的 20 tick 低频路径。
     * 幂等：无变化时不写不标脏。
     */
    public static void updateRecord(LivingEntity pet) {
        if (pet.level().isClientSide() || !pet.isAlive() || !TameableUtils.isTamed(pet)) {
            return;
        }
        PHWorldData data = PHWorldData.get(pet.level());
        if (data == null) {
            return;
        }
        UUID ownerUUID = TameableUtils.getOwnerUUIDOf(pet);
        if (ownerUUID == null) return;
        LanternRequest lost = data.getLanternRequest(pet.getUUID());
        if (lost != null) {
            Player owner = pet.level().getPlayerByUUID(ownerUUID);
            if (!ownerUUID.equals(lost.getOwnerUUID()) || !TameableUtils.shouldUnloadToLantern(pet)
                    || (owner != null && owner.isAlive() && !owner.isSpectator() && pet.distanceToSqr(owner) <= 64)) {
                data.removeLanternRequest(lost);
            }
        }
        UUID petId = PetIdentity.ensurePetId(pet);
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).toString();
        String name = pet.getName().getString();
        String dimension = pet.level().dimension().identifier().toString();
        PetRecord existing = data.getPetRecord(petId);
        var home = PetResidence.home(pet, existing);
        int command = PetResidence.command(pet);
        if (existing != null && existing.alive() && !existing.inBall()
                && existing.ownerId().equals(ownerUUID) && existing.entityType().equals(type)
                && existing.displayName().equals(name) && existing.dimension().equals(dimension)
                && existing.x() == pet.getBlockX() && existing.y() == pet.getBlockY() && existing.z() == pet.getBlockZ()
                && existing.entityUuid().equals(pet.getStringUUID()) && existing.command() == command
                && existing.home().equals(home)) {
            return;
        }
        data.putPetRecord(new PetRecord(petId, ownerUUID, type, name, dimension,
                pet.getBlockX(), pet.getBlockY(), pet.getBlockZ(), pet.getStringUUID(), pet.level().getGameTime(),
                true, false, "", "recall", home, command));
    }

    public static void onPetCapturedByRecallBall(LivingEntity pet, RecallBallEntity ball) {
        capture(pet, ball, "recall");
    }

    public static void onPetCapturedByNet(LivingEntity pet, @Nullable Entity container) {
        capture(pet, container, "net");
    }

    private static void capture(LivingEntity pet, @Nullable Entity container, String kind) {
        PHWorldData data = PHWorldData.get(pet.level());
        if (data == null) return;
        // 宠物已被收进宝盒/捕网，不再需要灯笼召回旧实体。
        data.removeMatchingLanternRequests(pet.getUUID());
        if (!TameableUtils.isTamed(pet)) return;
        updateRecord(pet);
        UUID petId = PetIdentity.getPetId(pet);
        PetRecord record = petId == null ? null : data.getPetRecord(petId);
        if (record == null) return;
        long time = pet.level().getGameTime();
        data.putPetRecord(container == null
                ? record.stored(kind, "", record.dimension(), record.x(), record.y(), record.z(), time)
                : storedAt(record, kind, container, time));
    }

    private static PetRecord storedAt(PetRecord record, String kind, Entity container, long time) {
        return record.stored(kind, container.getStringUUID(), container.level().dimension().identifier().toString(),
                container.getBlockX(), container.getBlockY(), container.getBlockZ(), time);
    }

    public static PetRecord updateContainerPosition(PHWorldData data, PetRecord record, Entity container) {
        if (data == null || (record.x() == container.getBlockX() && record.y() == container.getBlockY()
                && record.z() == container.getBlockZ() && record.dimension().equals(container.level().dimension().identifier().toString()))) {
            return record;
        }
        PetRecord moved = storedAt(record, record.ballKind(), container, container.level().getGameTime());
        data.putPetRecord(moved);
        return moved;
    }
}
