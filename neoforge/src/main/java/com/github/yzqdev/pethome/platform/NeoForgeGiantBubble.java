package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.server.entity.GiantBubbleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** NeoForge 的骑乘姿势钩子。 */
public final class NeoForgeGiantBubble extends GiantBubbleEntity {
    public NeoForgeGiantBubble(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }
}
