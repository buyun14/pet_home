package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 注入 {@code Player}：@Redirect 横扫攻击里的 {@code isAlliedTo} 判定（26.1 从 attack 移入 doSweepAttack）——
 * 横扫不再波及自家宠物。
 */
@Mixin(Player.class)
public class PlayerMixin {

    @Redirect(
            // Fabric 使用原版四参版本，NeoForge 在另一个五参重载里处理横扫。
            method = "doSweepAttack(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;F)V",
            remap = true,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z"
            )
    )
    private boolean di_onSweepAttack_isAlliedTo(Player player, Entity entity) {
        return TameableUtils.isPetOf(player, entity) || player.isAlliedTo(entity);
    }
}
