package com.github.yzqdev.pethome.network;

import com.github.yzqdev.pethome.PHConstants;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

/**
 * C2S 宠物罗盘「打开列表」请求（无载荷，单例）。客户端 {@code PetCompassItem} 右键 /
 * {@code CompassPacket.sendOpen} 发出；服务端 {@code CompassService#handleOpenRequest} 按主人打包宠物列表回包。
 * 异常 → 断开发送方连接（{@code LangDefinition.network_failed}）。
 */
public record PetCompassOpenPacket() implements CustomPacketPayload {
    public static final PetCompassOpenPacket INSTANCE = new PetCompassOpenPacket();
    public static final StreamCodec<FriendlyByteBuf, PetCompassOpenPacket> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);
    public static final Type<PetCompassOpenPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "pet_compass_open"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
