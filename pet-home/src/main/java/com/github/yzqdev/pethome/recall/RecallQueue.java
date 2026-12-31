package com.github.yzqdev.pethome.recall;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 归当前存档所有的临时请求。只存标识与期限，不持有玩家、世界或实体。 */
public final class RecallQueue {
    public record Request(UUID petId, UUID ownerId, UUID targetId, long deadline, boolean fromCompass) {}

    private final Map<UUID, Request> pending = new LinkedHashMap<>();

    public boolean offer(Request request) {
        return pending.putIfAbsent(request.petId(), request) == null;
    }

    public void cancel(UUID petId) {
        pending.remove(petId);
    }

    /** 回调可能传送实体并同步触发档案更新，所以按快照处理，执行前核对请求仍然有效。 */
    public List<Request> snapshot() {
        return List.copyOf(pending.values());
    }

    public boolean current(Request request) {
        return pending.get(request.petId()) == request;
    }
}
