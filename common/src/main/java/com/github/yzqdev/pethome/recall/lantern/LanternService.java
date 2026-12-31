package com.github.yzqdev.pethome.recall.lantern;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.recall.RecallSettings;
import com.github.yzqdev.pethome.server.block.PetBedBlock;
import com.github.yzqdev.pethome.server.block.WaywardLanternBlockEntity;
import com.github.yzqdev.pethome.storage.LanternRequest;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.PetRecord;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

/** 主世界管理所有维度的灯。只索引已加载的位置，绝不保留玩家、区块或方块实体。 */
public final class LanternService {
    private static final int SAMPLE_INTERVAL = 10;
    private static final int MANUAL_DURATION = 2400;
    private static final int COOLDOWN = 40;
    private final Map<UUID, Lamps> loaded = new HashMap<>();
    private final Map<UUID, Rescue> active = new HashMap<>();

    /** 每次方块实体重新装入都会创建新的标识，旧实例卸载时不能移除同位置的新灯。 */
    public static final class Lamp {
        private final UUID owner;
        final GlobalPos location;
        private int playerId;
        private long lastSeen = -1;
        private long since;

        private Lamp(UUID owner, GlobalPos location) {
            this.owner = owner;
            this.location = location;
        }

        private boolean nearby(ServerPlayer player, RecallSettings settings) {
            if (player.level().dimension() != location.dimension() || !owner.equals(player.getUUID())
                    || !player.isAlive() || player.isSpectator()) return false;
            var pos = location.pos();
            int range = settings.lanternOwnerRange();
            return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= range * range;
        }

        private boolean enabled(ServerPlayer player) {
            var level = player.level();
            var pos = location.pos();
            return level.hasChunksAt(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))
                    && level.getBlockEntity(pos) instanceof WaywardLanternBlockEntity be && be.lamp() == this
                    && !level.hasNeighborSignal(pos);
        }

        private boolean usable(ServerPlayer player, RecallSettings settings) {
            return nearby(player, settings) && enabled(player);
        }

        private boolean ready(ServerPlayer player, RecallSettings settings, long now) {
            // 只算主人停留时间。取方块实体和检查红石延迟到确有匹配床位时。
            if (!nearby(player, settings)) {
                lastSeen = -1;
                return false;
            }
            if (lastSeen < 0 || lastSeen + SAMPLE_INTERVAL < now || playerId != player.getId()) since = now;
            lastSeen = now;
            playerId = player.getId();
            return now - since >= settings.lanternDelaySeconds() * 20L;
        }
    }

    private static final class Lamps {
        final Map<GlobalPos, Lamp> lights = new HashMap<>();
        @Nullable Lamp manual;
        long until;
        long cutoff;
        int session;
        long cooldown;

        boolean acceptsUnbound(ServerPlayer player, long now, LanternRequest request) {
            return manual != null && session == player.getId() && now <= until && request.getTimestamp() <= cutoff;
        }
    }

    public Lamp register(UUID owner, GlobalPos location) {
        var lamp = new Lamp(owner, location);
        loaded.computeIfAbsent(owner, ignored -> new Lamps()).lights.put(location, lamp);
        return lamp;
    }

    public void unregister(Lamp lamp) {
        Lamps lamps = loaded.get(lamp.owner);
        if (lamps == null) return;
        lamps.lights.remove(lamp.location, lamp);
        if (lamps.manual == lamp) lamps.manual = null;
        if (lamps.lights.isEmpty()) loaded.remove(lamp.owner);
        var rescue = active.get(lamp.owner);
        if (rescue != null && rescue.lamp() == lamp) active.remove(lamp.owner);
    }

    public boolean working(LanternRequest request) {
        Rescue rescue = active.get(request.getOwnerUUID());
        return rescue != null && rescue.request() == request;
    }

    public String interact(ServerPlayer owner, Lamp lamp, PHWorldData data, boolean manual) {
        var lamps = loaded.get(owner.getUUID());
        if (lamps == null || !lamp.usable(owner, PlatformServices.get().config().recallSettings())) return "paused";
        if (!data.hasLostPets(owner.getUUID())) return "idle";
        if (!manual) return "ready";
        lamps.manual = lamp;
        lamps.session = owner.getId();
        lamps.until = owner.level().getServer().overworld().getGameTime() + MANUAL_DURATION;
        lamps.cutoff = owner.level().getOverworldClockTime();
        return "manual";
    }

    public void tick(MinecraftServer server, PHWorldData data, long now) {
        if (!active.isEmpty()) {
            // 传送期间可能触发方块卸载或其他生命周期回调。
            for (var id : List.copyOf(active.keySet())) {
                var owner = server.getPlayerList().getPlayer(id);
                if (owner == null) active.remove(id);
                else advance(owner, data, now);
            }
        }
        if (loaded.isEmpty() || !data.hasLostPets()) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            if ((now + id.hashCode()) % SAMPLE_INTERVAL == 0 && data.hasLostPets(id)) sample(player, data, now);
        }
    }

    /** 按主人错峰检查，候选由索引轮转，避免一个无床宠物堵住整个队列。 */
    public void sample(ServerPlayer owner, PHWorldData data, long now) {
        var id = owner.getUUID();
        Lamps lamps = loaded.get(id);
        if (lamps == null || !data.hasLostPets(id)) return;
        var settings = PlatformServices.get().config().recallSettings();
        if (lamps.manual != null && (now > lamps.until || lamps.session != owner.getId()
                || !lamps.manual.usable(owner, settings))) lamps.manual = null;
        List<Lamp> ready = new ArrayList<>();
        for (Lamp lamp : lamps.lights.values()) {
            if (lamp.ready(owner, settings, now)) ready.add(lamp);
        }
        if ((ready.isEmpty() && lamps.manual == null) || now < lamps.cooldown || active.containsKey(id)
                || active.size() >= settings.recallConcurrency()) return;
        for (LanternRequest request : data.nextLostPets(id)) {
            if (request.isPaused() || now < request.retryAfter()) continue;
            var record = data.findPetByEntity(request.getPetUUID());
            if (!eligible(data, request, record)) continue;
            if (!settings.lanternCrossDimension() && owner.level().dimension() != request.getDimensionKey()) continue;
            GlobalPos bed = record == null ? null : record.home().orElse(null);
            if (bed != null && bed.dimension() != owner.level().dimension() && lamps.manual == null) continue;
            if (bed != null && missingBed(owner, bed)) bed = null;
            else if (bed != null && (bed.dimension() != owner.level().dimension() || !owner.level().hasChunkAt(bed.pos()))) continue;
            Lamp selected = bed != null ? nearest(owner, ready, bed, settings.lanternRadius())
                    : lamps.acceptsUnbound(owner, now, request) ? lamps.manual : null;
            if (selected == null) continue;
            var rescue = new Rescue(request, selected, bed, now + 200, owner.getId());
            active.put(id, rescue);
            advance(owner, data, now);
            break;
        }
    }

    static boolean eligible(PHWorldData data, LanternRequest request, @Nullable PetRecord record) {
        // 旧存档可能只有 LanternList，加载后再从实体核实归属、指令和床。
        return record == null || (record.alive() && !record.inBall() && request.getOwnerUUID().equals(record.ownerId())
                && !data.recalls().contains(record.petId()));
    }

    static boolean missingBed(ServerPlayer owner, GlobalPos bed) {
        var level = owner.level().getServer().getLevel(bed.dimension());
        return level != null && level.hasChunkAt(bed.pos()) && !(level.getBlockState(bed.pos()).getBlock() instanceof PetBedBlock);
    }

    @Nullable
    private static Lamp nearest(ServerPlayer player, List<Lamp> ready, GlobalPos bed, int radius) {
        Lamp best = null;
        double distance = radius * radius;
        for (Lamp lamp : ready) {
            if (lamp.location.dimension() != bed.dimension()) continue;
            double d = lamp.location.pos().distSqr(bed.pos());
            if (d < distance || (d == distance && (best == null || lamp.location.pos().asLong() < best.location.pos().asLong()))) {
                if (!lamp.enabled(player)) continue;
                best = lamp;
                distance = d;
            }
        }
        return best;
    }

    public void advance(ServerPlayer owner, PHWorldData data, long now) {
        UUID id = owner.getUUID();
        Rescue rescue = active.get(id);
        if (rescue == null) return;
        var lamps = loaded.get(id);
        var settings = PlatformServices.get().config().recallSettings();
        boolean valid = lamps != null && owner.getId() == rescue.session() && rescue.lamp().usable(owner, settings)
                && (rescue.bed() != null || (lamps.manual == rescue.lamp() && lamps.acceptsUnbound(owner, now, rescue.request())));
        if (!valid || rescue.finished(owner, data, settings, now)) {
            active.remove(id, rescue);
            if (lamps != null) lamps.cooldown = now + COOLDOWN;
        }
    }
}
