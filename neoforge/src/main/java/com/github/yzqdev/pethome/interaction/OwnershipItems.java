package com.github.yzqdev.pethome.interaction;

import com.github.yzqdev.pethome.PHModLogger;
import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.registry.PHDataComponents;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.server.item.DeedOfOwnershipItem;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 契约按实体 UUID 绑定和转让。自由之铃只接受同一主人在十秒内对同一实体的再次确认。 */
public final class OwnershipItems {
    private OwnershipItems() {}

    /** 放生二次确认的待确认条目：宠物 UUID + 过期时间（Util.getMillis）；超时未确认自动失效 */
    private record PendingRelease(UUID petId, long expireAt) {}

    /** 自由之铃放生确认的存活窗口（毫秒） */
    private static final long RELEASE_CONFIRM_WINDOW_MS = 10_000L;

    /** 每个玩家的待确认放生（玩家 UUID → 待确认宠物），10s 内对同一宠物再次使用自由之铃才真正放生 */
    private static final Map<UUID, PendingRelease> PENDING_RELEASES = new HashMap<>();

    public static void clearPendingReleases() {
        PENDING_RELEASES.clear();
    }

    static boolean handleDeedOfOwnership(Player player, InteractionHand hand, LivingEntity target, ItemStack itemstack) {
        if (!itemstack.is(PHItemRegistry.DEED_OF_OWNERSHIP.get()) || !TameableUtils.isTamed(target)) {
            return false;
        }

        // 1. 未绑定 + 自家宠物 → 绑定
        UUID boundPetId = DeedOfOwnershipItem.getBoundPetId(itemstack);
        if (boundPetId == null) {
            if (!TameableUtils.isPetOf(player, target)) {
                return false;
            }
            if (!player.level().isClientSide()) {
                DeedOfOwnershipItem.bind(itemstack, target.getUUID(), target.getName().getString());
                player.sendOverlayMessage(Component.translatable(LangDefinition.MESSAGE_DEED_BOUND, target.getName()));
            }
            player.swing(hand, SwingAnimation.DEFAULT, false);
            return true;
        }

        // 2. 已绑定 + 同一宠物 → 转让所有权给当前持有人
        if (!boundPetId.equals(target.getUUID())) {
            return false;
        }
        if (!player.level().isClientSide()) {
            player.getCooldowns().addCooldown(itemstack, 5);
            Entity previousOwner = TameableUtils.getOwnerOf(target);
            PetLifecycleService.transfer(target, player.getUUID());
            player.sendOverlayMessage(Component.translatable(LangDefinition.MESSAGE_SET_OWNER, player.getName(), target.getName()));
            if (previousOwner instanceof Player previousOwnerPlayer
                    && !previousOwnerPlayer.getUUID().equals(player.getUUID())) {
                previousOwnerPlayer.sendOverlayMessage(Component.translatable(LangDefinition.MESSAGE_SET_OWNER, player.getName(), target.getName()));
            }
            itemstack.remove(PHDataComponents.BOUND_PET);
            if (!player.isCreative()) {
                itemstack.shrink(1);
            }
        }
        player.swing(hand, SwingAnimation.DEFAULT, false);
        return true;
    }

    static boolean handleFreedomBell(Player player, InteractionHand hand, LivingEntity target, ItemStack itemstack) {
        if (!itemstack.is(PHItemRegistry.FREEDOM_BELL.get()) || !TameableUtils.isTamed(target)) {
            return false;
        }
        if (!TameableUtils.isPetOf(player, target)) {
            return false;
        }
        if (player.level().isClientSide()) {
            return true;
        }
        UUID petId = target.getUUID();
        PendingRelease pending = PENDING_RELEASES.get(player.getUUID());
        if (pending != null && pending.petId().equals(petId) && Util.getMillis() < pending.expireAt()) {
            PENDING_RELEASES.remove(player.getUUID());
            PHModLogger.debugLog("FreedomBell release player={} pet={}", player.getName().getString(), petId);
            releasePet(player, hand, target, itemstack);
        } else {
            PENDING_RELEASES.put(player.getUUID(), new PendingRelease(petId, Util.getMillis() + RELEASE_CONFIRM_WINDOW_MS));
            PHModLogger.debugLog("FreedomBell pending player={} pet={}", player.getName().getString(), petId);
            player.sendOverlayMessage(Component.translatable(LangDefinition.MESSAGE_RELEASE_CONFIRM, target.getName()));
        }
        return true;
    }

    private static void releasePet(Player player, InteractionHand hand, LivingEntity pet, ItemStack itemstack) {
        if (!PetLifecycleService.release(player, pet)) return;
        player.sendOverlayMessage(Component.translatable(LangDefinition.MESSAGE_RELEASED, pet.getName()));
        if (!player.isCreative()) {
            itemstack.shrink(1);
        }
        player.swing(hand, SwingAnimation.DEFAULT, false);
    }
}
