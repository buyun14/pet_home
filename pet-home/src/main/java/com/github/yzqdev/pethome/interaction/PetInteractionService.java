package com.github.yzqdev.pethome.interaction;

import com.github.yzqdev.pethome.PetHomeConfig;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.server.item.Type;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 按捕网、喂食和装备、归属、兔子指令、转化的顺序处理右键。未命中时交还原版。 */
public final class PetInteractionService {
    private PetInteractionService() {}

    public static InteractionResult interact(Player player, InteractionHand hand, Entity target, ItemStack stack) {
        if (handleNetCapture(player, hand, target, stack)) return InteractionResult.SUCCESS;
        if (!(target instanceof LivingEntity living)) return InteractionResult.PASS;
        if (PetEquipment.apply(player, living, stack)) return InteractionResult.SUCCESS;

        // 契约的受让人和野兔的驯服者都可能不是当前主人。
        if (OwnershipItems.handleDeedOfOwnership(player, hand, living, stack)
                || OwnershipItems.handleFreedomBell(player, hand, living, stack)) return InteractionResult.SUCCESS;
        if (living instanceof Rabbit rabbit && PetHomeConfig.tameableRabbit
                && RabbitInteraction.interact(player, rabbit, stack)) return InteractionResult.SUCCESS;
        if (PetConversions.convert(player, hand, living, stack)) {
            return living.level().isClientSide() ? InteractionResult.CONSUME : InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static boolean handleNetCapture(Player player, InteractionHand hand, Entity target, ItemStack itemstack) {
        if (!itemstack.is(PHItemRegistry.NET_ITEM)) {
            return false;
        }
        var netItem = (NetItem) itemstack.getItem();
        if (netItem.getType() != Type.EMPTY) {
            return false;
        }
        if (!target.isAlive() || NetItem.containsEntity(itemstack) || !NetItem.canCatchMob(target)
                || !NetItem.canCaptureBy(player, target)) {
            // 让原版/物品自身继续处理失败情况，避免“事件被吞掉但宠物没被抓”的假成功。
            return false;
        }
        if (!player.level().isClientSide() && !NetItem.captureEntity(player, hand, target, itemstack)) {
            return false;
        }
        return true;
    }
}
