package com.github.yzqdev.pethome.enchantment;

import com.github.yzqdev.pethome.platform.PlatformPetData;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.util.PetDataSync;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/** 统一读取附魔快照、替换附魔列表和应用属性。没有附魔键时不分配附件。 */
public final class PetEnchantmentService {
    private static final PlatformPetData DATA = PlatformServices.get().data();
    private PetEnchantmentService() {}

    public static PetEnchantCache lookup(LivingEntity entity) {
        CompoundTag live = DATA.existing(entity);
        if (live == null || !live.contains(TameableUtils.ENCHANTMENT_TAG)) return PetEnchantCache.EMPTY;
        PetEnchantCache cache = DATA.enchantCache(entity);
        cache.refresh(live);
        return cache;
    }

    public static boolean hasEnchant(LivingEntity entity, ResourceKey<Enchantment> key) {
        return lookup(entity).has(key);
    }

    public static boolean hasAnyEnchant(LivingEntity entity) {
        return !lookup(entity).levels().isEmpty();
    }

    public static int getEnchantLevel(LivingEntity entity, ResourceKey<Enchantment> key) {
        return lookup(entity).level(key);
    }

    @Nullable
    public static Map<Identifier, Integer> getEnchants(LivingEntity entity) {
        var cache = lookup(entity);
        return cache == PetEnchantCache.EMPTY ? null : cache.levels();
    }

    public static void clearEnchants(LivingEntity entity) {
        setEnchantmentTag(entity, new ListTag());
    }

    private static void setEnchantmentTag(LivingEntity pet, ListTag enchants) {
        boolean hadCurse = lookup(pet).levels().containsKey(PHEnchantments.IMMATURITY_CURSE.identifier());
        PetDataSync.replaceEnchantments(pet, enchants);
        PetEnchantmentAttributes.apply(pet, lookup(pet), hadCurse);
    }

    /** 把 {@link ItemEnchantments}（附魔书内容）整表写入宠物附魔列表——覆盖旧列表而非追加（对齐 DI 原版附魔书行为）。 */
    public static void addEnchant(LivingEntity entity, ItemEnchantments itemEnchantments) {
        ListTag listTag = new ListTag();

        for (var entry : itemEnchantments.entrySet()) {
            var en = entry.getKey().unwrapKey().orElseThrow().identifier();
            var compound = storeEnchantment(en, entry.getIntValue());
            listTag.add(compound);
        }
        setEnchantmentTag(entity, listTag);

    }

    /** 构造附魔列表的单个条目 tag：{@code id} 存 {@link Identifier} 字符串、{@code lvl} 存 short（三侧同格式）。 */
    public static CompoundTag storeEnchantment(@Nullable Identifier pId, int pLevel) {
        CompoundTag compoundtag = new CompoundTag();
        compoundtag.putString("id", String.valueOf(pId));
        compoundtag.putShort("lvl", (short) pLevel);
        return compoundtag;
    }

    /**
     * 组装宠物附魔列表的展示行（标题 + 每条「附魔名 等级」，诅咒显示红色）。
     * 语言键为 {@code enchantment.<namespace>.<path>} + {@code enchantment.level.<n>}，Jade tooltip 与宠物信息面板共用。
     */
    public static List<Component> getEnchantDescriptions(LivingEntity entity) {
        List<Component> list = new ArrayList<>();
        list.add(Component.literal("   ").append(Component.translatable("message.pet_home.enchantments").withStyle(ChatFormatting.GOLD)));
        Map<Identifier, Integer> map = getEnchants(entity);
        if (map != null) {
            for (Map.Entry<Identifier, Integer> entry : map.entrySet()) {

                boolean isCurse = entry.getKey().getPath().contains("curse");
                list.add(Component.translatable("enchantment." + entry.getKey().getNamespace() + "." + entry.getKey().getPath()).append(Component.literal(" ")).append(Component.translatable("enchantment.level." + entry.getValue())).withStyle(isCurse ? ChatFormatting.RED : ChatFormatting.AQUA));

            }
        }
        return list;
    }
}
