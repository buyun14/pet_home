package com.github.yzqdev.pethome.compass;

import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.network.PetCompassDataPacket;
import com.github.yzqdev.pethome.pet.PetLookup;
import com.github.yzqdev.pethome.pet.lifecycle.PetRecordMaintenance;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import javax.annotation.Nullable;

/** 罗盘服务端入口。校验物品、归属和配置，保持原有消息字段。 */
public final class CompassService {
    private CompassService() {}

    static boolean canUseCompass(ServerPlayer player) {
        return PlatformServices.get().config().petCompassEnable() && player.isAlive() && !player.isSpectator()
                && player.isHolding(PlatformServices.get().registry().petCompass());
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
        if (!PlatformServices.get().config().petCompassEnable()) {
            player.sendSystemMessage(Component.translatable("message.pet_home.pet_compass.disabled"));
        } else if (canUseCompass(player)) {
            sendRecords(player, false);
        }
    }

    public static void refresh(ServerPlayer player) {
        if (canUseCompass(player)) sendRecords(player, true);
    }

    private static void sendRecords(ServerPlayer player, boolean refreshOnly) {
        var views = PetRecordMaintenance.reconcile(player);
        var payload = CompassQuery.build(player, views, refreshOnly);
        PlatformServices.get().network().sendToPlayer(player, new PetCompassDataPacket(payload));
    }

    public static void handleAction(ServerPlayer player, CompoundTag tag) {
        if (!canUseCompass(player)) return;
        String action = tag.getStringOr("Action", "");
        var data = PHWorldData.get(player.level());
        if (data == null) return;
        if ("refresh".equals(action)) {
            refresh(player);
            return;
        }
        if ("untrack".equals(action)) {
            data.tracking().select(player, null);
            return;
        }
        PetRecord record = ownedRecord(player, tag);
        if (record == null) return;
        switch (action) {
            case "track" -> data.tracking().select(player, record);
            case "rescue", "pause_rescue" -> {
                var lost = CompassQuery.lostRequest(data, record);
                if (lost == null) return;
                boolean pause = action.equals("pause_rescue");
                data.setRescuePaused(lost, pause);
                String key = pause ? "rescue_paused" : "rescue_requested";
                player.sendSystemMessage(Component.translatable(LangDefinition.message("pet_compass." + key),
                        record.displayName()), true);
                refresh(player);
            }
            case "to_pet" -> {
                if (PlatformServices.get().config().petCompassTeleportPlayerToPet()) PetRecallService.teleportPlayerToPet(player, record);
            }
            case "to_player" -> {
                if (PlatformServices.get().config().petCompassTeleportPetToPlayer()) PetRecallService.recall(player, record, CompassService::refresh);
            }
        }
    }

    /** 仅允许删除本人已失效的档案，服务端重新检查区块状态。 */
    public static void handleForgetRequest(ServerPlayer player, CompoundTag tag) {
        if (!canUseCompass(player)) return;
        PetRecord record = ownedRecord(player, tag);
        var data = PHWorldData.get(player.level());
        if (record == null || data == null || !record.alive() || record.inBall()
                || CompassQuery.lostRequest(data, record) != null || data.recalls().contains(record.petId())
                || !PetLookup.isRecordStale(player, record)
                || PetLookup.findEntityByEntityUuid(player, record.entityUuid()) != null) return;
        data.removePetRecord(record.petId());
        player.sendSystemMessage(Component.translatable(LangDefinition.message("pet_compass.forgotten")));
        refresh(player);
    }
}
