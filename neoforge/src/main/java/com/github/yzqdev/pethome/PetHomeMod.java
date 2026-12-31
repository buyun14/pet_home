package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.registry.PHActivityRegistry;
import com.github.yzqdev.pethome.registry.PHBlockRegistry;
import com.github.yzqdev.pethome.registry.PHCreativeTabRegistry;
import com.github.yzqdev.pethome.registry.PHDataComponents;
import com.github.yzqdev.pethome.registry.PHEffects;
import com.github.yzqdev.pethome.registry.PHEntityRegistry;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.registry.PHLootRegistry;
import com.github.yzqdev.pethome.registry.PHPOIRegistry;
import com.github.yzqdev.pethome.registry.PHParticleRegistry;
import com.github.yzqdev.pethome.registry.PHSoundRegistry;
import com.github.yzqdev.pethome.registry.PHTileEntityRegistry;
import com.github.yzqdev.pethome.registry.PHVillagePieceRegistry;
import com.github.yzqdev.pethome.registry.PHVillagerRegistry;
import com.github.yzqdev.pethome.platform.NeoForgeChunkTickets;
import com.github.yzqdev.pethome.platform.NeoForgePlatform;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.util.PHAttachments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;


@Mod(PetHomeMod.MODID)
public class PetHomeMod {

    public static final String MODID = PHConstants.MOD_ID;

    public static final PHModLogger LOGGER = PHModLogger.getInstance();

    public PetHomeMod(IEventBus modEventBus, ModContainer modContainer) {

        PlatformServices.install(new NeoForgePlatform());
        PHVillagePieceRegistry.DEF_REG.register(modEventBus);
        PHBlockRegistry.DEF_REG.register(modEventBus);

        PHPOIRegistry.DEF_REG.register(modEventBus);
        PHVillagerRegistry.DEF_REG.register(modEventBus);
        PHActivityRegistry.DEF_REG.register(modEventBus);
        PHSoundRegistry.DEF_REG.register(modEventBus);
        PHDataComponents.DATA_COMPONENT_TYPES.register(modEventBus);
        PHTileEntityRegistry.DEF_REG.register(modEventBus);
        PHEntityRegistry.DEF_REG.register(modEventBus);
        PHItemRegistry.DEF_REG.register(modEventBus);
        PHParticleRegistry.DEF_REG.register(modEventBus);
        PHEffects.EFFECTS.register(modEventBus);

        PHCreativeTabRegistry.DEF_REG.register(modEventBus);

        PHLootRegistry.DEF_REG.register(modEventBus);

        NeoForgeChunkTickets.TICKETS.register(modEventBus);
        PHAttachments.ATTACHMENT_TYPES.register(modEventBus);
        PHAttachments.ENTITY_DATA_SERIALIZERS.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.LOCAL, PetHomeConfig.SPEC, MODID + "-common.toml");

    }


}
