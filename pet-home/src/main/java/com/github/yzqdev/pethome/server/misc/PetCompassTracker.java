package com.github.yzqdev.pethome.server.misc;

import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import com.github.yzqdev.pethome.PetHomeConfig;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.network.PetCompassDataPacket;
import com.github.yzqdev.pethome.server.entity.RecallBallEntity;
import com.github.yzqdev.pethome.util.CitadelEntityData;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 *
 * 1. PetId 永久身份 —— 首次驯服（懒初始化）时生成并写入宠物 citadel 数据（附件持久化），
 *    宠物床复活的完整 NBT 会把它带回新实体，PetId 跨死亡/复活/存档不变；
 *    Entity UUID 只是当前实体实例的定位手段。
 * 2. PetRecord 档案 —— 事件驱动更新（join/tick 低频/死亡），存于 PHWorldData（内存更新 + setDirty，
 *    由原版正常保存机制落盘，不每 tick 写盘）。
 * 3. GUI 数据 —— 玩家右键罗盘后按 owner 打包档案（含动态 isLoaded/实时位置），S2C 发给玩家。
 */
public class PetCompassTracker {

    /** 宠物永久身份在 citadel 数据里的键（三侧同名） */
    public static final String PET_ID_TAG = "PetId";

    // ==================== PetId 身份 ====================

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
    private static UUID ensurePetId(LivingEntity pet) {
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

    // ==================== 档案更新（事件驱动） ====================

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
        UUID petId = ensurePetId(pet);
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).toString();
        String name = pet.getName().getString();
        String dimension = pet.level().dimension().identifier().toString();
        PetRecord existing = data.getPetRecord(petId);
        if (existing != null && existing.alive() && !existing.inBall()
                && existing.ownerId().equals(ownerUUID) && existing.entityType().equals(type)
                && existing.displayName().equals(name) && existing.dimension().equals(dimension)
                && existing.x() == pet.getBlockX() && existing.y() == pet.getBlockY() && existing.z() == pet.getBlockZ()
                && existing.entityUuid().equals(pet.getStringUUID())) {
            return;
        }
        data.putPetRecord(new PetRecord(petId, ownerUUID, type, name, dimension,
                pet.getBlockX(), pet.getBlockY(), pet.getBlockZ(), pet.getStringUUID(), pet.level().getGameTime(), true));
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
        PetRecord record = data.getPetRecord(getPetId(pet));
        if (record == null && TameableUtils.isTamed(pet)) {
            updateRecord(pet);
            UUID petId = getPetId(pet);
            record = petId == null ? null : data.getPetRecord(petId);
        }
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

    static PetRecord updateContainerPosition(PHWorldData data, PetRecord record, Entity container) {
        if (data == null || (record.x() == container.getBlockX() && record.y() == container.getBlockY()
                && record.z() == container.getBlockZ() && record.dimension().equals(container.level().dimension().identifier().toString()))) {
            return record;
        }
        PetRecord moved = storedAt(record, record.ballKind(), container, container.level().getGameTime());
        data.putPetRecord(moved);
        return moved;
    }

    /** 宠物死亡：档案保留、alive 置 false（罗盘档案不因实体消失而删除）。 */
    public static void onPetDeath(LivingEntity pet) {
        if (pet.level().isClientSide() || !TameableUtils.isTamed(pet)) {
            return;
        }
        UUID petId = getPetId(pet);
        if (petId == null) {
            return;
        }
        PHWorldData data = PHWorldData.get(pet.level());
        if (data == null) {
            return;
        }
        // 死亡/放生后旧实体不会重新 join，必须主动撤销可能残留的灯笼请求。
        data.removeMatchingLanternRequests(pet.getUUID());
        PetRecord record = data.getPetRecord(petId);
        if (record == null) {
            return;
        }
        if (PetHomeConfig.petBedRespawns && TameableUtils.getPetBedPos(pet) != null) {
            // 有宠物床：标记待复活，档案保留
            if (record.alive()) {
                data.putPetRecord(record.awaitingRespawn());
            }
        } else {
            // 没绑宠物床：死亡即永久消失，移除档案（不应显示"等待宠物床复活"）
            data.removePetRecord(petId);
        }
    }

    /** 宠物放生：仅服务端按 PetId 移除罗盘档案。 */
    public static void onPetReleased(LivingEntity pet) {
        if (pet.level().isClientSide()) {
            return;
        }
        UUID petId = getPetId(pet);
        if (petId == null) {
            return;
        }
        PHWorldData data = PHWorldData.get(pet.level());
        if (data != null) {
            data.removeMatchingLanternRequests(pet.getUUID());
            data.removePetRecord(petId);
        }
    }

    static boolean canUseCompass(ServerPlayer player) {
        return PetHomeConfig.petCompassEnable && player.isAlive() && player.isHolding(PHItemRegistry.PET_COMPASS.get());
    }

    @Nullable
    static PetRecord ownedRecord(ServerPlayer player, CompoundTag tag) {
        PHWorldData data = PHWorldData.get(player.level());
        if (data == null) return null;
        try {
            PetRecord record = data.getPetRecord(UUID.fromString(tag.getStringOr("PetId", "")));
            return record != null && record.ownerId().equals(player.getUUID()) ? record : null;
        } catch (IllegalArgumentException invalidId) {
            return null;
        }
    }

    public static void handleOpenRequest(ServerPlayer player) {
        if (!PetHomeConfig.petCompassEnable) {
            player.sendSystemMessage(Component.translatable("message.pet_home.pet_compass.disabled"));
        } else if (canUseCompass(player)) {
            sendRecords(player, false);
        }
    }

    static void refresh(ServerPlayer player) {
        if (canUseCompass(player)) sendRecords(player, true);
    }

    private static void sendRecords(ServerPlayer player, boolean refreshOnly) {
        PHWorldData data = PHWorldData.get(player.level());
        CompoundTag out = new CompoundTag();
        out.putBoolean("RefreshOnly", refreshOnly);
        out.putBoolean("CfgToPet", PetHomeConfig.petCompassTeleportPlayerToPet);
        out.putBoolean("CfgToPlayer", PetHomeConfig.petCompassTeleportPetToPlayer);
        int count = 0;
        if (data != null) {
            List<PetRecord> records = data.getPetRecordsFor(player.getUUID());
            for (PetRecord record : records) {
                CompoundTag entry = new CompoundTag();
                entry.putString("PetId", record.petId().toString());
                entry.putString("Name", record.displayName());
                entry.putString("Type", record.entityType());
                entry.putString("Dim", record.dimension());
                entry.putString("EntityUuid", record.entityUuid());
                entry.putLong("LastTime", record.lastKnownTime());
                boolean loaded = false;
                boolean alive = record.alive();
                // 在线实体使用实时位置，收存状态按容器定位。
                Entity entity = record.inBall() ? null : findEntityByEntityUuid(player, record.entityUuid());
                if (entity instanceof LivingEntity living && living.isAlive()) {
                    // 所有权校验：宠物被放生/转让后清除旧主档案
                    UUID liveOwner = TameableUtils.getOwnerUUIDOf(living);
                    if (liveOwner == null || !liveOwner.equals(player.getUUID())) {
                        data.removePetRecord(record.petId());
                        continue;
                    }
                    loaded = true;
                    entry.putString("Dim", living.level().dimension().identifier().toString());
                    entry.putInt("X", living.getBlockX());
                    entry.putInt("Y", living.getBlockY());
                    entry.putInt("Z", living.getBlockZ());
                    entry.putInt("Dist", (int) living.distanceTo(player));
                    putLiveStatus(entry, living);
                } else {
                    // 不在线的死亡档案：宠物床复活请求可能已被移除（如床被破坏）——无请求即永久消失
                    if (!record.alive()) {
                        boolean stillWaiting = false;
                        try {
                            stillWaiting = data.hasRespawnRequestFor(UUID.fromString(record.entityUuid()));
                        } catch (IllegalArgumentException ignored) {
                        }
                        if (!stillWaiting) {
                            data.removePetRecord(record.petId());
                            continue;
                        }
                    }
                    entry.putInt("X", record.x());
                    entry.putInt("Y", record.y());
                    entry.putInt("Z", record.z());
                    if (alive && !record.inBall()) {
                        entry.putInt("Dist", (int) player.position().distanceTo(
                                Vec3.atCenterOf(new BlockPos(record.x(), record.y(), record.z()))));
                    }
                    // 宝盒中的宠物：按宝盒实体定位（宝盒可能被水流/活塞移动过），找到则刷新档案坐标
                    if (record.inBall()) {
                        Entity ball = findEntityByEntityUuid(player, record.ballUuid());
                        if (ball != null && ball.isAlive()) {
                            record = updateContainerPosition(data, record, ball);
                            entry.putLong("LastTime", record.lastKnownTime());
                        }
                        entry.putString("Dim", record.dimension());
                        entry.putInt("X", record.x());
                        entry.putInt("Y", record.y());
                        entry.putInt("Z", record.z());
                        entry.putInt("Dist", (int) player.position().distanceTo(
                                Vec3.atCenterOf(new BlockPos(record.x(), record.y(), record.z()))));
                    }
                }
                entry.putBoolean("Loaded", loaded);
                entry.putBoolean("Alive", alive);
                entry.putBoolean("InBall", record.inBall());
                entry.putString("BallKind", record.ballKind());
                // 失效判定：未加载的条目里，坐标所在区块已加载却仍查不到实体 → 实体确实不在了（转让/被清除/跨版本存档），
                // 区别于「区块没载入所以暂时够不着」的普通未加载（那种召回能成功），失效条目才显示删除按钮
                entry.putBoolean("Stale", !loaded && alive && !record.inBall() && isRecordStale(player, record));
                out.put("Pet" + count, entry);
                count++;
            }
        }
        out.putInt("Count", count);
        PacketDistributor.sendToPlayer(player, new PetCompassDataPacket(out));
    }

    /**
     * 档案是否失效（宠物实体确实已不在该坐标的已加载区块里）。
     * 判据：目标维度存在 + 坐标所在区块已加载（实体若还在必能被 {@code getEntity} 找到）→ 查不到即实体已消失。
     * 区块未加载时判为「暂时够不着」（不失效），因为召回的强载队列能把宠物拉回来。
     */
    private static boolean isRecordStale(ServerPlayer player, PetRecord record) {
        UUID uuid;
        try {
            uuid = UUID.fromString(record.entityUuid());
        } catch (IllegalArgumentException e) {
            return true;
        }
        ServerLevel level = resolveServerLevel(player.level().getServer(), record.dimension());
        if (level == null) {
            return false;
        }
        if (level.getEntity(uuid) != null) {
            return false;
        }
        return level.isPositionEntityTicking(new BlockPos(record.x(), record.y(), record.z()));
    }

    @Nullable
    static ServerLevel resolveServerLevel(MinecraftServer server, String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** 仅允许删除本人已失效的档案，服务端重新检查区块状态。 */
    public static void handleForgetRequest(ServerPlayer player, CompoundTag tag) {
        if (!canUseCompass(player)) return;
        PetRecord record = ownedRecord(player, tag);
        if (record == null || !record.alive() || record.inBall() || !isRecordStale(player, record)
                || findEntityByEntityUuid(player, record.entityUuid()) != null) return;
        PHWorldData.get(player.level()).removePetRecord(record.petId());
        player.sendSystemMessage(Component.translatable(LangDefinition.message("pet_compass.forgotten")));
        refresh(player);
    }

    /**
     * 在线宠物的实时状态（罗盘状态列）：血量、三态指令、附魔摘要。
     * 指令编号即 {@link IComandableMob#getCommand()} 原值（0 游走 / 1 停留 / 2 跟随），
     * 非本模组三态宠物（无 duck 接口）写 -1 由客户端隐藏该段；
     * 附魔摘要序列化「id路径:等级」分号串（复用 jade/信息面板同款语言键渲染），无附魔为空串。
     */
    private static void putLiveStatus(CompoundTag entry, LivingEntity living) {
        entry.putFloat("Health", living.getHealth());
        entry.putFloat("MaxHealth", living.getMaxHealth());
        int cmd = -1;
        if (living instanceof IComandableMob commandableMob) {
            cmd = commandableMob.getCommand();
        }
        entry.putInt("Cmd", cmd);
        StringBuilder enchants = new StringBuilder();
        Map<Identifier, Integer> map = TameableUtils.getEnchants(living);
        if (map != null) {
            for (Map.Entry<Identifier, Integer> e : map.entrySet()) {
                if (enchants.length() > 0) {
                    enchants.append(';');
                }
                enchants.append(e.getKey().getPath()).append(':').append(e.getValue());
            }
        }
        entry.putString("Enchants", enchants.toString());
    }

    /** 跨维度按 Entity UUID 找实体（本侧 {@code ServerLevel#getEntityInAnyDimension}）；UUID 格式非法返回 {@code null}。包内可见，罗盘 GUI 打包与传送共用。 */
    @Nullable
    static Entity findEntityByEntityUuid(ServerPlayer player, String entityUuid) {
        try {
            UUID uuid = UUID.fromString(entityUuid);
            return player.level().getEntityInAnyDimension(uuid);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
