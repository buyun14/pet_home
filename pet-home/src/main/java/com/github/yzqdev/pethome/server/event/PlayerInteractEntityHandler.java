package com.github.yzqdev.pethome.server.event;

import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.interaction.PetInteractionService;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** 只在交互已被处理时取消原版事件，保留客户端的挥手反馈。 */
@EventBusSubscriber(modid = PetHomeMod.MODID)
public class PlayerInteractEntityHandler {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractWithEntity(PlayerInteractEvent.EntityInteract event) {
        var result = PetInteractionService.interact(event.getEntity(), event.getHand(), event.getTarget(), event.getItemStack());
        if (result == InteractionResult.PASS) return;
        event.setCanceled(true);
        event.setCancellationResult(result);
    }
}
