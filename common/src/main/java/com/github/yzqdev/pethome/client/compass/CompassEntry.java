package com.github.yzqdev.pethome.client.compass;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

/** 罗盘的客户端快照。旧包缺少住所、指令或走失数据时仍可显示。 */
public record CompassEntry(
        UUID petId, String name, String type, String dim, int x, int y, int z, int dist,
        boolean loaded, boolean alive, boolean inBall, String ballKind, boolean stale, boolean sameDim,
        long lastTime, float health, float maxHealth, int cmd, String enchants,
        @Nullable Home home, String rescue, int retrySeconds) {

    public record Home(String dim, int x, int y, int z, boolean missing) {}

    public enum Filter {
        ALL, FOLLOW, HOME, LOST, STORED, DEAD;

        public boolean accepts(CompassEntry entry) {
            return switch (this) {
                case ALL -> true;
                case FOLLOW -> entry.alive && !entry.inBall && !entry.stale && !entry.lost() && entry.cmd == 2;
                case HOME -> entry.home != null && !entry.home.missing;
                case LOST -> entry.lost();
                case STORED -> entry.inBall;
                case DEAD -> !entry.alive;
            };
        }
    }

    public enum Action {
        TRACK, UNTRACK, RESCUE, PAUSE_RESCUE, TO_PLAYER, TO_PET, FORGET
    }

    public boolean lost() {
        return alive && !inBall && !stale && !rescue.isEmpty();
    }

    public boolean inNet() {
        return inBall && "net".equals(ballKind);
    }

    public boolean hasDetailLine() {
        return alive && !inBall && !stale && (health >= 0 || (cmd >= 0 && cmd <= 2));
    }

    public boolean hasActions() {
        return stale || (alive && !inNet());
    }

    /** 渲染和点选共享操作顺序。救援请求只改变优先级，不绕过灯笼条件或传送开关。 */
    public List<Action> actions(boolean toPet, boolean toPlayer, boolean tracked) {
        if (stale) return List.of(Action.FORGET);
        if (!hasActions()) return List.of();
        var result = new ArrayList<Action>(5);
        result.add(tracked ? Action.UNTRACK : Action.TRACK);
        if (lost()) {
            if (!"searching".equals(rescue)) result.add(Action.RESCUE);
            if (!"paused".equals(rescue)) result.add(Action.PAUSE_RESCUE);
        }
        if (toPlayer) result.add(Action.TO_PLAYER);
        if (toPet) result.add(Action.TO_PET);
        return result;
    }
}
