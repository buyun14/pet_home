package com.github.yzqdev.pethome.network;

import com.github.yzqdev.pethome.PHConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * C2S 宠物罗盘传送/召回动作（{@code PetCompassScreen} 按钮 → {@code CompassPacket.sendAction}）。
 * 载荷为 {@code PetId} / {@code Action}（to_pet / to_player）NBT；服务端
 * {@code CompassService#handleAction} 内部校验档案所有权与配置。异常 → 断开发送方连接。
 */
public record PetCompassActionPacket(CompoundTag tag) implements CustomPacketPayload {
    public static final StreamCodec<FriendlyByteBuf, PetCompassActionPacket> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, PetCompassActionPacket::tag, PetCompassActionPacket::new);
    public static final Type<PetCompassActionPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "pet_compass_action"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
