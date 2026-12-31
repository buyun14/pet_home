package com.github.yzqdev.pethome.platform;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricPlatform extends PlatformServices {
    private final PlatformEntityHooks entities = new FabricEntityHooks();
    private final PlatformPetData data = new FabricPetData();
    private final PlatformConfig config = new FabricConfig();
    private final PlatformRegistry registry = new FabricRegistry();
    private final PlatformNetwork network = ServerPlayNetworking::send;
    private final PlatformChunkTickets tickets = new FabricChunkTickets();

    @Override
    public PlatformEntityHooks entities() {
        return entities;
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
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
