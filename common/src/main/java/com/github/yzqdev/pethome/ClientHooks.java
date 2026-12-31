package com.github.yzqdev.pethome;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;

/** 共享实体和物品仅在逻辑客户端调用。专服不加载渲染、音效或客户端发包类。 */
public abstract class ClientHooks {
    private static volatile ClientHooks instance;

    public static void install(ClientHooks hooks) {
        instance = hooks;
    }

    public static ClientHooks get() {
        if (instance == null) throw new IllegalStateException("Pet Home client is not initialized");
        return instance;
    }

    public abstract void sendToServer(CustomPacketPayload payload);
    public abstract void openCompass();
    public abstract void updateJukebox(Entity entity, byte status);
    public abstract void updateShadowHands(Entity entity, int[] times);
}
