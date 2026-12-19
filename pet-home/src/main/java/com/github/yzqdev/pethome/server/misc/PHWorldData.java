package com.github.yzqdev.pethome.server.misc;

import com.github.yzqdev.pethome.PetHomeMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import javax.annotation.Nullable;
import java.util.*;

/**
 * 主世界 SavedData（存档键 {@code pet_home:pet_home_world_data}）：宠物床复活请求、迷途灯笼请求、宠物罗盘档案。
 * {@link #get(Level)} 恒定路由到 OVERWORLD，三个列表跨维度共享；Codec 持久化，增删方法内部 {@code setDirty}、纯读不标脏。
 */
public class PHWorldData extends SavedData {

    private static final String NAME = "pet_home_world_data";
    private final List<RespawnRequest> respawnRequestList = new ArrayList<>();
    private final Map<UUID, LanternRequest> lanternRequests = new LinkedHashMap<>();
    /** 宠物罗盘档案：petId（永久身份）→ PetRecord。宠物死亡/复活只改字段不删档。 */
    private final Map<UUID, PetRecord> petRecords = new HashMap<>();

    private PHWorldData() {
        super();
    }

    // 用于 Codec 的构造器
    private PHWorldData(List<RespawnRequest> respawnRequestList, List<LanternRequest> lanternRequestList, Map<String, PetRecord> petRecords) {
        super();
        this.respawnRequestList.addAll(respawnRequestList);
        lanternRequestList.forEach(request -> lanternRequests.put(request.getPetUUID(), request));
        petRecords.forEach((key, record) -> this.petRecords.put(UUID.fromString(key), record));
    }

    public static final Codec<LanternRequest> LANTERN_REQUEST_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    UUIDUtil.CODEC.fieldOf("PetUUID").forGetter(LanternRequest::getPetUUID),
                    Codec.STRING.fieldOf("EntityType").forGetter(LanternRequest::getEntityTypeLoc),
                    UUIDUtil.CODEC.fieldOf("OwnerUUID").forGetter(LanternRequest::getOwnerUUID),
                    BlockPos.CODEC.fieldOf("ChunkPosition").forGetter(LanternRequest::getChunkPosition),
                    Codec.LONG.fieldOf("Timestamp").forGetter(LanternRequest::getTimestamp),
                    Codec.STRING.optionalFieldOf("EntityNametag", "").forGetter(LanternRequest::getNametag),
                    // Dimension 兼容旧档：该字段引入前的请求视为主世界（灯笼场景的绝大多数情况）
                    Codec.STRING.optionalFieldOf("Dimension", "minecraft:overworld").forGetter(LanternRequest::getDimension)
            ).apply(instance, LanternRequest::new)
    );

    public static final Codec<PHWorldData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    RespawnRequest.CODEC.listOf().optionalFieldOf("RespawnList", List.of()).forGetter(d -> d.respawnRequestList),
                    LANTERN_REQUEST_CODEC.listOf().optionalFieldOf("LanternList", List.of()).forGetter(d -> List.copyOf(d.lanternRequests.values())),
                    Codec.unboundedMap(Codec.STRING, PetRecord.CODEC).optionalFieldOf("PetRecords", Map.of()).forGetter(d -> {
                        Map<String, PetRecord> out = new HashMap<>();
                        d.petRecords.forEach((petId, record) -> out.put(petId.toString(), record));
                        return out;
                    })
            ).apply(instance, PHWorldData::new)
    );

    public static final SavedDataType<PHWorldData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, NAME),
            PHWorldData::new,
            CODEC
    );

    /**
     * 世界数据入口：只有 {@code ServerLevel} 才有数据存储；无论传入哪个维度，
     * 都取 OVERWORLD 的数据存储（跨维度共享同一份数据）。客户端 level 恒返回 {@code null}。
     */
    public static PHWorldData get(Level world) {
        if (world instanceof ServerLevel) {
            ServerLevel overworld = world.getServer().getLevel(Level.OVERWORLD);
            if (overworld == null) return null;
            return overworld.getDataStorage().computeIfAbsent(TYPE);
        }
        return null;
    }

    /** 入队复活请求（宠物死亡时由 ServerEvent.onLivingDie 写入，含完整实体 NBT）；标记存档脏。 */
    public void addRespawnRequest(RespawnRequest request) {
        this.respawnRequestList.add(request);
        setDirty();
    }

    /** 复活成功/床被拆时移除请求；标记存档脏。 */
    public void removeRespawnRequest(RespawnRequest request) {
        if (respawnRequestList.remove(request)) {
            setDirty();
        }
    }

    /** 按「请求维度 + 床坐标」过滤复活请求（PetBedBlockEntity.tick 复活时用；请求的维度须与床所在维度一致才会在该床复活）。 */
    public List<RespawnRequest> getRespawnRequestsFor(Level level, BlockPos pos) {
        List<RespawnRequest> list = new ArrayList<>();
        for (RespawnRequest request : this.respawnRequestList) {
            if (pos.equals(request.bedPosition()) && RespawnRequest.matchesDimension(request.dimension(), level.dimension())) {
                list.add(request);
            }
        }
        return list;
    }

    /** 记录一条走失宠物（实体随区块卸载且处于跟随态时由 ServerEvent.onEntityLeaveWorld 写入）；标记存档脏。 */
    public void addLanternRequest(LanternRequest request) {
        lanternRequests.put(request.getPetUUID(), request);
        setDirty();
    }

    /** 删除单条灯笼请求；标记存档脏。 */
    public void removeLanternRequest(LanternRequest request) {
        if (lanternRequests.remove(request.getPetUUID(), request)) {
            setDirty();
        }
    }

    /** 清除该宠物的全部灯笼请求（实体重新 join 世界时由 ServerEvent.onEntityJoinWorldEvent 调用）。 */
    public void removeMatchingLanternRequests(UUID reloaded) {
        if (lanternRequests.remove(reloaded) != null) {
            setDirty();
        }
    }

    /** 取某主人名下全部走失宠物的灯笼请求（灯笼 tick 按 64 格内玩家拉取）。 */
    public List<LanternRequest> getLanternRequestsFor(UUID uuid) {
        List<LanternRequest> list = new ArrayList<>();
        for (LanternRequest request : lanternRequests.values()) {
            if (uuid.equals(request.getOwnerUUID())) {
                list.add(request);
            }
        }
        return list;
    }

    /** 宠物罗盘用：该宠物是否正等待宠物床复活（复活请求的实体 NBT 里带原 UUID，26.1 存档里 UUID 是 int 数组） */
    public boolean hasRespawnRequestFor(UUID petUUID) {
        for (RespawnRequest request : this.respawnRequestList) {
            Optional<int[]> uuidArray = request.entityData().getIntArray("UUID");
            if (uuidArray.isPresent() && uuidArray.get().length == 4
                    && petUUID.equals(UUIDUtil.uuidFromIntArray(uuidArray.get()))) {
                return true;
            }
        }
        return false;
    }

    // —— 宠物罗盘档案（PetId 永久身份）——

    @Nullable
    public PetRecord getPetRecord(UUID petId) {
        return this.petRecords.get(petId);
    }

    /** 写入/更新档案（内部 update 语义：覆盖可变字段），标记存档脏 */
    public void putPetRecord(PetRecord record) {
        PetRecord existing = this.petRecords.get(record.petId);
        if (existing != null) {
            existing.updateFrom(record);
        } else {
            this.petRecords.put(record.petId, record);
        }
        setDirty();
    }

    /** 移除档案（宠物永久消失：死亡且无宠物床 / 放生 / 转让），标记存档脏 */
    public void removePetRecord(UUID petId) {
        if (this.petRecords.remove(petId) != null) {
            setDirty();
        }
    }

    /** 只读；按显示名排序的该主人全部宠物档案（罗盘 GUI 列表数据源）。 */
    public List<PetRecord> getPetRecordsFor(UUID ownerId) {
        List<PetRecord> list = new ArrayList<>();
        for (PetRecord record : this.petRecords.values()) {
            if (record.ownerId.equals(ownerId)) {
                list.add(record);
            }
        }
        list.sort(Comparator.comparing(r -> r.displayName));
        return list;
    }
}