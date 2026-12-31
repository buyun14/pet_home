package com.github.yzqdev.pethome.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;

import java.util.Optional;
import java.util.UUID;

/**
 * 不可变档案快照。petId 是永久身份，entityUuid 只定位当前实例。
 * 收存时 ballUuid 指向容器，旧档缺失 ballKind 按召回宝盒处理。
 */
public record PetRecord(UUID petId, UUID ownerId, String entityType, String displayName,
                        String dimension, int x, int y, int z, String entityUuid, long lastKnownTime,
                        boolean alive, boolean inBall, String ballUuid, String ballKind,
                        Optional<GlobalPos> home, int command) {

    public PetRecord(UUID petId, UUID ownerId, String entityType, String displayName, String dimension,
                     int x, int y, int z, String entityUuid, long lastKnownTime, boolean alive,
                     boolean inBall, String ballUuid, String ballKind) {
        this(petId, ownerId, entityType, displayName, dimension, x, y, z, entityUuid, lastKnownTime, alive,
                inBall, ballUuid, ballKind, Optional.empty(), -1);
    }

    public PetRecord(UUID petId, UUID ownerId, String entityType, String displayName, String dimension,
                     int x, int y, int z, String entityUuid, long lastKnownTime, boolean alive) {
        this(petId, ownerId, entityType, displayName, dimension, x, y, z, entityUuid, lastKnownTime, alive, false, "", "recall");
    }

    public PetRecord awaitingRespawn() {
        return new PetRecord(petId, ownerId, entityType, displayName, dimension, x, y, z,
                entityUuid, lastKnownTime, false, inBall, ballUuid, ballKind, home, command);
    }

    public PetRecord stored(String kind, String container, String dim, int x, int y, int z, long time) {
        return new PetRecord(petId, ownerId, entityType, displayName, dim, x, y, z,
                entityUuid, time, alive, true, container, kind, home, command);
    }

    public static final Codec<PetRecord> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("petId").forGetter(r -> r.petId.toString()),
                    Codec.STRING.fieldOf("ownerId").forGetter(r -> r.ownerId.toString()),
                    Codec.STRING.fieldOf("entityType").forGetter(r -> r.entityType),
                    Codec.STRING.fieldOf("displayName").forGetter(r -> r.displayName),
                    Codec.STRING.fieldOf("dimension").forGetter(r -> r.dimension),
                    Codec.INT.fieldOf("x").forGetter(r -> r.x),
                    Codec.INT.fieldOf("y").forGetter(r -> r.y),
                    Codec.INT.fieldOf("z").forGetter(r -> r.z),
                    Codec.STRING.fieldOf("entityUuid").forGetter(r -> r.entityUuid),
                    Codec.LONG.fieldOf("lastKnownTime").forGetter(r -> r.lastKnownTime),
                    Codec.BOOL.fieldOf("alive").forGetter(r -> r.alive),
                    Codec.BOOL.optionalFieldOf("inBall", false).forGetter(r -> r.inBall),
                    Codec.STRING.optionalFieldOf("ballUuid", "").forGetter(r -> r.ballUuid),
                    Codec.STRING.optionalFieldOf("ballKind", "recall").forGetter(r -> r.ballKind),
                    GlobalPos.CODEC.optionalFieldOf("home").forGetter(PetRecord::home),
                    Codec.INT.optionalFieldOf("command", -1).forGetter(PetRecord::command)
            ).apply(instance, PetRecord::fromCodec)
    );

    private static PetRecord fromCodec(String petId, String ownerId, String entityType, String displayName,
                                       String dimension, int x, int y, int z, String entityUuid, long lastKnownTime, boolean alive,
                                       boolean inBall, String ballUuid, String ballKind,
                                       Optional<GlobalPos> home, int command) {
        return new PetRecord(UUID.fromString(petId), UUID.fromString(ownerId), entityType, displayName,
                dimension, x, y, z, entityUuid, lastKnownTime, alive, inBall, ballUuid, ballKind, home, command);
    }
}
