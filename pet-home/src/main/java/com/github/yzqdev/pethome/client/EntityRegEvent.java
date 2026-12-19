package com.github.yzqdev.pethome.client;

import com.github.yzqdev.pethome.PHModLogger;
import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.client.render.*;
import com.github.yzqdev.pethome.server.entity.PHEntityRegistry;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

import java.util.List;
import java.util.stream.Collectors;


/**
 * @author yzqde
 * @date time 2024/12/1 23:00
 * @modified By:
 */
@EventBusSubscriber(modid = PetHomeMod.MODID, value = Dist.CLIENT)
public class EntityRegEvent {


    @SubscribeEvent
    public static void registerEntityRender(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PHEntityRegistry.RECALL_BALL.get(), RecallBallRender::new);
        event.registerEntityRenderer(PHEntityRegistry.CHAIN_LIGHTNING.get(), ChainLightningRender::new);
        event.registerEntityRenderer(PHEntityRegistry.GIANT_BUBBLE.get(), RenderGiantBubble::new);
        event.registerEntityRenderer(PHEntityRegistry.PSYCHIC_WALL.get(), RenderPsychicWall::new);
        event.registerEntityRenderer(PHEntityRegistry.HIGHLIGHTED_BLOCK.get(), RenderHighlightedBlock::new);
        event.registerEntityRenderer(PHEntityRegistry.FEATHER.get(), RenderFeather::new);
        event.registerEntityRenderer(
                PHEntityRegistry.FOLLOWING_JUKEBOX.get(), RenderJukeboxFollower::new);
    }


    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        event.getEntityTypes().forEach(type -> LayerManager.addLayerIfApplicable(type, event));
    }
}
