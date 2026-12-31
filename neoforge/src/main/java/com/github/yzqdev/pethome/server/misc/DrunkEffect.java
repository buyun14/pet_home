package com.github.yzqdev.pethome.server.misc;

import com.github.yzqdev.pethome.registry.PHEffects;
import com.github.yzqdev.pethome.registry.PHParticleRegistry;
import com.github.yzqdev.pethome.util.LivingUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;

import java.util.List;

public class DrunkEffect extends MobEffect {
    public DrunkEffect(MobEffectCategory type, int color, boolean isInstant) {
        super(type, color);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tick, int amp) {
        if (tick % 5 == 0) {
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean isBeneficial() {
        return false;
    }

    public static void tick(Monster monster, ServerLevel level) {
        if (!monster.hasEffect(PHEffects.DRUNK)) return;
        List<Monster> genericMobs = level.getEntitiesOfClass(Monster.class, LivingUtils.getBoundingBoxAroundEntity(monster, (double) 10.0F));
        if (genericMobs == null) {
            return;
        }
        double x = monster.getX();
        double y = monster.getY() + monster.getBbHeight() + 0.4;
        double z = monster.getZ();
        if (level.getGameTime() % 10 == 0) {
            level.sendParticles(PHParticleRegistry.QUESTION_MARK_PARTICLE_TYPE.get(), x, y, z, 1, 0, 0, 0, 0.0D);
        }

        if (genericMobs.isEmpty()) {
            return;
        }

        var random = monster.getRandom();
        Monster others = genericMobs.get(random.nextInt(genericMobs.size()));
        if (genericMobs.size() > 2) {
            while (others == monster) {
                others = genericMobs.get(random.nextInt(genericMobs.size()));
            }
        }

        if (others == null) {
            monster.setTarget((LivingEntity) null);
        } else {
            LivingUtils.setAttackTarget(monster, others);
        }
    }
}
