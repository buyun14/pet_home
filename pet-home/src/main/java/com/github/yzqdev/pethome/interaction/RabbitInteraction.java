package com.github.yzqdev.pethome.interaction;

import com.github.yzqdev.pethome.server.entity.ModifiedToBeTameable;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 干草块驯服和治疗。兔子指令不拦截原版食物交互。 */
final class RabbitInteraction {
    private RabbitInteraction() {}

    static boolean interact(Player player, Rabbit rabbit, ItemStack stack) {
        if (handleRabbitHayBlock(player, rabbit, stack)) return true;
        boolean vanillaFoodAction = rabbit.isFood(stack)
                && (rabbit.getHealth() < rabbit.getMaxHealth() || rabbit.isBaby()
                    || (rabbit.getAge() == 0 && rabbit.canFallInLove()));
        if (!vanillaFoodAction && TameableUtils.isTamed(rabbit) && TameableUtils.isPetOf(player, rabbit)) {
            ((IComandableMob) rabbit).playerSetCommand(player, rabbit);
        }
        return false;
    }

    private static boolean handleRabbitHayBlock(Player player, Rabbit rabbit, ItemStack stack) {
        if (stack.getItem() == Items.HAY_BLOCK) {
            if (TameableUtils.isTamed(rabbit) && rabbit.getHealth() < rabbit.getMaxHealth()) {
                if (!rabbit.level().isClientSide()) {
                    rabbit.heal(3);
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                }
                return true;
            }
            if (!TameableUtils.isTamed(rabbit)) {
                if (!rabbit.level().isClientSide()) {
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                    rabbit.playSound(SoundEvents.FOX_EAT);
                    if (rabbit.getRandom().nextBoolean()) {
                        for (int i = 0; i < 3; ++i) {
                            double d0 = rabbit.getRandom().nextGaussian() * 0.02D;
                            double d1 = rabbit.getRandom().nextGaussian() * 0.02D;
                            double d2 = rabbit.getRandom().nextGaussian() * 0.02D;
                            ((ServerLevel) rabbit.level()).sendParticles(ParticleTypes.HEART, rabbit.getRandomX(1.0D), rabbit.getRandomY() + 0.5D, rabbit.getRandomZ(1.0D), 3, d0, d1, d2, 0.02F);
                        }
                        ((ModifiedToBeTameable) rabbit).setTame(true);
                        ((ModifiedToBeTameable) rabbit).setTameOwnerUUID(player.getUUID());
                        ((IComandableMob) rabbit).setCommand(1);
                    } else {
                        for (int i = 0; i < 3; ++i) {
                            double d0 = rabbit.getRandom().nextGaussian() * 0.02D;
                            double d1 = rabbit.getRandom().nextGaussian() * 0.02D;
                            double d2 = rabbit.getRandom().nextGaussian() * 0.02D;
                            ((ServerLevel) rabbit.level()).sendParticles(ParticleTypes.SMOKE, rabbit.getRandomX(1.0D), rabbit.getRandomY() + 0.5D, rabbit.getRandomZ(1.0D), 3, d0, d1, d2, 0.02F);
                        }
                    }
                }
                return true;
            }
        }
        return false;
    }
}
