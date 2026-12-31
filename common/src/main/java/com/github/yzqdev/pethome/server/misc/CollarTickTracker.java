package com.github.yzqdev.pethome.server.misc;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 服务端按维度维护换项圈后的五 tick 窗口，仅在有冷却时保存 UUID。 */
public final class CollarTickTracker {
    private CollarTickTracker() {}

    private static final Map<ResourceKey<Level>, Map<UUID, Integer>> windows = new HashMap<>();

    public static void block(Entity pet) {
        if (pet.level() instanceof ServerLevel level) {
            windows.computeIfAbsent(level.dimension(), key -> new HashMap<>()).put(pet.getUUID(), 5);
        }
    }

    public static boolean isBlocked(Entity pet) {
        if (windows.isEmpty()) return false;
        var blocked = windows.get(pet.level().dimension());
        return blocked != null && blocked.containsKey(pet.getUUID());
    }

    public static void tick(ServerLevel level) {
        var blocked = windows.get(level.dimension());
        if (blocked == null) return;
        blocked.replaceAll((id, remaining) -> remaining - 1);
        blocked.values().removeIf(remaining -> remaining <= 0);
        if (blocked.isEmpty()) windows.remove(level.dimension());
    }

    public static void clear() {
        windows.clear();
    }
}
