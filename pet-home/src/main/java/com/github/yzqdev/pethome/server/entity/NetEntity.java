package com.github.yzqdev.pethome.server.entity;

import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.registry.PHEntityRegistry;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import javax.annotation.Nonnull;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class NetEntity extends ThrowableItemProjectile {

    public NetEntity(EntityType<? extends ThrowableItemProjectile> entityType, Level world) {
        super(entityType, world);
    }

    public NetEntity(double x, double y, double z, Level world, ItemStack newStack) {
        super(PHEntityRegistry.NET_ENTITY.get(), x, y, z, world, newStack);
    }

    @Override
    protected Item getDefaultItem() {
        return PHItemRegistry.NET_ITEM.get();
    }

    @Override
    protected void onHit(@Nonnull HitResult result) {
        if (level().isClientSide() || !isAlive() || result.getType() == HitResult.Type.MISS) return;

        ItemStack net = getItem();
        boolean delivered;
        if (NetItem.containsEntity(net)) {
            BlockPos pos = result instanceof EntityHitResult hit
                    ? hit.getEntity().blockPosition() : ((BlockHitResult) result).getBlockPos();
            delivered = NetItem.releaseAt(net, level(), pos);
        } else {
            delivered = result instanceof EntityHitResult hit && capture(hit.getEntity());
        }
        // 生成失败时保留投射物，避免掉落物也被取消后丢失宠物。
        if (delivered || level().addFreshEntity(createDroppedItemAtEntity(this, net.copy()))) {
            discard();
        }
    }

    private boolean capture(Entity target) {
        if (!(getOwner() instanceof Player player)) return false;
        ItemStack filled = NetItem.prepareCapture(player, target);
        if (filled.isEmpty()) return false;
        ItemEntity drop = createDroppedItemAtEntity(target, filled);
        if (!level().addFreshEntity(drop)) return false;
        if (target instanceof LivingEntity pet) {
            PetLifecycleService.onPetCapturedByNet(pet, drop);
        }
        target.discard();
        return true;
    }

    protected ItemEntity createDroppedItemAtEntity(Entity entity, ItemStack stack) {
        return new ItemEntity(level(), entity.getX(), entity.getY(), entity.getZ(), stack);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        // 新存档只用父类同步和保存的 Item，兼容旧版独立的 itemNbt。
        input.read("itemNbt", ItemStack.CODEC).ifPresent(this::setItem);
    }
}
