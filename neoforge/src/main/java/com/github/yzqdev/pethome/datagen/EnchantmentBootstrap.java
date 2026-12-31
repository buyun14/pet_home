package com.github.yzqdev.pethome.datagen;

import com.github.yzqdev.pethome.registry.PHEnchantments;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Arrays;

import static com.github.yzqdev.pethome.registry.PHEnchantments.*;

public final class EnchantmentBootstrap {
    public static void bootstrap(BootstrapContext<Enchantment> context) {
        var enchantments = context.lookup(Registries.ENCHANTMENT);
        var items = context.lookup(Registries.ITEM);
        register(context, CHAIN_LIGHTNING, Enchantment.enchantment(Enchantment.definition(
                        items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                        5,
                        2,
                        Enchantment.dynamicCost(8, 7),
                        Enchantment.dynamicCost(25, 7),
                        2))
                .exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.FROST_FANG), enchantments.getOrThrow(PHEnchantments.BUBBLING), enchantments.getOrThrow(PHEnchantments.MAGNETIC), enchantments.getOrThrow(PHEnchantments.SHADOW_HANDS)))
        );
        register(context, TOTAL_RECALL, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(8, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, REJUVENATION, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(8, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, HEALING_AURA, HEALTH_SIPHON, XP_Transfer))
        );
        register(context, DEFUSAL, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(8, 7),
                Enchantment.dynamicCost(14, 7),
                2)).exclusiveWith(checkCompatible(enchantments, DEFLECTION))
        );
        register(context, WARPING_BITE, Enchantment.enchantment(Enchantment.definition(
                        items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                        5,
                        1,
                        Enchantment.dynamicCost(7, 7),
                        Enchantment.dynamicCost(25, 7),
                        2))
                .exclusiveWith(checkCompatible(enchantments, FROST_FANG, BUBBLING))
        );
        register(context, IMMUNITY_FRAME, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.DEFLECTION), enchantments.getOrThrow(PHEnchantments.BLAZING_PROTECTION)))
        );
        register(context, HEALTH_BOOST, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.HEALTH_SIPHON)))
        );
        register(context, FIREPROOF, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.POISON_RESISTANCE), enchantments.getOrThrow(PHEnchantments.FROST_FANG), enchantments.getOrThrow(PHEnchantments.AMPHIBIOUS)))
        );
        register(context, DEFLECTION, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.IMMUNITY_FRAME), enchantments.getOrThrow(PHEnchantments.DEFUSAL), enchantments.getOrThrow(PHEnchantments.PSYCHIC_WALL), enchantments.getOrThrow(PHEnchantments.BLAZING_PROTECTION)))
        );
        register(context, AMPHIBIOUS, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(6, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.FIREPROOF), enchantments.getOrThrow(PHEnchantments.BLAZING_PROTECTION)))
        );
        register(context, SPEEDSTER, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, XP_Transfer, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(3, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, REJUVENATION))
        );
        register(context, HEALING_AURA, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                2,
                Enchantment.dynamicCost(12, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, VAMPIRE, HEALTH_SIPHON, REJUVENATION))
        );
        register(context, HEALTH_SIPHON, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(12, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.HEALTH_BOOST), enchantments.getOrThrow(PHEnchantments.VAMPIRE), enchantments.getOrThrow(PHEnchantments.GLUTTONOUS), enchantments.getOrThrow(PHEnchantments.HEALING_AURA), enchantments.getOrThrow(PHEnchantments.SHARE)))
        );
        register(context, VAMPIRE, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                2,
                Enchantment.dynamicCost(10, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, MAGNETIC, HEALTH_SIPHON, GLUTTONOUS, HEALING_AURA))
        );
        register(context, BUBBLING, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                2,
                Enchantment.dynamicCost(10, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.CHAIN_LIGHTNING), enchantments.getOrThrow(PHEnchantments.FROST_FANG), enchantments.getOrThrow(PHEnchantments.SHADOW_HANDS), enchantments.getOrThrow(PHEnchantments.WARPING_BITE)))
        );
        register(context, LINKED_INVENTORY, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, PSYCHIC_WALL, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(9, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, MAGNETIC, DEFLECTION, SHEPHERD))
        );
        register(context, SHEPHERD, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                2,
                Enchantment.dynamicCost(5, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.MAGNETIC), enchantments.getOrThrow(PHEnchantments.ORE_SCENTING), enchantments.getOrThrow(PHEnchantments.PSYCHIC_WALL), enchantments.getOrThrow(PHEnchantments.BLIGHT_CURSE)))
        );
        register(context, MAGNETIC, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(11, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.CHAIN_LIGHTNING), enchantments.getOrThrow(PHEnchantments.SHEPHERD), enchantments.getOrThrow(PHEnchantments.VAMPIRE), enchantments.getOrThrow(PHEnchantments.SHADOW_HANDS), enchantments.getOrThrow(PHEnchantments.PSYCHIC_WALL), enchantments.getOrThrow(PHEnchantments.INTIMIDATION)))
        );
        register(context, INFAMY_CURSE, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(11, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, GLUTTONOUS, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, VAMPIRE, HEALTH_SIPHON))
        );
        register(context, INTIMIDATION, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                2,
                Enchantment.dynamicCost(8, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, MAGNETIC, WARPING_BITE))
        );
        register(context, ORE_SCENTING, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(9, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, SHEPHERD))
        );
        register(context, POISON_RESISTANCE, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(8, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.FIREPROOF)))
        );
        register(context, SHADOW_HANDS, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                4,
                Enchantment.dynamicCost(8, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, CHAIN_LIGHTNING, MAGNETIC, BUBBLING, BLAZING_PROTECTION))
        );
        register(context, FROST_FANG, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(7, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.CHAIN_LIGHTNING), enchantments.getOrThrow(PHEnchantments.FIREPROOF), enchantments.getOrThrow(PHEnchantments.WARPING_BITE), enchantments.getOrThrow(PHEnchantments.BLAZING_PROTECTION)))
        );
        register(context, TETHERED_TELEPORT, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, SonicBoom, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, MAGNETIC, WARPING_BITE))
        );
        register(context, IMMATURITY_CURSE, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, BLAZING_PROTECTION, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, IMMUNITY_FRAME, DEFLECTION, AMPHIBIOUS, FROST_FANG, SHADOW_HANDS))
        );
        register(context, BLIGHT_CURSE, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, SHEPHERD))

        );
        register(context, VOID_CLOUD, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))

        );
        register(context, INSIGHT, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))

        );
        register(context, CHAOS, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, PARALYSIS))

        );
        register(context, SHARE, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))
                .exclusiveWith(HolderSet.direct(enchantments.getOrThrow(PHEnchantments.HEALTH_SIPHON)))
        );
        register(context, NIGHT_VISION, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, PARALYSIS, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                3,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2)).exclusiveWith(checkCompatible(enchantments, CHAOS))
        );
        register(context, TOUGH, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                4,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        register(context, VIOLENT, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                5,
                1,
                Enchantment.dynamicCost(4, 7),
                Enchantment.dynamicCost(25, 7),
                2))
        );
        // 以下 3 个自 1.20 反向移植；参数对齐 1.20 的 rarity/级数/minXP（CHARISMA 3 级 minXP7、DISC_JOCKEY 1 级 minXP6、MUFFLED 1 级 minXP5）
        register(context, CHARISMA, Enchantment.enchantment(Enchantment.definition(
                        items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                        5,
                        3,
                        Enchantment.dynamicCost(7, 7),
                        Enchantment.dynamicCost(25, 7),
                        2))
        );
        register(context, DISC_JOCKEY, Enchantment.enchantment(Enchantment.definition(
                        items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                        5,
                        1,
                        Enchantment.dynamicCost(6, 7),
                        Enchantment.dynamicCost(25, 7),
                        2))
                .exclusiveWith(checkCompatible(enchantments, SHADOW_HANDS, MUFFLED, BLAZING_PROTECTION))
        );
        register(context, MUFFLED, Enchantment.enchantment(Enchantment.definition(
                        items.getOrThrow(PHTags.COLLAR_TAG_tagkey),
                        5,
                        1,
                        Enchantment.dynamicCost(5, 7),
                        Enchantment.dynamicCost(25, 7),
                        2)).exclusiveWith(checkCompatible(enchantments, DISC_JOCKEY))
        );

    }

    private static void register(BootstrapContext<Enchantment> registry, ResourceKey<Enchantment> key,
                                 Enchantment.Builder builder) {
        registry.register(key, builder.build(key.identifier()));
    }

    @SafeVarargs
    private static HolderSet<Enchantment> checkCompatible(HolderGetter<Enchantment> enchantGetter, ResourceKey<Enchantment>... enchants) {

        return HolderSet.direct(Arrays.stream(enchants).map(enchantGetter::getOrThrow).toList());
    }
}
