package com.github.yzqdev.pethome.datagen;

import com.github.yzqdev.pethome.PetHomeMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import com.github.yzqdev.pethome.datagen.loot.PHLootProvider;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

final class PHDatapackProvider {
    private PHDatapackProvider() {}

    static CompletableFuture<HolderLookup.Provider> register(GatherDataEvent.Client event) {
        var output = event.getGenerator().getPackOutput();
        var namespaces = Set.of(PetHomeMod.MODID);
        var world = new RegistrySetBuilder()
                .add(Registries.ENCHANTMENT, EnchantmentBootstrap::bootstrap)
                .add(Registries.DAMAGE_TYPE, DamageTypeModifier::bootstrap)
                .add(Registries.VILLAGER_TRADE, VillagerTradeBootstrap::bootstrapVillagerTrade)
                .add(Registries.TRADE_SET, VillagerTradeBootstrap::bootstrapTradeSet);
        var lookup = event.addProvider(DatapackBuiltinEntriesProvider.forWorldLayer(
                output, "Pet Home world", event.getWorldLookupProvider(), world, namespaces)).getRegistryProvider();

        var reloadable = new RegistrySetBuilder()
                .add(RecipeProvider.asBootstrap(PHRecipeProvider::new))
                .add(Registries.LOOT_TABLE, new PHLootProvider());
        event.addProvider(DatapackBuiltinEntriesProvider.forReloadableLayer(
                output, "Pet Home reloadable", lookup, event.getReloadableLookupProvider(), reloadable, namespaces));
        return lookup;
    }
}
