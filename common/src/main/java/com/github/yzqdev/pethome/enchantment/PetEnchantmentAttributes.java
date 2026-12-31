package com.github.yzqdev.pethome.enchantment;

import com.github.yzqdev.pethome.PHConstants;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import javax.annotation.Nullable;

/** 属性标识参与实体存档。保持原 ID 和每级增量，替换时先撤销旧值。 */
final class PetEnchantmentAttributes {
    private PetEnchantmentAttributes() {}

    private static final Identifier HEALTH_BOOST_UUID = Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "health_boost");

    private static final Identifier SPEED_BOOST_UUID = Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "speed_boost");

    private static final Identifier ARMOR_BOOST_UUID = Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "armor_boost");

    private static final Identifier RESISTANCE_BOOST_UUID = Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "resistance_boost");

    private static final Identifier SPEED_BOOST_AQUATIC_LAND_UUID = Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "speed_boost_aqua");

    private static boolean isWaterCreature(LivingEntity enchanted) {
        return enchanted.getType().getCategory() == MobCategory.WATER_CREATURE || enchanted.getType().getCategory() == MobCategory.UNDERGROUND_WATER_CREATURE || enchanted.getType().getCategory() == MobCategory.WATER_AMBIENT;
    }

    static void apply(LivingEntity pet, PetEnchantCache levels, boolean hadCurse) {
        int health = levels.level(PHEnchantments.HEALTH_BOOST);
        int speed = levels.level(PHEnchantments.SPEEDSTER);
        int tough = levels.level(PHEnchantments.TOUGH);
        boolean amphibious = levels.has(PHEnchantments.AMPHIBIOUS) && !pet.isInWater() && isWaterCreature(pet);
        boolean curse = levels.has(PHEnchantments.IMMATURITY_CURSE);
        if ((curse || hadCurse) && pet instanceof AgeableMob ageable) {
            ageable.setBaby(curse);
            pet.refreshDimensions();
        }
        var armor = pet.getAttribute(Attributes.ARMOR);
        var resistance = pet.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (armor != null && resistance != null) {
            replace(armor, ARMOR_BOOST_UUID, tough * 3);
            replace(resistance, RESISTANCE_BOOST_UUID, tough * 3);
        }
        replace(pet.getAttribute(Attributes.MAX_HEALTH), HEALTH_BOOST_UUID, health * 10);
        var movement = pet.getAttribute(Attributes.MOVEMENT_SPEED);
        replace(movement, SPEED_BOOST_UUID, speed * 0.075F);
        replace(movement, SPEED_BOOST_AQUATIC_LAND_UUID, amphibious ? 0.13F : 0);
    }

    private static void replace(@Nullable AttributeInstance attribute, Identifier id, double amount) {
        if (attribute == null) return;
        attribute.removeModifier(id);
        if (amount > 0) {
            attribute.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
