package com.github.yzqdev.pethome.registry;

import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.loot.PHLootModifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class PHLootRegistry {
    public static final ResourceKey<LootTable> PET_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(PetHomeMod.MODID, "chests/petshop_chest"));

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> DEF_REG = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PetHomeMod.MODID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<PHLootModifier>> LOOT_FRAGMENT = DEF_REG.register("ph_loot_modifier", () -> PHLootModifier.CODEC);
}
