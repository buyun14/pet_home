package com.github.yzqdev.pethome.datagen.loot;

import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.List;
import java.util.Set;

public class PHLootProvider extends LootTableProvider {


    public PHLootProvider() {
        super(Set.of(LootTableGen.PET_LOOT_TABLE), List.of(
                new LootTableProvider.SubProviderEntry(LootTableGen.ChestLootTables::new, LootContextParamSets.CHEST),
                new LootTableProvider.SubProviderEntry(LootTableGen.BlockLootTables::new, LootContextParamSets.BLOCK)

        ));
    }
}
