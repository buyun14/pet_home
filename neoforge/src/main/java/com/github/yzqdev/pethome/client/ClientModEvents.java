package com.github.yzqdev.pethome.client;


import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.network.PetCompassDataPacket;
import com.github.yzqdev.pethome.lang.LangDefinition;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import com.github.yzqdev.pethome.registry.PHEntityRegistry;
import com.github.yzqdev.pethome.util.ItemMobTooltip;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;


@EventBusSubscriber(modid = PetHomeMod.MODID, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(PetCompassDataPacket.TYPE, (data, context) ->
                context.enqueueWork(() -> PetCompassScreen.handleData(data.tag()))
                        .exceptionally(e -> {
                            context.disconnect(Component.translatable(LangDefinition.network_failed, e.getMessage()));
                            return null;
                        }));
    }

    @SubscribeEvent
    public static void registerModels(EntityRenderersEvent.RegisterRenderers event) {

        event.registerEntityRenderer(PHEntityRegistry.NET_ENTITY.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterClientTooltip(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(ItemMobTooltip.class, ClientMobTooltip::new);

    }
}
