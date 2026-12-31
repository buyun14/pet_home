package com.github.yzqdev.pethome.platform;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

public final class NeoForgePlatform extends PlatformServices {
    private final PlatformNetwork network = PacketDistributor::sendToPlayer;
    private final PlatformChunkTickets tickets = new NeoForgeChunkTickets();

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public PlatformNetwork network() {
        return network;
    }

    @Override
    public PlatformChunkTickets tickets() {
        return tickets;
    }
}
