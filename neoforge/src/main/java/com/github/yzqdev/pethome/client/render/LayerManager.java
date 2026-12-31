package com.github.yzqdev.pethome.client.render;

import net.minecraft.world.entity.EntityTypes;
import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.compat.geckolib.GeoOverlayCompat;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import com.github.yzqdev.pethome.platform.PlatformServices;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;


public class LayerManager {

    private static boolean geckolibLoaded() {
        return PlatformServices.get().isModLoaded("geckolib");
    }

    public static void addLayerIfApplicable(EntityType<?> entityType, EntityRenderersEvent.AddLayers event) {
        if (entityType == EntityTypes.ENDER_DRAGON) {
            return;
        }


        try {
            EntityRenderer<?, ?> renderer = event.getRenderer(entityType);
            if (renderer instanceof LivingEntityRenderer<?, ?, ?> livingEntityRenderer) {
                // 26.1: addLayer 要求 RenderLayerParent<S, M>；LivingEntityRenderer 实现了该接口，
                // 但 S 是具体子类的 RenderState，需要按渲染器自身的泛型参数构造
                applyLayer(livingEntityRenderer);
            } else if (geckolibLoaded() && GeoOverlayCompat.tryApply(renderer)) {
                // GeckoLib 渲染器（GeoEntityRenderer/GeoReplacedEntityRenderer 直接继承 EntityRenderer，
                // 原版 layer 体系挂不上）：适配层按 GeckoLib 公开 API withRenderLayer 挂载
                PetHomeMod.LOGGER.debug(
                        "Applied pet overlays via GeckoLib compat to {}",
                        BuiltInRegistries.ENTITY_TYPE.getKey(entityType));
            }
        } catch (Exception e) {
            PetHomeMod.LOGGER.warn("Failed to apply pet overlays layer to {}: {}",
                    BuiltInRegistries.ENTITY_TYPE.getKey(entityType), e.getMessage());
        }


    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applyLayer(LivingEntityRenderer renderer) {
        renderer.addLayer(new LayerPetOverlays(renderer));
    }
}
