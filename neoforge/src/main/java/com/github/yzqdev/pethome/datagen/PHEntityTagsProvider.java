package com.github.yzqdev.pethome.datagen;

import net.minecraft.world.entity.EntityTypeIds;
import com.github.yzqdev.pethome.PetHomeMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.tags.EntityTypeTags;


import java.util.concurrent.CompletableFuture;

public class PHEntityTagsProvider extends EntityTypeTagsProvider {
    public PHEntityTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> provider) {
        super(output, provider, PetHomeMod.MODID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(PHTags.blacklisted).add(EntityTypeIds.PAINTING);
        // 平原与针叶林宠物商店笼子的刷怪笼蛋
        this.tag(PHTags.petstore_cage_0).add(EntityTypeIds.WOLF).add(EntityTypeIds.CAT).add(EntityTypeIds.RABBIT);
// 沙漠宠物商店笼子的刷怪笼蛋（当前未启用）
        this.tag(PHTags.petstore_cage_1).add(EntityTypeIds.FROG).add(EntityTypeIds.RABBIT);
// 雪原宠物商店笼子的刷怪笼蛋（当前未启用）
        this.tag(PHTags.petstore_cage_2).add(EntityTypeIds.FOX).add(EntityTypeIds.RABBIT);
        // 热带草原宠物商店笼子的刷怪笼蛋
        this.tag(PHTags.petstore_cage_3).add(EntityTypeIds.FROG).add(EntityTypeIds.PARROT);
        // 平原宠物商店鱼缸的刷怪笼蛋
        this.tag(PHTags.petstore_fishtank).add(EntityTypeIds.TROPICAL_FISH);

        // 不能睡宠物床的生物黑名单（默认为空，供 datapack 扩展）
        tag(PHTags.refusesPetBeds);

        tag(PHTags.infamy_target_attracted).add(EntityTypeIds.DROWNED)
                .add(EntityTypeIds.HUSK).add(EntityTypeIds.ZOMBIE_VILLAGER).add(EntityTypeIds.ZOMBIE)
                .add(EntityTypeIds.VEX).add(EntityTypeIds.SPIDER).add(EntityTypeIds.SLIME).add(EntityTypeIds.GHAST)
                .add(EntityTypeIds.CAVE_SPIDER).add(EntityTypeIds.BLAZE).add(EntityTypeIds.MAGMA_CUBE)
                .add(EntityTypeIds.WITHER).add(EntityTypeIds.ENDERMITE).add(EntityTypeIds.SHULKER)
                .add(EntityTypeIds.PHANTOM).add(EntityTypeIds.RAVAGER).addTag(EntityTypeTags.SKELETONS)
                .addTag(EntityTypeTags.RAIDERS)
        ;
    }
}
