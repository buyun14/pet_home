package com.github.yzqdev.pethome.server.event;

import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.pet.PetTicks;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** 档案错峰刷新独立于项圈冷却和附魔执行。 */
@EventBusSubscriber(modid = PetHomeMod.MODID)
public class EntityTickHandler {
    @SubscribeEvent
    public static void onLivingUpdate(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob pet)) return;
        PetTicks.beforeMobTick(pet);
    }
}
