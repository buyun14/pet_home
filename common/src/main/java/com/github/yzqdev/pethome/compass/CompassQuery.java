package com.github.yzqdev.pethome.compass;

import com.github.yzqdev.pethome.pet.PetLookup;
import com.github.yzqdev.pethome.pet.PetResidence;
import com.github.yzqdev.pethome.pet.lifecycle.PetRecordMaintenance;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.server.block.PetBedBlock;
import com.github.yzqdev.pethome.storage.LanternRequest;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

/** 只读生成现有格式的罗盘消息。此处不修改档案、排队或发送网络包。 */
public final class CompassQuery {
    private CompassQuery() {}

    public static CompoundTag build(ServerPlayer player, List<PetRecordMaintenance.View> views, boolean refreshOnly) {
        CompoundTag out = new CompoundTag();
        out.putBoolean("RefreshOnly", refreshOnly);
        out.putBoolean("CfgToPet", PlatformServices.get().config().petCompassTeleportPlayerToPet());
        out.putBoolean("CfgToPlayer", PlatformServices.get().config().petCompassTeleportPetToPlayer());
        var data = PHWorldData.get(player.level());
        int count = 0;
        for (var view : views) {
            PetRecord record = view.record();
            if (!record.ownerId().equals(player.getUUID())) continue;
            LivingEntity living = view.live();
            CompoundTag entry = new CompoundTag();
            entry.putString("PetId", record.petId().toString());
            entry.putString("Name", record.displayName());
            entry.putString("Type", record.entityType());
            entry.putString("EntityUuid", record.entityUuid());
            entry.putLong("LastTime", record.lastKnownTime());
            var lost = lostRequest(data, record);
            var home = (living == null ? record.home() : PetResidence.home(living, record)).orElse(null);
            boolean missing = false;
            if (home != null) {
                entry.putString("HomeDim", home.dimension().identifier().toString());
                entry.putInt("HomeX", home.pos().getX());
                entry.putInt("HomeY", home.pos().getY());
                entry.putInt("HomeZ", home.pos().getZ());
                var level = player.level().getServer().getLevel(home.dimension());
                missing = level != null && level.hasChunkAt(home.pos())
                        && !(level.getBlockState(home.pos()).getBlock() instanceof PetBedBlock);
                if (missing) entry.putBoolean("HomeMissing", true);
            }
            if (lost != null) {
                long retry = lost.retryAfter() - player.level().getServer().overworld().getGameTime();
                String rescue;
                if (lost.isPaused()) rescue = "paused";
                else if (data.lanternService().working(lost)) rescue = "searching";
                else if (retry > 0) {
                    rescue = "retry";
                    entry.putInt("RetrySeconds", (int) ((retry + 19) / 20));
                } else if (missing || home == null) rescue = "unbound";
                else if (!PlatformServices.get().config().recallSettings().lanternCrossDimension()
                        && lost.getDimensionKey() != home.dimension()) rescue = "dimension";
                else rescue = "waiting";
                entry.putString("Rescue", rescue);
            }
            if (living != null) {
                entry.putString("Dim", living.level().dimension().identifier().toString());
                entry.putInt("X", living.getBlockX());
                entry.putInt("Y", living.getBlockY());
                entry.putInt("Z", living.getBlockZ());
                entry.putInt("Dist", (int) living.distanceTo(player));
                putLiveStatus(entry, living);
            } else {
                if (record.command() >= 0) entry.putInt("Cmd", record.command());
                entry.putString("Dim", record.dimension());
                entry.putInt("X", record.x());
                entry.putInt("Y", record.y());
                entry.putInt("Z", record.z());
                if (record.alive()) {
                    entry.putInt("Dist", (int) player.position().distanceTo(
                            Vec3.atCenterOf(new BlockPos(record.x(), record.y(), record.z()))));
                }
            }
            entry.putBoolean("Loaded", living != null);
            entry.putBoolean("Alive", record.alive());
            entry.putBoolean("InBall", record.inBall());
            entry.putString("BallKind", record.ballKind());
            entry.putBoolean("Stale", living == null && record.alive() && !record.inBall() && lost == null
                    && (data == null || !data.recalls().contains(record.petId()))
                    && PetLookup.isRecordStale(player, record));
            out.put("Pet" + count++, entry);
        }
        out.putInt("Count", count);
        return out;
    }

    @Nullable
    static LanternRequest lostRequest(@Nullable PHWorldData data, PetRecord record) {
        if (data == null || !record.alive() || record.inBall()) return null;
        try {
            var request = data.getLanternRequest(UUID.fromString(record.entityUuid()));
            return request != null && record.ownerId().equals(request.getOwnerUUID()) ? request : null;
        } catch (IllegalArgumentException invalidId) {
            return null;
        }
    }

    /** 仅已加载宠物发送实时血量与附魔。 */
    private static void putLiveStatus(CompoundTag entry, LivingEntity living) {
        entry.putFloat("Health", living.getHealth());
        entry.putFloat("MaxHealth", living.getMaxHealth());
        entry.putInt("Cmd", PetResidence.command(living));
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
}
