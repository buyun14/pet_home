package com.github.yzqdev.pethome.mixin;

import com.github.yzqdev.pethome.PetHomeConfig;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.server.item.NetItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
abstract class DroppedItemMixin {
    @Shadow private int age;

    // Fabric 无物品更新钩子，非捕网直接跳过。
    @Inject(method = "tick", at = @At("HEAD"))
    private void pet_home$protectNet(CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        ItemStack stack = item.getItem();
        if (stack.getItem() instanceof NetItem) NetItem.protectDroppedNet(stack, item);
    }

    // 第二个 discard 是原版到期分支。仅在苹果转化成功且还有剩余时续期。
    @Inject(method = "tick", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V"), cancellable = true)
    private void pet_home$expireApple(CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        ItemStack stack = item.getItem();
        if (!PetHomeConfig.rottenApple || !stack.is(Items.APPLE)
                || item.getRandom().nextFloat() >= 0.1F * stack.getCount()) return;
        stack.shrink(1);
        item.level().addFreshEntity(new ItemEntity(item.level(), item.getX(), item.getY(), item.getZ(),
                new ItemStack(PHItemRegistry.ROTTEN_APPLE)));
        if (!stack.isEmpty()) {
            age -= 10;
            ci.cancel();
        }
    }
}
