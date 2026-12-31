package com.github.yzqdev.pethome.compass;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.pet.PetLookup;
import com.github.yzqdev.pethome.pet.lifecycle.PetRecordMaintenance;
import com.github.yzqdev.pethome.storage.PetRecord;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/** 只读生成现有格式的罗盘消息。此处不修改档案、排队或发送网络包。 */
public final class CompassQuery {
    private CompassQuery() {}

    public static CompoundTag build(ServerPlayer player, List<PetRecordMaintenance.View> views, boolean refreshOnly) {
        CompoundTag out = new CompoundTag();
        out.putBoolean("RefreshOnly", refreshOnly);
        out.putBoolean("CfgToPet", PlatformServices.get().config().petCompassTeleportPlayerToPet());
        out.putBoolean("CfgToPlayer", PlatformServices.get().config().petCompassTeleportPetToPlayer());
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
            if (living != null) {
                entry.putString("Dim", living.level().dimension().identifier().toString());
                entry.putInt("X", living.getBlockX());
                entry.putInt("Y", living.getBlockY());
                entry.putInt("Z", living.getBlockZ());
                entry.putInt("Dist", (int) living.distanceTo(player));
                putLiveStatus(entry, living);
            } else {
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
            entry.putBoolean("Stale", living == null && record.alive() && !record.inBall()
                    && PetLookup.isRecordStale(player, record));
            out.put("Pet" + count++, entry);
        }
        out.putInt("Count", count);
        return out;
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
}
