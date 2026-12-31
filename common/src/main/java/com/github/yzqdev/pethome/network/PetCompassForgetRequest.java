package com.github.yzqdev.pethome.network;

import com.github.yzqdev.pethome.PHConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * C2S 罗盘失效档案删除请求（{@code PetCompassScreen} 删除按钮二次确认 →
 * {@code CompassPacket.sendForget}）。载荷为 {@code PetId}；服务端
 * {@code CompassService#handleForgetRequest} 会再校验一次所有权。异常 → 断开发送方连接。
 */
public record PetCompassForgetRequest(CompoundTag tag) implements CustomPacketPayload {
    public static final StreamCodec<FriendlyByteBuf, PetCompassForgetRequest> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, PetCompassForgetRequest::tag, PetCompassForgetRequest::new);
    public static final Type<PetCompassForgetRequest> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "pet_compass_forget"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
