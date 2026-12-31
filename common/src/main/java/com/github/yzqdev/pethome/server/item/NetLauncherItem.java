package com.github.yzqdev.pethome.server.item;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.server.entity.NetEntity;
import java.util.function.Consumer;
import javax.annotation.Nonnull;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * 捕网发射器：蓄力发射 {@link NetEntity} 投射物。潜行右键切换抓捕/发射模式
 * （{@code RELEASE_MODE} 组件）：抓捕模式发空网抓怪，发射模式从背包找有实体的网发射（消耗该网）。
 */
public class NetLauncherItem extends Item {

    public NetLauncherItem(Properties properties) {
        super(properties);

    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltip, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        builder.accept(Component.translatable(LangDefinition.net_launcher_tip).withStyle(ChatFormatting.GREEN));
        builder.accept(Component.translatable(LangDefinition.net_launcher_default_only_tamable).withStyle(ChatFormatting.GRAY));

    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof Player player)) return false;
        int charge = getUseDuration(stack, player) - timeLeft;
        float speed = getNetVelocity(charge);
        if (charge < 0 || speed < 0.1F) return false;
        if (level.isClientSide()) return true;

        boolean capture = isCaptureMode(stack);
        ItemStack ammo = capture ? findEmptyNet(player) : findNet(player);
        if (!(ammo.getItem() instanceof NetItem net)) {
            player.sendSystemMessage(Component.translatable(capture
                    ? LangDefinition.no_empty_net_text : LangDefinition.no_net_entity_text));
            return false;
        }

        NetEntity projectile = net.createNet(level, player, ammo);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, speed * 3, 0);
        if (!level.addFreshEntity(projectile)) return false;
        ammo.shrink(1);
        stack.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1, 1);
        return true;
    }

    @Override
    public @NotNull ItemStack getDefaultInstance() {
        var stack = new ItemStack(this);
        stack.set(PlatformServices.get().registry().releaseMode(), false);
        return stack;
    }

    /**
     * Gets the velocity of the net entity from the launcher's charge
     */
    public static float getNetVelocity(int charge) {
        float f = (float) charge / 20;
        f = (f * f + f * 2) / 3;
        f = Math.min(f, 1.5f);
        return f;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    /**
     * Called when the equipped item is right clicked.
     */
    @Override
    @Nonnull
    public InteractionResult use(Level worldIn, Player player, @Nonnull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isCrouching()) {
            if (!worldIn.isClientSide()) {
                boolean release = isCaptureMode(stack);
                stack.set(PlatformServices.get().registry().releaseMode(), release);
                player.sendSystemMessage(release ? RELEASE : CAPTURE);
            }
        } else {
            player.startUsingItem(hand);
        }
        return InteractionResult.SUCCESS;
    }

    public static final Component CAPTURE = Component.translatable(LangDefinition.capturing_text).withStyle(ChatFormatting.GREEN);
    public static final Component RELEASE = Component.translatable(LangDefinition.release_text).withStyle(ChatFormatting.RED);

    @Override
    @Nonnull
    public Component getName(@Nonnull ItemStack stack) {
        // 26.1：super.getName 返回的是栈上 ITEM_NAME 组件的同一实例，必须先 copy 再拼，否则逐帧污染
        MutableComponent base = (MutableComponent) super.getName(stack).copy();
        return base.append(" (").append(isCaptureMode(stack) ? CAPTURE : RELEASE).append(")");
    }

    // 辅助方法
    /** 当前是否为抓捕模式：无 {@code RELEASE_MODE} 组件或值为 false 时视为抓捕（默认模式）。 */
    public static boolean isCaptureMode(ItemStack stack) {

        return !stack.getOrDefault(PlatformServices.get().registry().releaseMode(), false);
    }

    /** 释放模式找"有实体的网"：副手→主手→遍历背包，找不到返回 EMPTY（releaseUsing 会提示失败）。 */
    protected ItemStack findNet(Player player) {
        return findNet(player, true);
    }

    /** 抓捕模式找空网：发射器不再凭空生成弹药，必须消耗背包中的空网。 */
    protected ItemStack findEmptyNet(Player player) {
        return findNet(player, false);
    }

    private ItemStack findNet(Player player, boolean filled) {
        ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (filled ? isFilledNet(offhand) : isEmptyNet(offhand)) {
            return offhand;
        }
        ItemStack mainhand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (filled ? isFilledNet(mainhand) : isEmptyNet(mainhand)) {
            return mainhand;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            ItemStack itemstack = player.getInventory().getItem(i);
            if (filled ? isFilledNet(itemstack) : isEmptyNet(itemstack)) {
                return itemstack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isEmptyNet(ItemStack stack) {
        return stack.getItem() instanceof NetItem && !NetItem.containsEntity(stack);
    }

    public static boolean isFilledNet(ItemStack stack) {
        return stack.getItem() instanceof NetItem && NetItem.containsEntity(stack);
    }

}
