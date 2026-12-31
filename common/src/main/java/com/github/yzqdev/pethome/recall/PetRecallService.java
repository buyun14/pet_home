package com.github.yzqdev.pethome.recall;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.pet.PetLookup;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.server.entity.RecallBallEntity;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/** 罗盘和哨子共用的服务端传送逻辑。所有入口均在服务端主线程执行。 */
public final class PetRecallService {
    private static final long RECALL_TIMEOUT_TICKS = 200;
    private PetRecallService() {}

    private static void feedback(ServerPlayer player, String key, boolean withSound, Object... args) {
        player.sendSystemMessage(Component.translatable(LangDefinition.message(key), args));
        if (withSound) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, player.getSoundSource(), 0.8F, 1.0F);
        }
    }

    /** 哨子独立于罗盘开关，批量召回不打开罗盘界面。 */
    public static void recallAllPets(ServerPlayer player) {
        PHWorldData data = PHWorldData.get(player.level());
        if (data == null) return;
        int handled = 0;
        boolean waiting = false;
        for (PetRecord record : data.getPetRecordsFor(player.getUUID())) {
            if (!record.alive()) waiting = true;
            else if (recall(player, record, null)) handled++;
        }
        if (handled > 0) {
            feedback(player, "whistle_summary", true, handled);
        } else {
            feedback(player, waiting ? "pet_compass.dead_wait_respawn" : "whistle_none", false);
        }
    }

    public static void teleportPlayerToPet(ServerPlayer player, PetRecord record) {
        if (!record.ownerId().equals(player.getUUID())) return;
        if (!record.alive()) {
            feedback(player, "pet_compass.dead_wait_respawn", false);
            return;
        }
        var target = PetLookup.findEntityByEntityUuid(player, targetUuid(record));
        ServerLevel level;
        Vec3 position;
        if (target != null && !isNet(record)) {
            if (!matches(record, target) || !(target.level() instanceof ServerLevel liveLevel)) return;
            level = liveLevel;
            position = target.position();
        } else {
            level = PetLookup.resolveServerLevel(player.level().getServer(), record.dimension());
            if (level == null) return;
            position = new Vec3(record.x() + 0.5, record.y(), record.z() + 0.5);
            feedback(player, "pet_compass.not_loaded_confirm", false);
        }
        Vec3 safe = findSafeSpot(level, player, position);
        if (player.teleportTo(level, safe.x, safe.y, safe.z, Set.of(), player.getYRot(), player.getXRot(), false)) {
            feedback(player, "pet_compass.teleported", false);
        }
    }

    private static String targetUuid(PetRecord record) {
        return record.inBall() ? record.ballUuid() : record.entityUuid();
    }

    private static boolean isNet(PetRecord record) {
        return record.inBall() && "net".equals(record.ballKind());
    }

    /** 档案可能在等待区块期间转让、放生或复活，移动之前再核对实体身份和主人。 */
    static boolean matches(PetRecord record, Entity entity) {
        if (!record.alive() || !entity.isAlive() || !entity.getStringUUID().equals(targetUuid(record))) return false;
        if (record.inBall()) {
            return !isNet(record) && entity instanceof RecallBallEntity ball && !ball.isFinished()
                    && record.ownerId().equals(ball.getOwnerUUID());
        }
        return entity instanceof LivingEntity pet && record.ownerId().equals(TameableUtils.getOwnerUUIDOf(pet))
                && record.petId().equals(PetIdentity.getPetId(pet));
    }

    public static boolean recall(ServerPlayer player, PetRecord record, @Nullable Consumer<ServerPlayer> refresh) {
        PHWorldData data = PHWorldData.get(player.level());
        if (data == null || !record.ownerId().equals(player.getUUID())) return false;
        boolean fromCompass = refresh != null;
        if (!record.alive() || isNet(record)) {
            if (fromCompass) feedback(player, record.alive() ? "pet_compass.status_in_net" : "pet_compass.dead_wait_respawn", false);
            return false;
        }
        UUID targetId;
        try {
            targetId = UUID.fromString(targetUuid(record));
        } catch (IllegalArgumentException invalidId) {
            if (fromCompass) feedback(player, "pet_compass.recall_failed", false);
            return false;
        }
        Entity target = player.level().getEntityInAnyDimension(targetId);
        if (target != null) {
            data.recalls().cancel(record.petId());
            return move(player, record, target, refresh);
        }
        ServerLevel source = PetLookup.resolveServerLevel(player.level().getServer(), record.dimension());
        if (source == null) {
            if (fromCompass) feedback(player, "pet_compass.recall_failed", false);
            return false;
        }
        var request = new RecallQueue.Request(record.petId(), player.getUUID(), targetId,
                player.level().getGameTime() + RECALL_TIMEOUT_TICKS, fromCompass);
        if (!data.recalls().offer(request)) return false;
        ChunkLoader.refresh(source, new BlockPos(record.x(), record.y(), record.z()), 0);
        if (fromCompass) feedback(player, "pet_compass.recall_started", false);
        return true;
    }

    private static boolean move(ServerPlayer player, PetRecord record, Entity target, @Nullable Consumer<ServerPlayer> refresh) {
        boolean fromCompass = refresh != null;
        if (!matches(record, target)) return false;
        Vec3 safe = findSafeSpot(player.level(), target, player.position());
        Entity arrived = target.teleport(new TeleportTransition(player.level(), safe, Vec3.ZERO,
                target.getYRot(), target.getXRot(), TeleportTransition.DO_NOTHING));
        if (arrived == null) {
            if (fromCompass) feedback(player, "pet_compass.recall_failed", false);
            return false;
        }
        arrived.fallDistance = 0;
        if (arrived instanceof LivingEntity pet) {
            PetLifecycleService.updateRecord(pet);
        } else {
            PetLifecycleService.updateContainerPosition(PHWorldData.get(player.level()), record, arrived);
        }
        if (fromCompass) {
            feedback(player, record.inBall() ? "pet_compass.ball_recalled" : "pet_compass.recalled", true, record.displayName());
            refresh.accept(player);
        }
        return true;
    }

    /** 主世界每秒续期。队列只存 UUID，断线、超时和失效请求停止续期。 */
    public static void processRecallQueue(MinecraftServer server, long gameTime, Consumer<ServerPlayer> refresh) {
        PHWorldData data = PHWorldData.get(server.overworld());
        if (data == null) return;
        RecallQueue queue = data.recalls();
        for (var request : queue.snapshot()) {
            if (!queue.current(request)) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(request.ownerId());
            PetRecord record = data.getPetRecord(request.petId());
            if (player == null || record == null || !record.alive() || !request.ownerId().equals(record.ownerId())
                    || !request.targetId().toString().equals(targetUuid(record)) || isNet(record)
                    || (request.fromCompass() && (!PlatformServices.get().config().petCompassEnable() || !PlatformServices.get().config().petCompassTeleportPetToPlayer()))) {
                queue.cancel(request.petId());
                continue;
            }
            Entity target = player.level().getEntityInAnyDimension(request.targetId());
            ServerLevel source = PetLookup.resolveServerLevel(server, record.dimension());
            if (target != null) {
                queue.cancel(request.petId());
                move(player, record, target, request.fromCompass() ? refresh : null);
            } else if (source == null || gameTime >= request.deadline()) {
                queue.cancel(request.petId());
                feedback(player, "pet_compass.recall_failed", false);
            } else {
                ChunkLoader.refresh(source, new BlockPos(record.x(), record.y(), record.z()), 0);
            }
        }
    }

    public static Vec3 findSafeSpot(ServerLevel level, Entity entity, Vec3 position) {
        var dimensions = entity.getDimensions(entity.getPose());
        while (position.y < level.getMaxY() && !level.noCollision(entity, dimensions.makeBoundingBox(position))) {
            position = position.add(0, 1, 0);
        }
        return position;
    }
}
