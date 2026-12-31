package com.github.yzqdev.pethome.compass;

import com.github.yzqdev.pethome.network.PetCompassDataPacket;
import com.github.yzqdev.pethome.pet.PetLookup;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

/** 每个在线主人一个临时目标。只读已加载实体，位置未变化时不发包。 */
public final class CompassTracking {
    private final Map<UUID, Selection> selections = new HashMap<>();

    private record Selection(int session, Target target) {}

    record Target(UUID id, String name, String dimension, BlockPos pos, boolean live) {
        CompoundTag packet() {
            var tag = emptyPacket();
            tag.putString("PetId", id.toString());
            tag.putString("Name", name);
            tag.putString("Dim", dimension);
            tag.putInt("X", pos.getX());
            tag.putInt("Y", pos.getY());
            tag.putInt("Z", pos.getZ());
            tag.putBoolean("Loaded", live);
            return tag;
        }
    }

    @Nullable
    static Target lookup(ServerPlayer owner, @Nullable PetRecord record) {
        if (record == null || !record.ownerId().equals(owner.getUUID()) || !record.alive()
                || (record.inBall() && !"recall".equals(record.ballKind()))) return null;
        var entity = PetLookup.findEntityByEntityUuid(owner, record.inBall() ? record.ballUuid() : record.entityUuid());
        if (entity != null) {
            if (!PetRecallService.matches(record, entity)) return null;
            return new Target(record.petId(), record.displayName(), entity.level().dimension().identifier().toString(),
                    entity.blockPosition(), true);
        }
        return new Target(record.petId(), record.displayName(), record.dimension(),
                new BlockPos(record.x(), record.y(), record.z()), false);
    }

    void select(ServerPlayer player, @Nullable PetRecord record) {
        var target = lookup(player, record);
        if (target == null) selections.remove(player.getUUID());
        else selections.put(player.getUUID(), new Selection(player.getId(), target));
        send(player, target);
    }

    public void tick(MinecraftServer server, PHWorldData data, long time) {
        if (selections.isEmpty()) return;
        var iterator = selections.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if ((time + entry.getKey().hashCode()) % 20 != 0) continue;
            var player = server.getPlayerList().getPlayer(entry.getKey());
            var selection = entry.getValue();
            if (player == null) {
                iterator.remove();
                continue;
            }
            if (player.getId() != selection.session() || !player.isAlive() || player.isSpectator()
                    || !PlatformServices.get().config().petCompassEnable()) {
                iterator.remove();
                send(player, null);
                continue;
            }
            if (!CompassService.canUseCompass(player)) continue;
            var target = lookup(player, data.getPetRecord(selection.target().id()));
            if (selection.target().equals(target)) continue;
            if (target == null) iterator.remove();
            else entry.setValue(new Selection(player.getId(), target));
            send(player, target);
        }
    }

    private static CompoundTag emptyPacket() {
        var tag = new CompoundTag();
        tag.putBoolean("TrackingOnly", true);
        tag.putBoolean("RefreshOnly", true);
        return tag;
    }

    private static void send(ServerPlayer player, @Nullable Target target) {
        var packet = target == null ? emptyPacket() : target.packet();
        PlatformServices.get().network().sendToPlayer(player, new PetCompassDataPacket(packet));
    }
}
