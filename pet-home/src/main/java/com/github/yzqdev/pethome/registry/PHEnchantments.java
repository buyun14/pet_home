package com.github.yzqdev.pethome.registry;

import com.github.yzqdev.pethome.PetHomeMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/** 宠物附魔注册键，供运行时和数据生成共用。 */
public class PHEnchantments {
    public static final ResourceKey<Enchantment> AMPHIBIOUS = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "amphibious"));
    public static final ResourceKey<Enchantment> BLIGHT_CURSE = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "blight_curse"));
    public static final ResourceKey<Enchantment> BUBBLING = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "bubbling"));
    public static final ResourceKey<Enchantment> CHAIN_LIGHTNING = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "chain_lightning"));
    public static final ResourceKey<Enchantment> HEALTH_BOOST = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "health_boost"));
    public static final ResourceKey<Enchantment> IMMUNITY_FRAME = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "immunity_frame"));
    public static final ResourceKey<Enchantment> FIREPROOF = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "fireproof"));
    public static final ResourceKey<Enchantment> DEFLECTION = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "deflection"));
    public static final ResourceKey<Enchantment> SonicBoom = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "sonic_boom"));
    public static final ResourceKey<Enchantment> SPEEDSTER = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "speedster"));
    public static final ResourceKey<Enchantment> XP_Transfer = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "xp_transfer"));
    public static final ResourceKey<Enchantment> HEALING_AURA = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "healing_aura"));
    public static final ResourceKey<Enchantment> HEALTH_SIPHON = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "health_siphon"));
    public static final ResourceKey<Enchantment> REJUVENATION = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "rejuvenation"));
    public static final ResourceKey<Enchantment> VAMPIRE = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "vampire"));
    public static final ResourceKey<Enchantment> LINKED_INVENTORY = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "linked_inventory"));
    public static final ResourceKey<Enchantment> PSYCHIC_WALL = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "psychic_wall"));
    public static final ResourceKey<Enchantment> SHEPHERD = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "herding"));
    public static final ResourceKey<Enchantment> MAGNETIC = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "magnetic"));
    public static final ResourceKey<Enchantment> INFAMY_CURSE = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "infamy_curse"));
    public static final ResourceKey<Enchantment> GLUTTONOUS = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "gluttonous"));
    public static final ResourceKey<Enchantment> INTIMIDATION = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "intimidation"));
    public static final ResourceKey<Enchantment> ORE_SCENTING = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "ore_scenting"));
    public static final ResourceKey<Enchantment> POISON_RESISTANCE = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "poison_resistance"));
    public static final ResourceKey<Enchantment> FROST_FANG = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "frost_fang"));
    public static final ResourceKey<Enchantment> WARPING_BITE = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "warping_bite"));
    public static final ResourceKey<Enchantment> SHADOW_HANDS = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "shadow_hands"));
    public static final ResourceKey<Enchantment> TETHERED_TELEPORT = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "tethered_teleport"));
    public static final ResourceKey<Enchantment> IMMATURITY_CURSE = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "immaturity_curse"));
    public static final ResourceKey<Enchantment> BLAZING_PROTECTION = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "blazing_protection"));
    public static final ResourceKey<Enchantment> TOTAL_RECALL = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "total_recall"));
    public static final ResourceKey<Enchantment> DEFUSAL = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "defusal"));
    public static final ResourceKey<Enchantment> VOID_CLOUD = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "void_cloud"));
    public static final ResourceKey<Enchantment> INSIGHT = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "insight"));
    public static final ResourceKey<Enchantment> CHAOS = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "chaos"));
    public static final ResourceKey<Enchantment> SHARE = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "share"));
    public static final ResourceKey<Enchantment> NIGHT_VISION = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "night_vision"));
    public static final ResourceKey<Enchantment> PARALYSIS = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "paralysis"));
    public static final ResourceKey<Enchantment> TOUGH = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "tough"));
    public static final ResourceKey<Enchantment> VIOLENT = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "violent"));
    // 以下 3 个自 1.20 反向移植（charisma/muffled/disc_jockey）
    public static final ResourceKey<Enchantment> CHARISMA = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "charisma"));
    public static final ResourceKey<Enchantment> DISC_JOCKEY = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "disc_jockey"));
    public static final ResourceKey<Enchantment> MUFFLED = ResourceKey.create(Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "muffled"));
}
