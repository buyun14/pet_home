package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.enchantment.tick.ExperienceOrbStack;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** 原版没有公开合并份数的读写接口。只访问 count，沿用原版合并、拾取和存档逻辑。 */
@Mixin(ExperienceOrb.class)
abstract class ExperienceOrbMixin implements ExperienceOrbStack {
    @Shadow private int count;

    @Override
    public int pet_home$getCount() {
        return count;
    }

    @Override
    public void pet_home$setCount(int count) {
        this.count = count;
    }
}
