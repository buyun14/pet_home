package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.server.event.PlayerInteractEntityHandler;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.ZombieHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class InteractionGameTests {

    private static PlayerInteractEvent.EntityInteract use(FakePlayer player, Entity target, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var event = new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, target, target.position());
        PlayerInteractEntityHandler.onInteractWithEntity(event);
        return event;
    }

    static void petEquipment(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "equip_owner"));
        var other = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "equip_other"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        var id = PetIdentity.ensurePetId(wolf);
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        stored.set(registry.getOrThrow(PHEnchantments.TOUGH), 2);
        stored.set(registry.getOrThrow(Enchantments.SHARPNESS), 1);
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
        helper.assertTrue(!use(other, wolf, book.copy()).isCanceled() && !TameableUtils.hasAnyEnchant(wolf),
                "Other player equipped book");
        var used = use(owner, wolf, book);
        helper.assertTrue(used.isCanceled() && used.getCancellationResult() == InteractionResult.SUCCESS
                && book.isEmpty() && TameableUtils.getEnchantLevel(wolf, PHEnchantments.TOUGH) == 2
                && !TameableUtils.hasEnchant(wolf, Enchantments.SHARPNESS), "Stored book was not filtered/applied");
        var legacy = new ItemStack(Items.ENCHANTED_BOOK);
        legacy.set(DataComponents.ENCHANTMENTS, stored.toImmutable());
        helper.assertTrue(use(owner, wolf, legacy).isCanceled() && legacy.isEmpty()
                && TameableUtils.getEnchantLevel(wolf, PHEnchantments.TOUGH) == 2, "Legacy book was not applied");
        var collar = new ItemStack(PHItemRegistry.COLLAR_TAG.get());
        collar.enchant(registry.getOrThrow(PHEnchantments.AMPHIBIOUS), 1);
        helper.assertTrue(use(owner, wolf, collar).isCanceled() && collar.isEmpty()
                && TameableUtils.hasEnchant(wolf, PHEnchantments.AMPHIBIOUS)
                && !TameableUtils.hasEnchant(wolf, PHEnchantments.TOUGH), "Collar did not replace enchantments");
        var drops = level.getEntitiesOfClass(ItemEntity.class, wolf.getBoundingBox().inflate(1));
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(PHItemRegistry.COLLAR_TAG)
                && drop.getItem().getTagEnchantments().getLevel(registry.getOrThrow(PHEnchantments.TOUGH)) == 2),
                "Old enchanted collar lost");
        var empty = new ItemStack(PHItemRegistry.COLLAR_TAG.get());
        helper.assertTrue(use(owner, wolf, empty).isCanceled() && !TameableUtils.hasAnyEnchant(wolf)
                && id.equals(PetIdentity.getPetId(wolf)), "Empty collar changed identity or kept enchantments");
        helper.assertTrue(!use(owner, wolf, new ItemStack(Items.BONE)).isCanceled(), "Vanilla action intercepted");
        helper.succeed();
    }

    static void ownershipItems(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "deed_owner"));
        var next = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "deed_next"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(first);
        var id = PetIdentity.ensurePetId(wolf);
        var deed = new ItemStack(PHItemRegistry.DEED_OF_OWNERSHIP.get());
        helper.assertTrue(!use(next, wolf, deed.copy()).isCanceled(), "Non-owner bound deed");
        helper.assertTrue(use(first, wolf, deed).isCanceled() && !deed.isEmpty(), "Binding consumed deed");
        var bound = deed.copy();
        first.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(use(next, wolf, bound).isCanceled() && bound.isEmpty()
                && TameableUtils.isPetOf(next, wolf) && id.equals(PetIdentity.getPetId(wolf)), "Transfer failed");
        var bell = new ItemStack(PHItemRegistry.FREEDOM_BELL.get());
        helper.assertTrue(!use(first, wolf, bell.copy()).isCanceled(), "Previous owner could release");
        helper.assertTrue(use(next, wolf, bell).isCanceled() && !bell.isEmpty()
                && TameableUtils.isTamed(wolf), "First bell released pet");
        helper.assertTrue(use(next, wolf, bell).isCanceled() && bell.isEmpty()
                && !TameableUtils.isTamed(wolf), "Second bell failed");
        helper.succeed();
    }

    static void horseConversion(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "horse_owner"));
        var horse = helper.spawn(EntityTypes.HORSE, 0, 1, 0);
        var id = PetIdentity.ensurePetId(horse);
        horse.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.IRON_HORSE_ARMOR));
        var area = horse.getBoundingBox().inflate(1);
        var apple = new ItemStack(PHItemRegistry.ROTTEN_APPLE.get());
        // 模拟其他模组拒绝新实体。只在本次交互期间拦截本匹马。
        Consumer<EntityJoinLevelEvent> deny = event -> {
            if (event.getEntity() instanceof ZombieHorse zombie && id.equals(PetIdentity.getPetId(zombie))) {
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, EntityJoinLevelEvent.class, deny);
        try {
            use(player, horse, apple);
        } finally {
            NeoForge.EVENT_BUS.unregister(deny);
        }
        helper.assertTrue(horse.isAlive() && horse.getBodyArmorItem().is(Items.IRON_HORSE_ARMOR)
                && apple.getCount() == 1 && level.getEntitiesOfClass(ZombieHorse.class, area).isEmpty(),
                "Failed conversion consumed horse, armor or apple");
        helper.assertTrue(use(player, horse, apple).isCanceled() && horse.isRemoved() && apple.isEmpty(),
                "Horse conversion failed");
        var horses = level.getEntitiesOfClass(ZombieHorse.class, area);
        helper.assertTrue(horses.size() == 1 && id.equals(PetIdentity.getPetId(horses.getFirst()))
                && !horse.getUUID().equals(horses.getFirst().getUUID()), "Horse identity not preserved");
        helper.assertTrue(horses.getFirst().getBodyArmorItem().isEmpty()
                && level.getEntitiesOfClass(ItemEntity.class, area, item -> item.getItem().is(Items.IRON_HORSE_ARMOR)).size() == 1,
                "Horse armor lost or duplicated");
        helper.succeed();
    }
}
