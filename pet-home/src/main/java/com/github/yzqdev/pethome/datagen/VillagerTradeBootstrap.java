package com.github.yzqdev.pethome.datagen;

import com.github.yzqdev.pethome.registry.PHItemRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.Optional;

import static com.github.yzqdev.pethome.registry.PHVillagerTrade.*;

public final class VillagerTradeBootstrap {
    public static void bootstrapVillagerTrade(BootstrapContext<VillagerTrade> context) {

        sell(context, TAMER_1_BONE, 3, Items.BONE, 6, 6, 1);
        sell(context, TAMER_1_EGG, 3, Items.EGG, 6, 6, 1);
        sell(context, TAMER_1_COD, 2, Items.COD, 6, 12, 1);
        sellBook(context, TAMER_1_BOOK, 5, 12, 1);

        sell(context, TAMER_2_TROPICAL_FISH_BUCKET, 2, Items.TROPICAL_FISH_BUCKET, 1, 6, 7);
        buy(context, TAMER_2_BUY_CARROT, Items.CARROT, 5, 1, 12, 7);
        buy(context, TAMER_2_BUY_STICK, Items.STICK, 20, 1, 12, 6);
        sell(context, TAMER_2_APPLE, 4, Items.APPLE, 12, 3, 7);
        sellBook(context, TAMER_2_BOOK, 8, 12, 2);

        sell(context, TAMER_3_ROTTEN_APPLE, 4, PHItemRegistry.ROTTEN_APPLE.get(), 1, 1, 10);
        sellBook(context, TAMER_3_BOOK, 12, 12, 3);
        sell(context, TAMER_3_TADPOLE_BUCKET, 6, Items.TADPOLE_BUCKET, 1, 4, 13);
        sell(context, TAMER_3_COLLAR_TAG, 4, PHItemRegistry.COLLAR_TAG.get(), 1, 6, 6);
        sellEnchantedCollar(context, TAMER_3_ENCHANTED_COLLAR, 8, 2, 3, 10);

        sell(context, TAMER_4_AXOLOTL_BUCKET, 11, Items.AXOLOTL_BUCKET, 1, 2, 15);
        sell(context, TAMER_4_TURTLE_EGG, 26, Items.TURTLE_EGG, 1, 2, 15);
        sellBook(context, TAMER_4_BOOK, 15, 12, 3);
        sellEnchantedCollar(context, TAMER_4_ENCHANTED_COLLAR, 18, 3, 3, 15);

        sell(context, TAMER_5_GOLDEN_CARROT, 6, Items.GOLDEN_CARROT, 1, 6, 10);
        sell(context, TAMER_5_GOLDEN_APPLE, 10, Items.GOLDEN_APPLE, 1, 6, 10);
        sell(context, TAMER_5_COLLAR_TAG, 6, PHItemRegistry.COLLAR_TAG.get(), 1, 6, 10);
        sellEnchantedCollar(context, TAMER_5_ENCHANTED_COLLAR, 38, 4, 3, 20);
        sellBook(context, TAMER_5_BOOK, 15, 12, 3);
    }

    public static void bootstrapTradeSet(BootstrapContext<TradeSet> context) {
        registerTradeSet(context, TAMER_TRADE_SET_LEVEL_1, TAMER_LVL1);
        registerTradeSet(context, TAMER_TRADE_SET_LEVEL_2, TAMER_LVL2);
        registerTradeSet(context, TAMER_TRADE_SET_LEVEL_3, TAMER_LVL3);
        registerTradeSet(context, TAMER_TRADE_SET_LEVEL_4, TAMER_LVL4);
        registerTradeSet(context, TAMER_TRADE_SET_LEVEL_5, TAMER_LVL5);
    }

    private static void registerTradeSet(BootstrapContext<TradeSet> context, ResourceKey<TradeSet> key, TagKey<VillagerTrade> tradeTag) {
        var amount = ContextIntProviders.exactly(2);
        context.register(key, new TradeSet(
                context.lookup(Registries.VILLAGER_TRADE).getOrThrow(tradeTag),
                amount,
                false,
                Optional.of(key.identifier().withPrefix("trade_set/"))
        ));
    }

    private static void sell(BootstrapContext<VillagerTrade> context, ResourceKey<VillagerTrade> key,
                             int emeralds, Item item, int count, int maxUses, int xp) {
        context.register(key, VillagerTrade.builder(new TradeCost(Items.EMERALD, emeralds),
                new ItemStackTemplate(item, count), maxUses, xp, 0.05F).build());
    }

    private static void buy(BootstrapContext<VillagerTrade> context, ResourceKey<VillagerTrade> key,
                            Item item, int count, int emeralds, int maxUses, int xp) {
        context.register(key, VillagerTrade.builder(new TradeCost(item, count),
                new ItemStackTemplate(Items.EMERALD, emeralds), maxUses, xp, 0.05F).build());
    }

    private static void sellBook(BootstrapContext<VillagerTrade> context, ResourceKey<VillagerTrade> key,
                                 int emeralds, int maxUses, int xp) {
        sellEnchanted(context, key, Items.ENCHANTED_BOOK, emeralds, 1, maxUses, xp);
    }

    private static void sellEnchantedCollar(BootstrapContext<VillagerTrade> context, ResourceKey<VillagerTrade> key,
                                            int emeralds, int enchantmentCount, int maxUses, int xp) {
        sellEnchanted(context, key, PHItemRegistry.COLLAR_TAG.get(), emeralds, enchantmentCount, maxUses, xp);
    }

    private static void sellEnchanted(BootstrapContext<VillagerTrade> context, ResourceKey<VillagerTrade> key,
                                      Item item, int emeralds, int enchantmentCount, int maxUses, int xp) {
        var trade = VillagerTrade.builder(new TradeCost(Items.EMERALD, emeralds),
                new ItemStackTemplate(item, 1), maxUses, xp, 0.05F);
        var enchantments = context.lookup(Registries.ENCHANTMENT).getOrThrow(PHTags.TradableEnchantmentKey);
        for (int i = 0; i < enchantmentCount; i++) {
            trade.addModifier(EnchantRandomlyFunction.randomEnchantment()
                    .withOneOf(enchantments).allowingIncompatibleEnchantments());
        }
        context.register(key, trade.build());
    }
}
