package com.github.yzqdev.pethome.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** 服务端发包。客户端上行由仅在客户端初始化的 ClientHooks 提供。 */
@FunctionalInterface
public interface PlatformNetwork {
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);
}
