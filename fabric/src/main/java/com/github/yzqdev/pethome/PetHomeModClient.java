package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.client.ClientGameEvents;
import com.github.yzqdev.pethome.client.ClientModEvents;
import com.github.yzqdev.pethome.client.PetInfoHudOverlay;
import com.github.yzqdev.pethome.client.compass.CompassPacket;
import com.github.yzqdev.pethome.client.gui.PetHomeConfigCommand;
import com.github.yzqdev.pethome.network.Networking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;

/**
 * 客户端入口（{@code ClientModInitializer}）。只做注册接线：
 * 客户端包接收器 → 粒子 provider → 宠物信息 HUD → 实体渲染器/叠加层/tooltip → {@code /pet_home_config} 客户端命令。
 */
public class PetHomeModClient extends ClientHooks implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientHooks.install(this);
        Networking.registerClientReceivers();

        ClientGameEvents.registerClientListeners();

        PetInfoHudOverlay.init();

        ClientModEvents.registerEntityRenderers();
        ClientModEvents.registerLayers();
        ClientModEvents.registerTooltipComponents();
        ClientModEvents.registerItemTooltips();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                PetHomeConfigCommand.register(dispatcher));
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    @Override
    public void openCompass() {
        CompassPacket.sendOpen();
    }

    @Override
    public void updateJukebox(Entity entity, byte status) {
        ClientGameEvents.updateEntityStatus(entity, status);
    }

    @Override
    public void updateShadowHands(Entity entity, int[] times) {
        ClientGameEvents.updateVisualDataForMob(entity, times);
    }
}
