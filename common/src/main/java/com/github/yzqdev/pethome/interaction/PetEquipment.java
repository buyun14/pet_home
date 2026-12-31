package com.github.yzqdev.pethome.interaction;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.PHConstants;
import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.server.misc.CollarTickTracker;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Map;

/** 仅主人可使用的喂食、附魔书与项圈。 */
final class PetEquipment {
    private PetEquipment() {}

    static boolean apply(Player player, LivingEntity pet, ItemStack stack) {
        if (!stack.has(DataComponents.FOOD) && !stack.is(Items.ENCHANTED_BOOK)
                && !stack.is(PlatformServices.get().registry().collarTag())) return false;
        if (!TameableUtils.isPetOf(player, pet)) return false;
        return handleGluttonousFeeding(player, pet, stack)
                || handleEnchantedBook(player, pet, stack)
                || handleCollarTag(player, pet, stack);
    }

    private static boolean handleGluttonousFeeding(Player player, LivingEntity living, ItemStack itemstack) {
        if (itemstack.has(DataComponents.FOOD) && TameableUtils.hasEnchant(living, PHEnchantments.GLUTTONOUS)) {
            // 26.1: 食物属性改由 DataComponents.FOOD 组件提供
            var foodProperty = itemstack.get(DataComponents.FOOD);
            if (foodProperty != null && living.getHealth() < living.getMaxHealth()) {
                if (!living.level().isClientSide()) {
                    living.heal((float) Math.floor(foodProperty.nutrition() * 1.5F));
                    if (!player.isCreative()) {
                        itemstack.shrink(1);
                    }
                    living.playSound(living.getRandom().nextBoolean() ? SoundEvents.PLAYER_BURP : SoundEvents.GENERIC_EAT.value(), 1F, living.getVoicePitch());
                }
                return true;
            }
        }
        return false;
    }

    private static boolean handleEnchantedBook(Player player, LivingEntity living, ItemStack itemstack) {
        if (!itemstack.is(Items.ENCHANTED_BOOK)) {
            return false;
        }
        ItemEnchantments stored = itemstack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        // 兼容旧物品直接写在 ENCHANTMENTS 上的附魔。
        if (stored.isEmpty()) stored = itemstack.getEnchantments();
        ItemEnchantments.Mutable petEnchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        int petEnchantCount = 0;
        for (Holder<Enchantment> holder : stored.keySet()) {
            boolean isPetEnchant = holder.unwrapKey()
                    .map(ResourceKey::identifier)
                    .map(id -> id.getNamespace().equals(PHConstants.MOD_ID))
                    .orElse(false);
            if (isPetEnchant) {
                petEnchants.set(holder, stored.getLevel(holder));
                petEnchantCount++;
            }
        }
        if (petEnchantCount == 0) {
            return false;
        }
        if (!player.level().isClientSide() && living.isAlive()) {
            PetEnchantmentService.addEnchant(living, petEnchants.toImmutable());
            living.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.0F);
            if (!player.isCreative()) {
                itemstack.shrink(1);
            }
        }
        return true;
    }

    private static boolean handleCollarTag(Player player, LivingEntity living, ItemStack itemstack) {
        if (itemstack.is(PlatformServices.get().registry().collarTag())) {
            if (!player.level().isClientSide() && living.isAlive()) {
                var itemEnchantments = itemstack.getEnchantments();
                Map<Identifier, Integer> entityEnchantments = TameableUtils.getEnchants(living);

                if (itemstack.has(DataComponents.CUSTOM_NAME)) {
                    living.setCustomName(itemstack.getHoverName());
                }
                if (!player.isCreative()) {
                    itemstack.shrink(1);
                }

                if (TameableUtils.hasCollar(living)) {
                    ItemStack collarFrom = new ItemStack(PlatformServices.get().registry().collarTag());
                    if (entityEnchantments != null) {
                        // 26.1: RegistryAccess#registry 改名 lookup，Registry#get 改名 getValue
                        var reg = living.level().registryAccess().lookup(Registries.ENCHANTMENT);
                        reg.ifPresent(r -> {
                            for (Map.Entry<Identifier, Integer> entry : entityEnchantments.entrySet()) {
                                var oneEnchant = r.getValue(entry.getKey());
                                if (oneEnchant != null) {
                                    collarFrom.enchant(r.wrapAsHolder(oneEnchant), entry.getValue());
                                }
                            }
                        });
                    }

                    if (living.level() instanceof ServerLevel serverLevel) {
                        living.spawnAtLocation(serverLevel, collarFrom);
                    }
                }

                CollarTickTracker.block(living);
                living.playSound(PlatformServices.get().registry().collarTagSound(), 1, 1);
                // 整表替换包含空项圈。一次写入避免短暂清除属性、重复同步附件。
                PetEnchantmentService.addEnchant(living, itemEnchantments);
            }
            return true;
        }
        return false;
    }
}
