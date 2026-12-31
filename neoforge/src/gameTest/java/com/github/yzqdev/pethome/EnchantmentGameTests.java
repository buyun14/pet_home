package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.server.event.EntityHurtHandler;
import com.github.yzqdev.pethome.server.event.EntityTickHandler;
import com.github.yzqdev.pethome.server.misc.CollarTickTracker;
import com.github.yzqdev.pethome.util.CitadelEntityData;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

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
        var before = CitadelEntityData.getCitadelTag(wolf);
        TameableUtils.setPsychicWallCooldown(wolf, 23);
        var after = CitadelEntityData.getCitadelTag(wolf);
        helper.assertTrue(before != after && original.equals(before)
                && before.get("StoredPetEnchantments") == after.get("StoredPetEnchantments"),
                "Timer changed the previous snapshot or copied the enchantment list");
        TameableUtils.setPsychicWallCooldown(wolf, 23);
        helper.assertTrue(CitadelEntityData.getCitadelTag(wolf) == after, "Unchanged timer replaced the attachment");
        helper.assertTrue(levels == TameableUtils.getEnchants(wolf), "Cooldown reparsed the enchants");

        var enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        enchants.set(registry.getOrThrow(PHEnchantments.TOUGH), 1);
        var armor = wolf.getAttribute(Attributes.ARMOR);
        var id = Identifier.parse("pet_home:armor_boost");
        TameableUtils.addEnchant(wolf, enchants.toImmutable());
        helper.assertTrue(armor.hasModifier(id) && armor.getModifier(id).amount() == 3
                && TameableUtils.getEnchantLevel(wolf, PHEnchantments.TOUGH) == 1, "Attribute or cache not replaced");
        helper.assertTrue(original.equals(before), "Replacing enchantments mutated an earlier timer snapshot");
        var updated = CitadelEntityData.getCitadelTag(wolf);
        helper.assertTrue(updated.getStringOr("PetId", "").equals(original.getStringOr("PetId", "missing"))
                && updated.getIntOr("CollarSwapCooldown", 0) == 20 && updated.getBooleanOr("HasPetCollar", false)
                && updated.getListOrEmpty("StoredPetEnchantments").getCompoundOrEmpty(0).equals(entry("pet_home:tough", 1)),
                "Collar write changed save schema");
        TameableUtils.clearEnchants(wolf);
        helper.assertTrue(!armor.hasModifier(id) && levels.size() == 2, "Stale armor modifier or mutable previous snapshot");
        helper.succeed();
    }

    static void collarTicks(GameTestHelper helper) {
        var level = helper.getLevel();
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var tick = new EntityTickEvent.Pre(wolf);
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchants.set(registry.getOrThrow(PHEnchantments.AMPHIBIOUS), 1);
        enchants.set(registry.getOrThrow(PHEnchantments.BLAZING_PROTECTION), 1);
        TameableUtils.addEnchant(wolf, enchants.toImmutable());
        wolf.setAirSupply(15);
        CollarTickTracker.block(wolf);
        for (int i = 0; i < 5; i++) {
            EntityTickHandler.onLivingUpdate(tick);
            helper.assertTrue(wolf.getAirSupply() == 15, "Collar fired during cooldown");
            CollarTickTracker.tick(level);
        }
        EntityTickHandler.onLivingUpdate(tick);
        helper.assertTrue(wolf.getAirSupply() == wolf.getMaxAirSupply()
                && TameableUtils.getBlazingProtectionBars(wolf) == 1
                && TameableUtils.getBlazingProtectionCooldown(wolf) == 200, "Active effects did not resume");
        EntityTickHandler.onLivingUpdate(tick);
        helper.assertTrue(TameableUtils.getBlazingProtectionCooldown(wolf) == 199, "Wrong tick frequency");
        TameableUtils.clearEnchants(wolf);
        wolf.setAirSupply(15);
        EntityTickHandler.onLivingUpdate(tick);
        helper.assertTrue(wolf.getAirSupply() == 15, "Removed enchant still ticking");
        helper.succeed();
    }

    static void damageOrder(GameTestHelper helper) {
        var level = helper.getLevel();
        var attacker = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var victim = helper.spawn(EntityTypes.WOLF, 1, 1, 0);
        attacker.tame(new FakePlayer(level, new GameProfile(UUID.randomUUID(), "attacker")));
        victim.tame(new FakePlayer(level, new GameProfile(UUID.randomUUID(), "victim")));
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var attack = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        attack.set(registry.getOrThrow(PHEnchantments.FROST_FANG), 1);
        TameableUtils.addEnchant(attacker, attack.toImmutable());
        var defense = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        defense.set(registry.getOrThrow(PHEnchantments.IMMUNITY_FRAME), 1);
        TameableUtils.addEnchant(victim, defense.toImmutable());

        var source = attacker.damageSources().mobAttack(attacker);
        var first = new LivingIncomingDamageEvent(victim, new DamageContainer(source, 4F));
        EntityHurtHandler.onLivingDamage(first);
        helper.assertTrue(!first.isCanceled() && TameableUtils.getImmuneTime(victim) == 40
                && victim.getTicksFrozen() > 0, "First hit should start immunity and apply frost");
        victim.setTicksFrozen(0);
        var second = new LivingIncomingDamageEvent(victim, new DamageContainer(source, 4F));
        EntityHurtHandler.onLivingDamage(second);
        helper.assertTrue(second.isCanceled() && victim.getTicksFrozen() == 0, "Blocked attack applied frost");
        helper.succeed();
    }
}
