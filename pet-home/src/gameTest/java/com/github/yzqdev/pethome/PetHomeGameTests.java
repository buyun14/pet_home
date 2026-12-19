package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.datagen.PHEnchantments;
import com.github.yzqdev.pethome.server.entity.ModifiedToBeTameable;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.server.item.PHItemRegistry;
import com.github.yzqdev.pethome.server.misc.LanternRequest;
import com.github.yzqdev.pethome.server.misc.PHWorldData;
import com.github.yzqdev.pethome.server.misc.PetCompassTeleport;
import com.github.yzqdev.pethome.server.misc.RespawnRequest;
import com.github.yzqdev.pethome.util.FriendlyFireCommon;
import com.github.yzqdev.pethome.util.PHAttachments;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.util.FakePlayer;
import com.github.yzqdev.pethome.server.misc.PetCompassTracker;
import com.github.yzqdev.pethome.util.ChunkLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.TicketStorage;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

@EventBusSubscriber(modid = PetHomeMod.MODID)
public final class PetHomeGameTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "pet_records", PetHomeGameTests::petRecords,
            "recall_ownership", PetHomeGameTests::recallOwnership,
            "pet_bed", PetHomeGameTests::petBed,
            "recall_ticket", PetHomeGameTests::recallTicket,
            "pet_release_cleanup", PetHomeGameTests::petReleaseCleanup,
            "friendly_fire_and_ownership", PetHomeGameTests::friendlyFireAndOwnership,
            "enchant_cache_and_immaturity", PetHomeGameTests::enchantCacheAndImmaturity,
            "corrupt_data_safety", PetHomeGameTests::corruptDataSafety);

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(PetHomeMod.MODID, path);
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                TESTS.forEach((name, test) -> registry.register(id(name), test)));
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(id("test_environment"));
        TESTS.forEach((name, test) -> event.registerTest(id(name),
                new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name)),
                        new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 100, 1, true))));
    }

    private static void petRecords(GameTestHelper helper) {
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        wolf.tame(owner);
        PetCompassTracker.updateRecord(wolf);
        UUID petId = PetCompassTracker.getPetId(wolf);
        var world = PHWorldData.get(helper.getLevel());
        helper.assertTrue(petId != null && world.getPetRecord(petId).ownerId.equals(owner.getUUID()), "Owner missing");
        var tag = PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, world).getOrThrow();
        var copy = PHWorldData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        helper.assertTrue(copy.getPetRecord(petId).entityUuid.equals(wolf.getStringUUID()), "Lost entity UUID");
        copy.setDirty(false);
        copy.removeMatchingLanternRequests(UUID.randomUUID());
        helper.assertTrue(!copy.isDirty(), "Empty lantern cleanup dirtied the save");
        PetCompassTracker.onPetDeath(wolf);
        helper.assertTrue(world.getPetRecord(petId) == null, "Unbound pet record survived death");
        helper.succeed();
    }

    private static void recallOwnership(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "pet_owner"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        PetCompassTracker.updateRecord(wolf);
        var action = new CompoundTag();
        action.putString("PetId", PetCompassTracker.getPetId(wolf).toString());
        action.putString("Action", "to_player");
        var original = wolf.position();
        owner.setPos(original.add(4, 0, 0));
        PetCompassTeleport.handleAction(owner, action);
        helper.assertTrue(original.equals(wolf.position()), "Empty-handed recall allowed");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PHItemRegistry.PET_COMPASS.get()));
        wolf.setOwner(helper.makeMockPlayer(GameType.SURVIVAL));
        PetCompassTeleport.handleAction(owner, action);
        helper.assertTrue(original.equals(wolf.position()), "Former owner recalled a transferred wolf");
        wolf.setOwner(owner);
        PetCompassTeleport.recallAllPets(owner);
        helper.assertTrue(wolf.distanceToSqr(owner) < 1, "Owner failed to recall wolf");
        helper.succeed();
    }

    private static void petBed(GameTestHelper helper) {
        var level = helper.getLevel();
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        BlockPos bed = wolf.blockPosition();
        TameableUtils.setPetBedPos(wolf, bed);
        var dimension = TameableUtils.getPetBedDimension(wolf);
        helper.assertTrue(dimension.equals(level.dimension().identifier().toString()), "Wrong bed dimension");
        var data = PHWorldData.get(level);
        var request = new RespawnRequest("minecraft:wolf", dimension, new CompoundTag(), bed, 0L, "");
        var legacy = new RespawnRequest("minecraft:wolf", level.dimension().toString(), new CompoundTag(), bed, 0L, "");
        data.addRespawnRequest(request);
        data.addRespawnRequest(legacy);
        var requests = data.getRespawnRequestsFor(level, bed);
        data.removeRespawnRequest(request);
        data.removeRespawnRequest(legacy);
        helper.assertTrue(requests.contains(request) && requests.contains(legacy), "Bed lookup lost a save format");
        helper.succeed();
    }

    private static void recallTicket(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BlockPos.ZERO);
        var storage = level.getDataStorage().computeIfAbsent(TicketStorage.TYPE);
        long chunk = ChunkPos.containing(pos).pack();
        var type = net.minecraft.core.registries.BuiltInRegistries.TICKET_TYPE.getValue(id("pet_recall"));
        helper.assertTrue(!type.persist() && type.hasTimeout(), "Recall ticket must expire");
        ChunkLoader.refresh(level, pos, 1);
        ChunkLoader.refresh(level, pos, 1);
        helper.assertTrue(storage.getTickets(chunk).stream().filter(t -> t.getType() == type).count() == 1,
                "Refreshing should reuse the ticket");
        helper.runAfterDelay(type.timeout() + 5, () -> {
            helper.assertTrue(storage.getTickets(chunk).stream().noneMatch(t -> t.getType() == type), "Ticket leaked");
            helper.succeed();
        });
    }

    private static void petReleaseCleanup(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "release_owner"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        PetCompassTracker.updateRecord(wolf);
        UUID petId = PetCompassTracker.getPetId(wolf);
        var world = PHWorldData.get(level);
        helper.assertTrue(petId != null && world.getPetRecord(petId) != null, "Wolf record missing before release");
        PetCompassTracker.onPetReleased(wolf);
        helper.assertTrue(world.getPetRecord(petId) == null, "Released wolf record survived");

        var horse = helper.spawn(EntityTypes.HORSE, 1, 1, 0);
        horse.setTamed(true);
        horse.setOwner(owner);
        helper.assertTrue(owner.getUUID().equals(TameableUtils.getOwnerUUIDOf(horse)), "Horse owner not set");
        ((ModifiedToBeTameable) horse).setTameOwnerUUID(null);
        helper.assertTrue(TameableUtils.getOwnerUUIDOf(horse) == null, "Horse owner survived clearing");
        helper.succeed();
    }

    private static void friendlyFireAndOwnership(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "ff_owner"));
        var rabbit = helper.spawn(EntityTypes.RABBIT, 0, 1, 0);
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 0);
        wolf.tame(owner);
        ((ModifiedToBeTameable) rabbit).setTame(true);
        ((ModifiedToBeTameable) rabbit).setTameOwnerUUID(owner.getUUID());

        helper.assertTrue(FriendlyFireCommon.isProtected(rabbit, owner, 1.0F), "Owner should not hurt tamed rabbit");
        helper.assertTrue(!FriendlyFireCommon.isProtected(null, owner, 1.0F), "Null victim should not be protected");
        helper.assertTrue(TameableUtils.hasSameOwnerAs(rabbit, wolf), "Rabbit and wolf should share owner");
        helper.assertTrue(TameableUtils.hasSameOwnerAs(wolf, rabbit), "Wolf and rabbit should share owner");
        helper.succeed();
    }

    private static void enchantCacheAndImmaturity(GameTestHelper helper) {
        var level = helper.getLevel();
        var pig = helper.spawn(EntityTypes.PIG, 0, 1, 0);
        helper.assertTrue(!TameableUtils.hasAnyEnchant(pig), "Fresh pig should have no enchants");
        helper.assertTrue(TameableUtils.getEnchantLevel(pig, PHEnchantments.TOUGH) == 0, "Fresh pig tough should be 0");
        helper.assertTrue(pig.getExistingDataOrNull(PHAttachments.ENCHANT_CACHE) == null,
                "Enchant lookup allocated cache attachment on unenchanted pig");

        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 0);
        wolf.tame(owner);
        var curseHolder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(PHEnchantments.IMMATURITY_CURSE);
        ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchants.set(curseHolder, 1);
        TameableUtils.addEnchant(wolf, enchants.toImmutable());
        helper.assertTrue(wolf.isBaby(), "Immaturity curse did not turn wolf into baby");
        TameableUtils.clearEnchants(wolf);
        helper.assertTrue(!wolf.isBaby(), "Clearing immaturity curse did not restore adult wolf");
        helper.succeed();
    }

    private static void corruptDataSafety(GameTestHelper helper) {
        var tag = new CompoundTag();
        tag.putString("id", "missing_mod:ghost_pet");
        helper.assertTrue(NetItem.getEntityFromNBT(tag, helper.getLevel(), true) == null,
                "Unknown entity in net should return null");

        var badRequest = new LanternRequest(UUID.randomUUID(), "missing_mod:ghost_pet", UUID.randomUUID(),
                BlockPos.ZERO, 0L, "", "not a valid id");
        helper.assertTrue(badRequest.getDimensionKey() == null, "Invalid dimension should return null");
        helper.assertTrue(badRequest.getEntityType() == null, "Unknown lantern entity type should return null");
        helper.succeed();
    }
}
