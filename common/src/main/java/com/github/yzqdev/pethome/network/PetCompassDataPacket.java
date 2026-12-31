package com.github.yzqdev.pethome.network;

import com.github.yzqdev.pethome.PHConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 服务端发送罗盘列表或单个追踪目标。追踪和刷新包均不会主动打开界面。 */
public record PetCompassDataPacket(CompoundTag tag) implements CustomPacketPayload {
    public static final StreamCodec<FriendlyByteBuf, PetCompassDataPacket> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, PetCompassDataPacket::tag, PetCompassDataPacket::new);
    public static final Type<PetCompassDataPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "pet_compass_data"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
