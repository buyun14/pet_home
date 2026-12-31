package com.github.yzqdev.pethome.enchantment.tick;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;

/** 原版经验球的 Value 是单份经验，Count 是合并份数。按份扣减，避免逐份结算或序列化实体。 */
public interface ExperienceOrbStack {
    int pet_home$getCount();
    void pet_home$setCount(int count);

    static int take(ExperienceOrb orb, int limit) {
        if (limit <= 0 || orb.isRemoved() || !(orb.level() instanceof ServerLevel level)) return 0;
        var stack = (ExperienceOrbStack) orb;
        int count = stack.pet_home$getCount();
        int value = orb.getValue();
        if (count <= 0 || value <= 0) return 0;
        int amount = (int) Math.min(limit, (long) value * count);
        int remaining = count - amount / value;
        int partial = amount % value;
        if (partial != 0) {
            // 整份留在原实体上。仅拆分最后一份，若其他模组阻止生成找零球，则保留这一份。
            var change = new ExperienceOrb(level, orb.getX(), orb.getY(), orb.getZ(), value - partial);
            if (level.addFreshEntity(change)) remaining--;
            else amount -= partial;
        }
        if (remaining == 0) orb.discard();
        else stack.pet_home$setCount(remaining);
        return amount;
    }
}
