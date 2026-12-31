package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.util.CitadelEntityData;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.ItemEnchantments;

final class EnchantmentGameTests {
    private static CompoundTag entry(String id, int level) {
        var tag = new CompoundTag();
        tag.putString("id", id);
        tag.putShort("lvl", (short) level);
        return tag;
    }

    static void legacyPetEnchants(GameTestHelper helper) {
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var data = new CompoundTag();
        var list = new ListTag();
        list.add(entry("pet_home:tough", 1));
        list.add(entry("other:spell", 4));
        list.add(entry("bad id", 3));
        list.add(entry("pet_home:tough", 2));
        data.put("StoredPetEnchantments", list);
        data.putBoolean("HasPetCollar", true);
        data.putString("PetId", "fe8729a5-c27e-4212-a4c1-00000000000a");
        var original = data.copy();
        CitadelEntityData.setCitadelTag(wolf, data);
        var levels = TameableUtils.getEnchants(wolf);
        helper.assertTrue(levels.size() == 2 && levels.get(Identifier.parse("other:spell")) == 4
                && TameableUtils.getEnchantLevel(wolf, PHEnchantments.TOUGH) == 2, "Old enchant keys or duplicate levels changed");
        helper.assertTrue(original.equals(CitadelEntityData.getCitadelTag(wolf)), "Read rewrote old tag");
        TameableUtils.setPsychicWallCooldown(wolf, 23);
        helper.assertTrue(levels == TameableUtils.getEnchants(wolf), "Cooldown reparsed the enchants");

        var enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        enchants.set(registry.getOrThrow(PHEnchantments.TOUGH), 1);
        var armor = wolf.getAttribute(Attributes.ARMOR);
        var id = Identifier.parse("pet_home:armor_boost");
        TameableUtils.addEnchant(wolf, enchants.toImmutable());
        helper.assertTrue(armor.hasModifier(id) && armor.getModifier(id).amount() == 3
                && TameableUtils.getEnchantLevel(wolf, PHEnchantments.TOUGH) == 1, "Attribute or cache not replaced");
        var updated = CitadelEntityData.getCitadelTag(wolf);
        helper.assertTrue(updated.getStringOr("PetId", "").equals(original.getStringOr("PetId", "missing"))
                && updated.getIntOr("CollarSwapCooldown", 0) == 20 && updated.getBooleanOr("HasPetCollar", false)
                && updated.getListOrEmpty("StoredPetEnchantments").getCompoundOrEmpty(0).equals(entry("pet_home:tough", 1)),
                "Collar write changed save schema");
        TameableUtils.clearEnchants(wolf);
        helper.assertTrue(!armor.hasModifier(id) && levels.size() == 2, "Stale armor modifier or mutable previous snapshot");
        helper.succeed();
    }
}
