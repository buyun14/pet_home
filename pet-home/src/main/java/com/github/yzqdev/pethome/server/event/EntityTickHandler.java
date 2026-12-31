package com.github.yzqdev.pethome.server.event;

import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.server.misc.CollarTickTracker;
import com.github.yzqdev.pethome.server.misc.DrunkEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** 档案错峰刷新独立于项圈冷却和附魔执行。 */
@EventBusSubscriber(modid = PetHomeMod.MODID)
public class EntityTickHandler {
    @SubscribeEvent
    public static void onLivingUpdate(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob pet)) return;
        if (pet.level() instanceof ServerLevel level) {
            if ((pet.tickCount + pet.getId()) % 20 == 0) PetLifecycleService.updateRecord(pet);
            if (CollarTickTracker.isBlocked(pet)) return;
            if (pet instanceof Monster monster) DrunkEffect.tick(monster, level);
        }
        PetEnchantmentService.lookup(pet).tick(pet);
    }
}
