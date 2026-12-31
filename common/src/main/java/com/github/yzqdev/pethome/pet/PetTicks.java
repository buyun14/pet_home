package com.github.yzqdev.pethome.pet;

import com.github.yzqdev.pethome.compass.CompassService;
import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.enchantment.tick.ExperienceTransfer;
import com.github.yzqdev.pethome.enchantment.tick.TetheredTeleport;
import com.github.yzqdev.pethome.interaction.OwnershipItems;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.recall.ChunkLoader;
import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.server.misc.CollarTickTracker;
import com.github.yzqdev.pethome.server.misc.DrunkEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** 平台事件只负责选择时机。档案刷新独立于项圈冷却，跨维度队列只由主世界推进。 */
public final class PetTicks {
    private PetTicks() {}

    public static void beforeMobTick(Mob pet) {
        if (pet.level() instanceof ServerLevel level) {
            if ((pet.tickCount + pet.getId()) % 20 == 0) PetLifecycleService.updateRecord(pet);
            if ((pet.tickCount + pet.getId()) % 100 == 0) PetResidence.guideWanderer(pet, level);
            if (CollarTickTracker.isBlocked(pet)) return;
            if (pet instanceof Monster monster) DrunkEffect.tick(monster, level);
        }
        PetEnchantmentService.lookup(pet).tick(pet);
    }

    public static void afterLevelTick(ServerLevel level) {
        CollarTickTracker.tick(level);
        long time = level.getGameTime();
        if (level.dimension() == Level.OVERWORLD && time % ChunkLoader.REFRESH_INTERVAL == 0) {
            PetRecallService.processRecallQueue(level.getServer(), time, CompassService::refresh);
        }
        if (time % 10 != 0) return;
        ExperienceTransfer.tick(level);
        if (level.dimension() == Level.OVERWORLD) TetheredTeleport.tick();
    }

    public static void serverStopped() {
        TetheredTeleport.clear();
        CollarTickTracker.clear();
        OwnershipItems.clearPendingReleases();
    }
}
