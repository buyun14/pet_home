package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.server.item.Type;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** 只在捕网物品的更新回调中执行保护，无需扫描世界中的掉落物。 */
public final class NeoForgeNetItem extends NetItem {
    public NeoForgeNetItem(Type type, Properties properties) {
        super(type, properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        protectDroppedNet(stack, entity);
        return super.onEntityItemUpdate(stack, entity);
    }
}
