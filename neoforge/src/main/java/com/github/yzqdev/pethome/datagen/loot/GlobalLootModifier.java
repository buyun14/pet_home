package com.github.yzqdev.pethome.datagen.loot;

import com.github.yzqdev.pethome.loot.PHLootModifier;
import com.github.yzqdev.pethome.loot.PHLootType;
import com.github.yzqdev.pethome.PetHomeMod;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;

import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class GlobalLootModifier extends GlobalLootModifierProvider {


    public GlobalLootModifier(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, PetHomeMod.MODID);
    }


    @Override
    public void start() {
        addToChests("sinister_carrot", PHLootType.SINISTER_CARROT, BuiltInLootTables.WOODLAND_MANSION);
        addToChests("ore_scenting_enchanted_book", PHLootType.ORE_SCENTING, BuiltInLootTables.ABANDONED_MINESHAFT);
        addToChests("bubbling_enchanted_book", PHLootType.BUBBLING, BuiltInLootTables.BURIED_TREASURE);
        addToChests("vampirism_enchanted_book", PHLootType.VAMPIRISM, BuiltInLootTables.WOODLAND_MANSION);
        addToChests("void_cloud_enchanted_book", PHLootType.VOID_CLOUD, BuiltInLootTables.END_CITY_TREASURE);
        addToChests("blazing_protection_enchanted_book", PHLootType.BLAZING_PROTECTION, BuiltInLootTables.NETHER_BRIDGE);
        addToChests("share_enchanted_book", PHLootType.SHARE, BuiltInLootTables.END_CITY_TREASURE);
        addToChests("sonic_boom_enchanted_book", PHLootType.SONIC_BOOM, BuiltInLootTables.ANCIENT_CITY);
        addToChests("paralysis_enchanted_book", PHLootType.PARALYSIS, BuiltInLootTables.ABANDONED_MINESHAFT, BuiltInLootTables.DESERT_PYRAMID, BuiltInLootTables.SPAWN_BONUS_CHEST);
        addToChests("tough_enchant_book", PHLootType.TOUGH, BuiltInLootTables.ABANDONED_MINESHAFT);
        addToChests("muffled_enchanted_book", PHLootType.MUFFLED, BuiltInLootTables.ANCIENT_CITY);
    }

    @SafeVarargs
    private void addToChests(String name, PHLootType type, ResourceKey<LootTable>... tables) {
        var conditions = Arrays.stream(tables)
                .map(table -> LootTableIdCondition.builder(table.identifier()))
                .toArray(LootTableIdCondition.Builder[]::new);
        var condition = conditions.length == 1 ? conditions[0].build() : AnyOfCondition.anyOf(conditions).build();
        add(name, new PHLootModifier(Optional.of(Holder.direct(condition)), 0, type));
    }
}
