package com.github.yzqdev.pethome.network;

import com.github.yzqdev.pethome.client.PetCompassScreen;
import com.github.yzqdev.pethome.compass.CompassService;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class Networking {
    private Networking() {}

    public static void registerPayloadTypes() {
        PayloadTypeRegistry.serverboundPlay().register(PetCompassOpenPacket.TYPE, PetCompassOpenPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(PetCompassActionPacket.TYPE, PetCompassActionPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(PetCompassForgetRequest.TYPE, PetCompassForgetRequest.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PetCompassDataPacket.TYPE, PetCompassDataPacket.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PetCompassOpenPacket.TYPE,
                (data, context) -> CompassService.handleOpenRequest(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(PetCompassActionPacket.TYPE,
                (data, context) -> CompassService.handleAction(context.player(), data.tag()));
        ServerPlayNetworking.registerGlobalReceiver(PetCompassForgetRequest.TYPE,
                (data, context) -> CompassService.handleForgetRequest(context.player(), data.tag()));
    }

    @Environment(EnvType.CLIENT)
    public static void registerClientReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(PetCompassDataPacket.TYPE,
                (data, context) -> PetCompassScreen.handleData(data.tag()));
    }
}
