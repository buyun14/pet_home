package com.github.yzqdev.pethome.recall;

import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.pet.PetLookup;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.platform.PlatformServices;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/** 罗盘的单体操作和宠物哨的随行集合。玩家手动操作优先于灯笼救援。 */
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

    /** 哨子只影响跟随宠物。默认路径按主人查档案，直接查本维度实体，不访问未加载区块。 */
    public static void recallAllPets(ServerPlayer player) {
        PHWorldData data = PHWorldData.get(player.level());
        if (data == null) return;
        int handled = 0;
        for (PetRecord record : data.petsForRecall(player.getUUID())) {
            if (!record.inBall() && record.alive() && request(player, record, null, false)) handled++;
        }
        if (handled > 0) feedback(player, "whistle_summary", true, handled);
        else feedback(player, "whistle_none", false);
        if (data.hasLostPets(player.getUUID())) feedback(player, "whistle_lost", false);
    }

    public static void teleportPlayerToPet(ServerPlayer player, PetRecord record) {
        request(player, record, null, true);
    }

    public static boolean recall(ServerPlayer player, PetRecord record, @Nullable Consumer<ServerPlayer> refresh) {
        return request(player, record, refresh, false);
    }

    private static String targetUuid(PetRecord record) {
        return record.inBall() ? record.ballUuid() : record.entityUuid();
    }

    /** 档案可能在等待区块期间转让、放生或复活，移动之前再次核对实体、永久身份和主人。 */
    public static boolean matches(PetRecord record, Entity entity) {
        if (!record.alive() || !entity.isAlive() || !entity.getStringUUID().equals(targetUuid(record))) return false;
        if (record.inBall()) {
            return "recall".equals(record.ballKind()) && entity instanceof RecallBallEntity ball && !ball.isFinished()
                    && record.ownerId().equals(ball.getOwnerUUID());
        }
        return entity instanceof LivingEntity pet && TameableUtils.isTamed(pet)
                && record.ownerId().equals(TameableUtils.getOwnerUUIDOf(pet))
                && record.petId().equals(PetIdentity.getPetId(pet));
    }

    public static boolean canMove(Entity pet) {
        return pet.isAlive() && !pet.isVehicle() && !pet.isPassenger() && !(pet instanceof Mob mob && mob.isLeashed());
    }

    private static boolean inWhistleRange(ServerPlayer owner, ServerLevel level, Vec3 pos, RecallSettings settings) {
        int range = settings.whistleRange();
        if (level != owner.level()) return range == 0 && settings.whistleLoadChunks();
        return range == 0 || owner.distanceToSqr(pos) <= (double) range * range;
    }

    private static boolean request(ServerPlayer player, PetRecord record, @Nullable Consumer<ServerPlayer> refresh, boolean visit) {
        PHWorldData data = PHWorldData.get(player.level());
        if (data == null || !player.getUUID().equals(record.ownerId()) || !player.isAlive() || player.isSpectator()) return false;
        boolean compass = visit || refresh != null;
        if (!record.alive() || (record.inBall() && (!compass || !"recall".equals(record.ballKind())))) {
            if (compass) feedback(player, record.alive() ? "pet_compass.status_in_net" : "pet_compass.dead_wait_respawn", false);
            return false;
        }
        UUID id;
        try {
            id = UUID.fromString(targetUuid(record));
        } catch (IllegalArgumentException invalidId) {
            if (compass) feedback(player, "pet_compass.recall_failed", false);
            return false;
        }
        var config = PlatformServices.get().config().recallSettings();
        Entity target = compass || (config.whistleLoadChunks() && config.whistleRange() == 0)
                ? player.level().getEntityInAnyDimension(id) : player.level().getEntity(id);
        long time = player.level().getServer().overworld().getGameTime();
        if (target != null) {
            if (!eligible(record, player, target, compass, visit, config)) {
                if (compass) feedback(player, "pet_compass.recall_failed", false);
                return false;
            }
            if (!compass && data.recalls().contains(record.petId())) return false;
            if (data.budget().tryMove(time, config.recallTransfersPerTick())) {
                data.recalls().cancel(record.petId());
                return move(player, record, target, refresh, visit, data);
            }
        } else if (!compass && !remoteFollower(player, data, record, id, config)) {
            return false;
        }
        var request = new RecallQueue.Request(record.petId(), player.getUUID(), id,
                time + RECALL_TIMEOUT_TICKS, compass, visit);
        if (!data.recalls().offer(request)) return false;
        if (compass) feedback(player, "pet_compass.recall_started", false);
        return true;
    }

    private static boolean eligible(PetRecord record, ServerPlayer player, Entity target, boolean compass,
                                    boolean visit, RecallSettings settings) {
        if (!matches(record, target) || (!visit && !canMove(target))) return false;
        return compass || (target instanceof LivingEntity pet && !record.inBall()
                && inWhistleRange(player, (ServerLevel) pet.level(), pet.position(), settings)
                && TameableUtils.shouldUnloadToLantern(pet));
    }

    private static boolean remoteFollower(ServerPlayer player, PHWorldData data, PetRecord record, UUID id, RecallSettings settings) {
        if (!settings.whistleLoadChunks() || record.inBall()) return false;
        var lost = data.getLanternRequest(id);
        if (lost == null || !player.getUUID().equals(lost.getOwnerUUID())) return false;
        var level = PetLookup.resolveServerLevel(player.level().getServer(), lost.getDimension());
        return level != null && inWhistleRange(player, level, Vec3.atCenterOf(lost.getChunkPosition()), settings);
    }

    private static boolean move(ServerPlayer player, PetRecord record, Entity target,
                                @Nullable Consumer<ServerPlayer> refresh, boolean visit, PHWorldData data) {
        ServerLevel destination = visit ? (ServerLevel) target.level() : player.level();
        Vec3 safe = SafePetPlacement.find(destination, visit ? player : target,
                visit ? target.blockPosition() : player.blockPosition());
        if (safe == null) {
            if (visit || refresh != null) feedback(player, "pet_compass.unsafe", false);
            return false;
        }
        if (visit) {
            boolean ok = player.teleportTo(destination, safe.x, safe.y, safe.z, Set.of(), player.getYRot(), player.getXRot(), false);
            feedback(player, ok ? "pet_compass.teleported" : "pet_compass.recall_failed", ok);
            return ok;
        }
        var lost = data.getLanternRequest(target.getUUID());
        Entity arrived = transfer(target, destination, safe);
        if (arrived == null) {
            if (refresh != null) feedback(player, "pet_compass.recall_failed", false);
            return false;
        }
        if (arrived instanceof LivingEntity pet) {
            if (lost != null) data.removeLanternRequest(lost);
            PetLifecycleService.updateRecord(pet);
        } else {
            PetLifecycleService.updateContainerPosition(data, record, arrived);
        }
        if (refresh != null) {
            feedback(player, record.inBall() ? "pet_compass.ball_recalled" : "pet_compass.recalled", true, record.displayName());
            refresh.accept(player);
        }
        return true;
    }

    @Nullable
    public static Entity transfer(Entity target, ServerLevel destination, Vec3 safe) {
        Entity arrived = target.teleport(new TeleportTransition(destination, safe, Vec3.ZERO,
                target.getYRot(), target.getXRot(), TeleportTransition.DO_NOTHING));
        if (arrived == null || !arrived.isAlive() || arrived.level() != destination || arrived.distanceToSqr(safe) > 1) return null;
        arrived.fallDistance = 0;
        if (arrived instanceof Mob mob) mob.getNavigation().stop();
        return arrived;
    }

    public static void processRecallQueue(MinecraftServer server, long time, Consumer<ServerPlayer> refresh) {
        PHWorldData data = PHWorldData.get(server.overworld());
        if (data == null || data.recalls().isEmpty()) return;
        RecallQueue queue = data.recalls();
        var config = PlatformServices.get().config();
        var settings = config.recallSettings();
        for (var req : queue.nextBatch(32)) {
            if (!queue.current(req)) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(req.ownerId());
            PetRecord record = data.getPetRecord(req.petId());
            if (player == null || !player.isAlive() || player.isSpectator() || record == null || !record.alive()
                    || !req.ownerId().equals(record.ownerId()) || !req.targetId().toString().equals(targetUuid(record))
                    || (record.inBall() && !"recall".equals(record.ballKind()))
                    || (req.fromCompass() && (!config.petCompassEnable() || !(req.visit()
                            ? config.petCompassTeleportPlayerToPet() : config.petCompassTeleportPetToPlayer())))) {
                queue.cancel(req.petId());
                continue;
            }
            Entity target = req.fromCompass() || (settings.whistleLoadChunks() && settings.whistleRange() == 0)
                    ? player.level().getEntityInAnyDimension(req.targetId()) : player.level().getEntity(req.targetId());
            if (time < req.deadline() && target != null
                    && eligible(record, player, target, req.fromCompass(), req.visit(), settings)) {
                if (!data.budget().tryMove(time, settings.recallTransfersPerTick())) continue;
                queue.cancel(req.petId());
                move(player, record, target, req.fromCompass() && !req.visit() ? refresh : null, req.visit(), data);
                continue;
            }
            if (time < req.deadline() && target == null && (req.fromCompass()
                    || remoteFollower(player, data, record, req.targetId(), settings))) {
                var lost = data.getLanternRequest(req.targetId());
                ServerLevel level = PetLookup.resolveServerLevel(server, lost == null ? record.dimension() : lost.getDimension());
                BlockPos pos = lost == null ? new BlockPos(record.x(), record.y(), record.z()) : lost.getChunkPosition();
                if (level != null && data.budget().request(level, pos, time, settings.recallConcurrency())
                        != RecallBudget.Result.MISSING) continue;
            }
            queue.cancel(req.petId());
            if (req.fromCompass()) feedback(player, "pet_compass.recall_failed", false);
        }
    }
}
