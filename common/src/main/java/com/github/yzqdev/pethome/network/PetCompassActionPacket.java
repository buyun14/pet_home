package com.github.yzqdev.pethome.network;

import com.github.yzqdev.pethome.PHConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 共用 PetId 和 Action 的罗盘操作。归属、持有物、配置与走失状态均由服务端复核。 */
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
