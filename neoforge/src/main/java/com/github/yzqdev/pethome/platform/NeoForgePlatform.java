package com.github.yzqdev.pethome.platform;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

public final class NeoForgePlatform extends PlatformServices {
    private final PlatformEntityHooks entities = new NeoForgeEntityHooks();
    private final PlatformPetData data = new NeoForgePetData();
    private final PlatformConfig config = new NeoForgeConfig();
    private final PlatformRegistry registry = new NeoForgeRegistry();
    private final PlatformNetwork network = PacketDistributor::sendToPlayer;
    private final PlatformChunkTickets tickets = new NeoForgeChunkTickets();

    @Override
    public PlatformEntityHooks entities() {
        return entities;
    }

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

    @Override
    public PlatformPetData data() {
        return data;
    }

    @Override
    public PlatformConfig config() {
        return config;
    }

    @Override
    public PlatformRegistry registry() {
        return registry;
    }
}
