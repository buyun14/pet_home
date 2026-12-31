package com.github.yzqdev.pethome.mixin.client;

import com.github.yzqdev.pethome.compat.geckolib.GeoOverlayCompat;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fabric 的生物渲染层回调只覆盖 LivingEntityRenderer。其余渲染器仅在资源加载时检查一次。 */
@Mixin(EntityRenderers.class)
abstract class GeckoLayerMixin {
    @Inject(method = "createEntityRenderers", at = @At("RETURN"))
    private static void pet_home$addLayers(CallbackInfoReturnable<Map<EntityType<?>, EntityRenderer<?, ?>>> cir) {
        if (!FabricLoader.getInstance().isModLoaded("geckolib")) return;
        for (var renderer : cir.getReturnValue().values()) {
            if (!(renderer instanceof LivingEntityRenderer<?, ?, ?>)) GeoOverlayCompat.tryApply(renderer);
        }
    }
}
