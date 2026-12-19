package com.github.yzqdev.pethome.datagen;

import com.github.yzqdev.pethome.server.block.PHBlockRegistry;
import com.github.yzqdev.pethome.server.item.PHItemRegistry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.references.ItemIds;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

/**
 * @author yzqde
 * @date time 2024/12/17 1:44
 * @modified By:
 */
public class PHItemTagProvider extends ItemTagsProvider {


    public PHItemTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, String modId) {
        super(output, lookupProvider, modId);
    }

    @Override
    protected void addTags(HolderLookup.Provider pProvider) {
        this.tag(PHTags.COLLAR_TAG_tagkey).add(PHItemRegistry.COLLAR_TAG.key());
        var beds = tag(PHTags.PetBedKey);
        PHBlockRegistry.PetBedItems.values().forEach(bed -> beds.add(bed.key()));
        tag(ItemTags.DURABILITY_ENCHANTABLE).add(PHItemRegistry.NET_LAUNCHER_ITEM.key());
        // 驯服青蛙用的食物
        this.tag(PHTags.tameFrogsWith).add(ItemIds.SPIDER_EYE);
    }

    @Override
    public String getName() {
        return "mod item tags";
    }
}
