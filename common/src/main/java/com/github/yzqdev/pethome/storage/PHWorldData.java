package com.github.yzqdev.pethome.storage;

import com.github.yzqdev.pethome.PHConstants;
import com.github.yzqdev.pethome.compass.CompassTracking;
import com.github.yzqdev.pethome.enchantment.tick.TetheredTeleport;
import com.github.yzqdev.pethome.recall.RecallBudget;
import com.github.yzqdev.pethome.recall.RecallQueue;
import com.github.yzqdev.pethome.recall.lantern.LanternService;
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
    private final RespawnRequestStore respawns = new RespawnRequestStore();
    private final OwnerIndex<LanternRequest> lanterns = new OwnerIndex<>(LanternRequest::getOwnerUUID);
    private final OwnerIndex<PetRecord> pets = new OwnerIndex<>(PetRecord::ownerId);
    private final Map<String, UUID> byEntity = new HashMap<>();

    // 与主世界同生命周期，绝不写入 CODEC。
    private final RecallQueue recalls = new RecallQueue();
    private final RecallBudget budget = new RecallBudget();
    private final TetheredTeleport followers = new TetheredTeleport();
    private final LanternService lanternService = new LanternService();
    private final CompassTracking tracking = new CompassTracking();

    public CompassTracking tracking() {
        return tracking;
    }

    public LanternService lanternService() {
        return lanternService;
    }

    public TetheredTeleport followers() {
        return followers;
    }

    public RecallBudget budget() {
        return budget;
    }

    public RecallQueue recalls() {
        return recalls;
    }

    private PHWorldData() {}

    private PHWorldData(List<RespawnRequest> respawnList, List<LanternRequest> lanternList, Map<String, PetRecord> records) {
        respawnList.forEach(respawns::add);
        lanternList.forEach(request -> lanterns.put(request.getPetUUID(), request));
        records.forEach((key, record) -> {
            UUID petId = UUID.fromString(key);
            pets.put(petId, record);
            byEntity.put(record.entityUuid(), petId);
        });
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
                    Codec.STRING.optionalFieldOf("Dimension", "minecraft:overworld").forGetter(LanternRequest::getDimension),
                    Codec.BOOL.optionalFieldOf("Paused", false).forGetter(LanternRequest::isPaused)
            ).apply(instance, LanternRequest::new)
    );

    public static final Codec<PHWorldData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    RespawnRequest.CODEC.listOf().optionalFieldOf("RespawnList", List.of()).forGetter(d -> d.respawns.snapshot()),
                    LANTERN_REQUEST_CODEC.listOf().optionalFieldOf("LanternList", List.of()).forGetter(d -> List.copyOf(d.lanterns.entries().values())),
                    Codec.unboundedMap(Codec.STRING, PetRecord.CODEC).optionalFieldOf("PetRecords", Map.of()).forGetter(d -> {
                        Map<String, PetRecord> out = new HashMap<>();
                        d.pets.entries().forEach((petId, record) -> out.put(petId.toString(), record));
                        return out;
                    })
            ).apply(instance, PHWorldData::new)
    );

    public static final SavedDataType<PHWorldData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, NAME),
            PHWorldData::new,
            CODEC,
            null // 模组存档无原版 DataFixTypes，等价于 NeoForge 的三参数构造。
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

    public void addRespawnRequest(RespawnRequest request) {
        respawns.add(request);
        setDirty();
    }

    public void removeRespawnRequest(RespawnRequest request) {
        if (respawns.remove(request)) setDirty();
    }

    public List<RespawnRequest> getRespawnRequestsFor(Level level, BlockPos pos) {
        return respawns.at(level, pos);
    }

    /** 拆床时立即清理最后一份请求对应的死亡档案。复活成功只消费请求，不走此路径。 */
    public List<RespawnRequest> cancelRespawnsAt(ServerLevel level, BlockPos pos) {
        List<RespawnRequest> cancelled = respawns.at(level, pos);
        if (cancelled.isEmpty()) return cancelled;
        Set<String> ended = new HashSet<>();
        for (RespawnRequest request : cancelled) {
            removeRespawnRequest(request);
            request.entityId().filter(id -> !respawns.contains(id)).ifPresent(id -> ended.add(id.toString()));
        }
        if (!ended.isEmpty()) {
            pets.entries().values().stream()
                    .filter(pet -> !pet.alive() && !pet.inBall() && ended.contains(pet.entityUuid()))
                    .map(PetRecord::petId).toList().forEach(this::removePetRecord);
        }
        return cancelled;
    }

    public boolean hasRespawnRequestFor(UUID entityId) {
        return respawns.contains(entityId);
    }

    @Nullable
    public LanternRequest getLanternRequest(UUID entityId) {
        return lanterns.get(entityId);
    }

    public boolean hasLostPets() {
        return !lanterns.isEmpty();
    }

    public List<LanternRequest> nextLostPets(UUID owner) {
        return lanterns.rotate(owner, 16);
    }

    public void setRescuePaused(LanternRequest request, boolean paused) {
        if (getLanternRequest(request.getPetUUID()) != request) return;
        if (request.isPaused() != paused) {
            request.setPaused(paused);
            setDirty();
        }
        if (!paused) {
            request.retryNow();
            lanterns.prioritize(request.getOwnerUUID(), request.getPetUUID());
        }
    }

    public void addLanternRequest(LanternRequest request) {
        if (lanterns.put(request.getPetUUID(), request)) setDirty();
    }

    public void removeLanternRequest(LanternRequest request) {
        if (lanterns.get(request.getPetUUID()) == request) removeMatchingLanternRequests(request.getPetUUID());
    }

    public void removeMatchingLanternRequests(UUID entityId) {
        if (lanterns.remove(entityId)) setDirty();
    }

    public List<LanternRequest> getLanternRequestsFor(UUID ownerId) {
        return lanterns.forOwner(ownerId);
    }

    @Nullable
    public PetRecord getPetRecord(UUID petId) {
        return pets.get(petId);
    }

    @Nullable
    public PetRecord findPetByEntity(UUID entityId) {
        UUID id = byEntity.get(entityId.toString());
        return id == null ? null : pets.get(id);
    }

    private void forgetEntity(PetRecord old) {
        if (!byEntity.remove(old.entityUuid(), old.petId())) return;
        try {
            removeMatchingLanternRequests(UUID.fromString(old.entityUuid()));
        } catch (IllegalArgumentException ignored) {
            // 无效的旧字符串不可能对应 UUID 索引中的灯笼请求。
        }
    }

    public void putPetRecord(PetRecord record) {
        PetRecord old = pets.get(record.petId());
        if (!pets.put(record.petId(), record)) return;
        if (old != null && (!record.alive() || !old.ownerId().equals(record.ownerId())
                || old.inBall() != record.inBall() || !old.ballUuid().equals(record.ballUuid())
                || !old.entityUuid().equals(record.entityUuid()))) {
            recalls.cancel(record.petId());
            forgetEntity(old);
        }
        if (old == null || !old.entityUuid().equals(record.entityUuid()) || !byEntity.containsKey(record.entityUuid())) {
            byEntity.put(record.entityUuid(), record.petId());
        }
        setDirty();
    }

    public void removePetRecord(UUID petId) {
        recalls.cancel(petId);
        PetRecord old = pets.get(petId);
        if (pets.remove(petId)) {
            forgetEntity(old);
            setDirty();
        }
    }

    public boolean hasLostPets(UUID owner) {
        return lanterns.hasOwner(owner);
    }

    public List<PetRecord> petsForRecall(UUID ownerId) {
        return pets.forOwner(ownerId);
    }

    public List<PetRecord> getPetRecordsFor(UUID ownerId) {
        List<PetRecord> list = pets.forOwner(ownerId);
        list.sort(Comparator.comparing(PetRecord::displayName));
        return list;
    }
}
