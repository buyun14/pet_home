package com.github.yzqdev.pethome.registry;

import com.github.yzqdev.pethome.PHConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;

/** 驯兽师交易及交易组注册键，供运行时和数据生成共用。 */
public class PHVillagerTrade {

    // --- VillagerTrade keys ---
    public static final ResourceKey<VillagerTrade> TAMER_1_BONE = createKey("tamer/1/bone");
    public static final ResourceKey<VillagerTrade> TAMER_1_EGG = createKey("tamer/1/egg");
    public static final ResourceKey<VillagerTrade> TAMER_1_COD = createKey("tamer/1/cod");
    public static final ResourceKey<VillagerTrade> TAMER_1_BOOK = createKey("tamer/1/book");
    public static final ResourceKey<VillagerTrade> TAMER_2_TROPICAL_FISH_BUCKET = createKey("tamer/2/tropical_fish_bucket");
    public static final ResourceKey<VillagerTrade> TAMER_2_BUY_CARROT = createKey("tamer/2/buy_carrot");
    public static final ResourceKey<VillagerTrade> TAMER_2_BUY_STICK = createKey("tamer/2/buy_stick");
    public static final ResourceKey<VillagerTrade> TAMER_2_APPLE = createKey("tamer/2/apple");
    public static final ResourceKey<VillagerTrade> TAMER_2_BOOK = createKey("tamer/2/book");
    public static final ResourceKey<VillagerTrade> TAMER_3_ROTTEN_APPLE = createKey("tamer/3/rotten_apple");
    public static final ResourceKey<VillagerTrade> TAMER_3_TADPOLE_BUCKET = createKey("tamer/3/tadpole_bucket");
    public static final ResourceKey<VillagerTrade> TAMER_3_COLLAR_TAG = createKey("tamer/3/collar_tag");
    public static final ResourceKey<VillagerTrade> TAMER_3_ENCHANTED_COLLAR = createKey("tamer/3/enchanted_collar");
    public static final ResourceKey<VillagerTrade> TAMER_3_BOOK = createKey("tamer/3/book");
    public static final ResourceKey<VillagerTrade> TAMER_4_AXOLOTL_BUCKET = createKey("tamer/4/axolotl_bucket");
    public static final ResourceKey<VillagerTrade> TAMER_4_TURTLE_EGG = createKey("tamer/4/turtle_egg");
    public static final ResourceKey<VillagerTrade> TAMER_4_ENCHANTED_COLLAR = createKey("tamer/4/enchanted_collar");
    public static final ResourceKey<VillagerTrade> TAMER_4_BOOK = createKey("tamer/4/book");
    public static final ResourceKey<VillagerTrade> TAMER_5_GOLDEN_CARROT = createKey("tamer/5/golden_carrot");
    public static final ResourceKey<VillagerTrade> TAMER_5_GOLDEN_APPLE = createKey("tamer/5/golden_apple");
    public static final ResourceKey<VillagerTrade> TAMER_5_COLLAR_TAG = createKey("tamer/5/collar_tag");
    public static final ResourceKey<VillagerTrade> TAMER_5_ENCHANTED_COLLAR = createKey("tamer/5/enchanted_collar");
    public static final ResourceKey<VillagerTrade> TAMER_5_BOOK = createKey("tamer/5/book");

    // --- TradeSet keys ---
    public static final ResourceKey<TradeSet> TAMER_TRADE_SET_LEVEL_1 = createTradeSetKey("tamer/level_1");
    public static final ResourceKey<TradeSet> TAMER_TRADE_SET_LEVEL_2 = createTradeSetKey("tamer/level_2");
    public static final ResourceKey<TradeSet> TAMER_TRADE_SET_LEVEL_3 = createTradeSetKey("tamer/level_3");
    public static final ResourceKey<TradeSet> TAMER_TRADE_SET_LEVEL_4 = createTradeSetKey("tamer/level_4");
    public static final ResourceKey<TradeSet> TAMER_TRADE_SET_LEVEL_5 = createTradeSetKey("tamer/level_5");

    // --- villager_trade tags（每个等级一个，TradeSet 通过 tag 引用交易） ---
    public static final TagKey<VillagerTrade> TAMER_LVL1 = createTagKey("tamer/level_1");
    public static final TagKey<VillagerTrade> TAMER_LVL2 = createTagKey("tamer/level_2");
    public static final TagKey<VillagerTrade> TAMER_LVL3 = createTagKey("tamer/level_3");
    public static final TagKey<VillagerTrade> TAMER_LVL4 = createTagKey("tamer/level_4");
    public static final TagKey<VillagerTrade> TAMER_LVL5 = createTagKey("tamer/level_5");

    public static ResourceKey<VillagerTrade> createKey(String name) {
        return ResourceKey.create(Registries.VILLAGER_TRADE, Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, name));
    }

    public static ResourceKey<TradeSet> createTradeSetKey(String name) {
        return ResourceKey.create(Registries.TRADE_SET, Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, name));
    }

    public static TagKey<VillagerTrade> createTagKey(String name) {
        return TagKey.create(Registries.VILLAGER_TRADE, Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, name));
    }
}
