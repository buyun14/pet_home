package com.github.yzqdev.pethome.enchantment;

import com.github.yzqdev.pethome.enchantment.tick.PetTickPlan;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** 每实体的运行时缓存，不保存或同步。仅在附魔列表变化时解析，保留未知 ID 和旧版重复键的最后一级。 */
public final class PetEnchantCache {
    static final PetEnchantCache EMPTY = new PetEnchantCache();

    private PetTickPlan ticks;
    private CompoundTag source;
    private ListTag enchantments;
    private Map<Identifier, Integer> levels = Map.of();

    void refresh(CompoundTag live) {
        if (live == source) return;
        ListTag next = live.getListOrEmpty(TameableUtils.ENCHANTMENT_TAG);
        source = live;
        // 计时器和目标变化也会替换整个附件。列表内容没变时不重新解析 ID。
        if (next.equals(enchantments)) {
            enchantments = next;
            return;
        }
        enchantments = next;
        Map<Identifier, Integer> parsed = new HashMap<>();
        for (int i = 0; i < next.size(); i++) {
            CompoundTag tag = next.getCompoundOrEmpty(i);
            String id = tag.getStringOr("id", "");
            if (id.isEmpty()) continue;
            Identifier key = Identifier.tryParse(id);
            if (key != null) parsed.put(key, tag.getIntOr("lvl", 0));
        }
        levels = Collections.unmodifiableMap(parsed);
        ticks = null;
    }

    public void tick(Mob pet) {
        if (levels.isEmpty()) return;
        if (ticks == null) ticks = PetTickPlan.compile(this);
        ticks.tick(pet);
    }

    public int level(ResourceKey<Enchantment> key) {
        return levels.getOrDefault(key.identifier(), 0);
    }

    public boolean has(ResourceKey<Enchantment> key) {
        return level(key) > 0;
    }

    Map<Identifier, Integer> levels() {
        return levels;
    }
}
