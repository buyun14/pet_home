package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.enchantment.tick.TetheredTeleport;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class PlayerTeleportMixin {
    // 换维度后的事件取不到传送前的位置，也不覆盖同维度的传送。
    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("HEAD"))
    private void pet_home$follow(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (!player.isRemoved()) {
            TetheredTeleport.teleportNearbyPets(player, player.position(), transition.position(),
                    player.level(), transition.newLevel());
        }
    }
}
