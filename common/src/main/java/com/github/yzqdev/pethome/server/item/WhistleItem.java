package com.github.yzqdev.pethome.server.item;

import com.github.yzqdev.pethome.recall.PetRecallService;
import net.minecraft.world.item.component.SwingAnimation;
import com.github.yzqdev.pethome.lang.LangDefinition;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** 仅集合跟随中的宠物。距离及区块加载规则由服务端独立配置。 */
public class WhistleItem extends Item {

    /** 使用冷却（tick） */
    private static final int COOLDOWN_TICKS = 100;

    public WhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PetRecallService.recallAllPets(serverPlayer);
            level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.NOTE_BLOCK_FLUTE.value(),
                    SoundSource.PLAYERS,
                    0.8F,
                    1.6F);
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
            player.swing(hand, SwingAnimation.DEFAULT, false);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltip, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        builder.accept(Component.translatable(LangDefinition.TOOLTIP_WHISTLE_DESC).withStyle(ChatFormatting.GREEN));
    }
}
