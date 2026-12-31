package com.github.yzqdev.pethome.client;

import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.ClientHooks;
import com.github.yzqdev.pethome.client.compass.CompassPacket;
import com.github.yzqdev.pethome.client.gui.PetHomeConfigScreen;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = PetHomeMod.MODID, dist = Dist.CLIENT)
public final class PetHomeModClient extends ClientHooks {
    public PetHomeModClient(IEventBus modEventBus, ModContainer modContainer) {
        ClientGameEvents.registerClientListeners(modEventBus);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class,
                (container, modListScreen) -> new PetHomeConfigScreen(modListScreen));
        ClientHooks.install(this);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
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
