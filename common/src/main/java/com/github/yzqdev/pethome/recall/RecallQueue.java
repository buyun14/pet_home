package com.github.yzqdev.pethome.recall;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

/** 归当前存档所有的临时请求。只存标识与期限，不持有玩家、世界或实体。 */
public final class RecallQueue {
    public record Request(UUID petId, UUID ownerId, UUID targetId, long deadline, boolean fromCompass, boolean visit) {
        public Request(UUID petId, UUID ownerId, UUID targetId, long deadline, boolean fromCompass) {
            this(petId, ownerId, targetId, deadline, fromCompass, false);
        }
    }

    private final LinkedHashMap<UUID, Request> pending = new LinkedHashMap<>();

    public boolean offer(Request request) {
        Request old = pending.putIfAbsent(request.petId(), request);
        if (old == null) return true;
        if (request.fromCompass() && !old.fromCompass()) {
            pending.put(request.petId(), request);
            return true;
        }
        return false;
    }

    public void cancel(UUID petId) {
        pending.remove(petId);
    }

    public boolean contains(UUID petId) {
        return pending.containsKey(petId);
    }

    public boolean isEmpty() {
        return pending.isEmpty();
    }

    /** 有界轮询。等待区块的玩家不会一直占据队首。 */
    public List<Request> nextBatch(int limit) {
        int size = Math.min(pending.size(), limit);
        var batch = new ArrayList<Request>(size);
        for (int i = 0; i < size; i++) {
            Request request = pending.pollFirstEntry().getValue();
            pending.put(request.petId(), request);
            batch.add(request);
        }
        return batch;
    }

    public List<Request> snapshot() {
        return List.copyOf(pending.values());
    }

    public boolean current(Request request) {
        return pending.get(request.petId()) == request;
    }
}
