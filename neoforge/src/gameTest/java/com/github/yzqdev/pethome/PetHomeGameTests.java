package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.recall.RecallQueue;
import com.github.yzqdev.pethome.compass.CompassQuery;
import com.github.yzqdev.pethome.pet.lifecycle.PetRecordMaintenance;
import com.github.yzqdev.pethome.compass.CompassService;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.pet.lifecycle.PetRespawnService;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.server.block.DrumBlock;
import com.github.yzqdev.pethome.registry.PHBlockRegistry;
import com.github.yzqdev.pethome.server.block.PetBedBlockEntity;
import com.github.yzqdev.pethome.server.entity.ModifiedToBeTameable;
import com.github.yzqdev.pethome.server.entity.NetEntity;
import com.github.yzqdev.pethome.registry.PHEntityRegistry;
import com.github.yzqdev.pethome.server.event.PlayerInteractEntityHandler;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.storage.LanternRequest;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.RespawnRequest;
import com.github.yzqdev.pethome.recall.ChunkLoader;
import com.github.yzqdev.pethome.util.FriendlyFireCommon;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.PHAttachments;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.TicketStorage;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = PetHomeMod.MODID)
public final class PetHomeGameTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("platform_attachments", PlatformGameTests::attachments),
            Map.entry("platform_callbacks", PlatformGameTests::callbacks),
            Map.entry("compass_protocol", PlatformGameTests::compassProtocol),
            Map.entry("legacy_world_data", SaveCompatibilityTests::legacyWorldData),
            Map.entry("legacy_config", SaveCompatibilityTests::legacyConfig),
            Map.entry("compass_query", PetHomeGameTests::compassQuery),
            Map.entry("pet_transfer", PetHomeGameTests::petTransfer),
            Map.entry("pet_records", PetHomeGameTests::petRecords),
            Map.entry("recall_ownership", PetHomeGameTests::recallOwnership),
            Map.entry("pet_respawn", PetHomeGameTests::petRespawn),
            Map.entry("pet_bed", PetHomeGameTests::petBed),
            Map.entry("recall_ticket", PetHomeGameTests::recallTicket),
            Map.entry("pet_release_cleanup", PetHomeGameTests::petReleaseCleanup),
            Map.entry("friendly_fire_and_ownership", PetHomeGameTests::friendlyFireAndOwnership),
            Map.entry("mechanics_carrot", helper -> PetMechanicsGameTests.carrot(helper, (player, target) ->
                    PlayerInteractEntityHandler.onInteractWithEntity(new PlayerInteractEvent.EntityInteract(
                            player, InteractionHand.MAIN_HAND, target, target.position())))),
            Map.entry("mechanics_ownership", helper -> PetMechanicsGameTests.ownership(helper, (player, target) ->
                    PlayerInteractEntityHandler.onInteractWithEntity(new PlayerInteractEvent.EntityInteract(
                            player, InteractionHand.MAIN_HAND, target, target.position())))),
            Map.entry("mechanics_experience", PetMechanicsGameTests::experience),
            Map.entry("mechanics_shield", PetMechanicsGameTests::shield),
            Map.entry("mechanics_counterattack", PetMechanicsGameTests::counterattack),
            Map.entry("mechanics_share", PetMechanicsGameTests::share),
            Map.entry("mechanics_blight", PetMechanicsGameTests::blight),
            Map.entry("mechanics_loot", PetMechanicsGameTests::loot),
            Map.entry("mechanics_capture", PetMechanicsGameTests::capture),
            Map.entry("cross_rescue", PetTravelGameTests::crossRescue),
            Map.entry("recall_budget", PetTravelGameTests::recallBudget),
            Map.entry("tethered_travel", PetTravelGameTests::tetheredTravel),
            Map.entry("compass_rescue", PetTravelGameTests::compassRescue),
            Map.entry("remote_rescue", PetTravelGameTests::remoteRescue),
            Map.entry("lantern_rescue", PetTravelGameTests::lanternRescue),
            Map.entry("lantern_owner", PetTravelGameTests::lanternOwner),
            Map.entry("landing", PetTravelGameTests::landing),
            Map.entry("drum_redstone", PetTravelGameTests::drumRedstone),
            Map.entry("whistle", PetTravelGameTests::whistle),
            Map.entry("residence", PetTravelGameTests::residence),
            Map.entry("collar_ticks", EnchantmentGameTests::collarTicks),
            Map.entry("damage_order", EnchantmentGameTests::damageOrder),
            Map.entry("pet_equipment", InteractionGameTests::petEquipment),
            Map.entry("ownership_items", InteractionGameTests::ownershipItems),
            Map.entry("horse_conversion", InteractionGameTests::horseConversion),
            Map.entry("legacy_pet_enchants", EnchantmentGameTests::legacyPetEnchants),
            Map.entry("enchant_cache_and_immaturity", PetHomeGameTests::enchantCacheAndImmaturity),
            Map.entry("corrupt_data_safety", PetHomeGameTests::corruptDataSafety),
            Map.entry("net_entity_serialization", PetHomeGameTests::netEntitySerialization),
            Map.entry("drum_command_and_state", PetHomeGameTests::drumCommandAndState),
            Map.entry("fox_ownership", PetHomeGameTests::foxOwnership),
            Map.entry("net_launcher_ammo", PetHomeGameTests::netLauncherAmmo),
            Map.entry("net_release", PetHomeGameTests::netRelease),
            Map.entry("net_capture_rules", PetHomeGameTests::netCaptureRules));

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
                        new TestData<>(environment, Identifier.withDefaultNamespace("empty"),
                                (name.equals("remote_rescue") || name.equals("cross_rescue")) ? 12000 : 100, 1, true))));
    }

    private static void compassQuery(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "query_owner"));
        var other = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "query_other"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        PetLifecycleService.onJoin(wolf);
        var data = PHWorldData.get(level);
        var before = PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        var views = PetRecordMaintenance.reconcile(owner);
        var tag = CompassQuery.build(owner, views, true);
        var entry = tag.getCompoundOrEmpty("Pet0");
        helper.assertTrue(tag.getIntOr("Count", 0) == 1 && tag.getBooleanOr("RefreshOnly", false)
                && entry.getStringOr("PetId", "").equals(PetIdentity.getPetId(wolf).toString())
                && entry.getBooleanOr("Loaded", false) && entry.contains("Health"), "Wrong compass payload");
        helper.assertTrue(CompassQuery.build(other, views, false).getIntOr("Count", -1) == 0, "Owner data leaked");
        helper.assertTrue(before.equals(PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()),
                "Reading live pet changed world data");
        helper.succeed();
    }

    private static void petTransfer(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "first_owner"));
        var next = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "new_owner"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(first);
        PetLifecycleService.onJoin(wolf);
        var id = PetIdentity.getPetId(wolf);
        var data = PHWorldData.get(level);
        data.addLanternRequest(new LanternRequest(wolf.getUUID(), "minecraft:wolf", first.getUUID(),
                wolf.blockPosition(), 1L, "", level.dimension().identifier().toString()));
        var pending = new RecallQueue.Request(id, first.getUUID(), wolf.getUUID(), 100L, true);
        data.recalls().offer(pending);
        var reloaded = PHWorldData.CODEC.parse(NbtOps.INSTANCE,
                PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
        helper.assertTrue(reloaded.recalls().snapshot().isEmpty(), "Transient recalls leaked into save");
        PetLifecycleService.transfer(wolf, next.getUUID());
        helper.assertTrue(!data.recalls().current(pending), "Transfer kept former owner's recall");
        helper.assertTrue(id.equals(PetIdentity.getPetId(wolf)) && data.getPetRecordsFor(first.getUUID()).isEmpty()
                && data.getPetRecord(id).ownerId().equals(next.getUUID()), "Transfer lost identity or left stale owner");
        helper.assertTrue(data.getLanternRequestsFor(first.getUUID()).isEmpty(), "Transfer kept old lantern request");
        helper.assertTrue(!PetLifecycleService.release(first, wolf), "Former owner released pet");
        helper.assertTrue(PetLifecycleService.release(next, wolf) && data.getPetRecord(id) == null, "New owner release failed");
        helper.succeed();
    }

    private static void petRecords(GameTestHelper helper) {
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        wolf.tame(owner);
        PetLifecycleService.updateRecord(wolf);
        UUID petId = PetIdentity.getPetId(wolf);
        var world = PHWorldData.get(helper.getLevel());
        helper.assertTrue(petId != null && world.getPetRecord(petId).ownerId().equals(owner.getUUID()), "Owner missing");
        var tag = PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, world).getOrThrow();
        var copy = PHWorldData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        helper.assertTrue(copy.getPetRecord(petId).entityUuid().equals(wolf.getStringUUID()), "Lost entity UUID");
        copy.setDirty(false);
        copy.removeMatchingLanternRequests(UUID.randomUUID());
        helper.assertTrue(!copy.isDirty(), "Empty lantern cleanup dirtied the save");
        PetLifecycleService.onPetDeath(wolf);
        helper.assertTrue(world.getPetRecord(petId) == null, "Unbound pet record survived death");
        helper.succeed();
    }

    private static void recallOwnership(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "pet_owner"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        PetLifecycleService.updateRecord(wolf);
        var action = new CompoundTag();
        action.putString("PetId", PetIdentity.getPetId(wolf).toString());
        action.putString("Action", "to_player");
        var original = wolf.position();
        owner.setPos(original.add(4, 0, 0));
        CompassService.handleAction(owner, action);
        helper.assertTrue(original.equals(wolf.position()), "Empty-handed recall allowed");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PHItemRegistry.PET_COMPASS.get()));
        wolf.setOwner(helper.makeMockPlayer(GameType.SURVIVAL));
        CompassService.handleAction(owner, action);
        helper.assertTrue(original.equals(wolf.position()), "Former owner recalled a transferred wolf");
        wolf.setOwner(owner);
        ((com.github.yzqdev.pethome.util.IComandableMob) wolf).setCommand(2);
        level.setBlockAndUpdate(owner.blockPosition().below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        PetRecallService.recallAllPets(owner);
        helper.assertTrue(wolf.distanceToSqr(owner) < 1, "Owner failed to recall wolf");
        helper.succeed();
    }

    private static void petRespawn(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "bed_owner"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        var bed = wolf.blockPosition();
        TameableUtils.setPetBedPos(wolf, bed);
        PetLifecycleService.onJoin(wolf);
        UUID petId = PetIdentity.getPetId(wolf);
        UUID entityId = wolf.getUUID();
        var data = PHWorldData.get(level);
        var pending = new RecallQueue.Request(petId, owner.getUUID(), entityId, 100L, true);
        data.recalls().offer(pending);
        PetLifecycleService.onPetDeath(wolf);
        helper.assertTrue(!data.recalls().current(pending) && !data.getPetRecord(petId).alive()
                && data.hasRespawnRequestFor(entityId), "Death lost request or left a pending recall");
        PetRespawnService.respawnAt(level, bed, Direction.NORTH);
        helper.assertTrue(data.hasRespawnRequestFor(entityId), "Duplicate spawn consumed request");
        wolf.discard();
        PetRespawnService.respawnAt(level, bed, Direction.NORTH);
        var restored = (net.minecraft.world.entity.LivingEntity) level.getEntity(entityId);
        helper.assertTrue(restored != null && petId.equals(PetIdentity.getPetId(restored))
                && data.getPetRecord(petId).alive() && !data.hasRespawnRequestFor(entityId)
                && owner.getUUID().equals(TameableUtils.getOwnerUUIDOf(restored)), "Bed lost pet identity or owner");
        PetLifecycleService.onPetDeath(restored);
        restored.discard();
        PetBedBlockEntity.removeAllRequestsFor(level, bed, null);
        helper.assertTrue(!data.hasRespawnRequestFor(entityId) && data.getPetRecord(petId) == null,
                "Removed bed kept pending pet");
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
        helper.assertTrue(requests.contains(request) && requests.contains(legacy), "Bed lookup lost a save format");
        PetBedBlockEntity.removeAllRequestsFor(level, bed, null);
        helper.assertTrue(data.getRespawnRequestsFor(level, bed).isEmpty(), "Removed bed kept respawn requests");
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
        PetLifecycleService.updateRecord(wolf);
        UUID petId = PetIdentity.getPetId(wolf);
        var world = PHWorldData.get(level);
        helper.assertTrue(petId != null && world.getPetRecord(petId) != null, "Wolf record missing before release");
        helper.assertTrue(PetLifecycleService.release(owner, wolf) && !TameableUtils.isTamed(wolf), "Release failed");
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

    private static void netEntitySerialization(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "net_owner"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        var name = Component.literal("小白").withStyle(ChatFormatting.GOLD);
        wolf.setCustomName(name);
        var filled = NetItem.prepareCapture(owner, wolf);
        helper.assertTrue(name.equals(NetItem.getNameFromStoredEntity(filled)), "Net lost the styled pet name");
        var net = new NetEntity(0, 1, 0, level, filled);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        net.saveWithoutId(output);
        CompoundTag saved = output.buildResult();
        helper.assertTrue(saved.contains("Item") && !saved.contains("itemNbt"), "Expected one copy of the net");
        NetEntity loaded = PHEntityRegistry.NET_ENTITY.get().create(level, EntitySpawnReason.COMMAND);
        helper.assertTrue(loaded != null, "NetEntity could not be created");
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertTrue(NetItem.containsEntity(loaded.getItem())
                && ItemStack.matches(filled, loaded.getItem()), "NetEntity lost its pet");
        saved.put("itemNbt", saved.get("Item"));
        saved.remove("Item");
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertTrue(ItemStack.matches(filled, loaded.getItem()), "Lost legacy net contents");
        helper.succeed();
    }

    private static void netLauncherAmmo(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "net_launcher"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(player);
        player.snapTo(wolf.getX(), wolf.getY(), wolf.getZ(), 0, 0);
        var launcher = PHItemRegistry.NET_LAUNCHER_ITEM.get();
        var stack = launcher.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var filled = NetItem.prepareCapture(player, wolf);
        player.setItemInHand(InteractionHand.OFF_HAND, filled);
        int remaining = launcher.getUseDuration(stack, player) - 20;
        helper.assertTrue(!launcher.releaseUsing(stack, level, player, remaining),
                "Capture mode fired without an empty net");
        helper.assertTrue(stack.getDamageValue() == 0 && NetItem.containsEntity(filled),
                "Failed shot consumed durability or the stored pet");
        var empty = new ItemStack(PHItemRegistry.NET_ITEM.get());
        player.getInventory().setItem(1, empty);
        helper.assertTrue(launcher.releaseUsing(stack, level, player, remaining), "Failed to fire inventory net");
        helper.assertTrue(empty.isEmpty() && !filled.isEmpty() && NetItem.containsEntity(filled),
                "Capture mode consumed the wrong net");
        helper.succeed();
    }

    private static void netRelease(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "net_release"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);
        var id = wolf.getUUID();
        var hand = InteractionHand.MAIN_HAND;
        var pos = wolf.blockPosition();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var duplicate = NetItem.prepareCapture(owner, wolf);
        owner.setItemInHand(hand, duplicate);
        var item = (NetItem) duplicate.getItem();
        helper.assertTrue(item.useOn(new UseOnContext(owner, hand, hit)) == InteractionResult.FAIL,
                "Recreated a pet whose UUID was still loaded");
        helper.assertTrue(!duplicate.isEmpty() && NetItem.containsEntity(duplicate), "Failed release consumed the pet");

        var empty = new ItemStack(PHItemRegistry.NET_ITEM.get());
        owner.setItemInHand(hand, empty);
        helper.assertTrue(NetItem.captureEntity(owner, hand, wolf, empty), "Owner capture failed");
        var petId = PetIdentity.getPetId(wolf);
        var world = PHWorldData.get(level);
        helper.assertTrue(petId != null && world.getPetRecord(petId).inBall(), "Missing stored pet identity");
        helper.assertTrue(wolf.isRemoved() && NetItem.containsEntity(owner.getItemInHand(hand)), "Missing captured wolf");
        helper.assertTrue(item.useOn(new UseOnContext(owner, hand, hit)) == InteractionResult.SUCCESS, "Release failed");
        var restored = level.getEntity(id);
        helper.assertTrue(restored != null && owner.getUUID().equals(TameableUtils.getOwnerUUIDOf(restored)),
                "Released pet lost UUID or owner");
        helper.assertTrue(restored instanceof net.minecraft.world.entity.LivingEntity living
                && petId.equals(PetIdentity.getPetId(living)) && !world.getPetRecord(petId).inBall()
                && world.getPetRecordsFor(owner.getUUID()).size() == 1, "Capture split the pet's identity");
        helper.assertTrue(!NetItem.containsEntity(owner.getItemInHand(hand)), "Successful release duplicated the pet");
        helper.succeed();
    }

    private static void drumCommandAndState(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "drum_owner"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(owner);

        BlockPos pos = helper.absolutePos(BlockPos.ZERO);
        level.setBlock(pos, PHBlockRegistry.DRUM.get().defaultBlockState(), 3);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);

        BlockState state = level.getBlockState(pos);
        state.useWithoutItem(level, owner, hit);
        helper.assertTrue(level.getBlockState(pos).getValue(DrumBlock.COMMAND) == 1, "Drum state did not advance");
        helper.assertTrue(((IComandableMob) wolf).getCommand() == 1, "Drum executed the stale command");
        helper.assertTrue(wolf.isOrderedToSit(), "Stay command did not sit the wolf");

        state = level.getBlockState(pos);
        state.useWithoutItem(level, owner, hit);
        helper.assertTrue(((IComandableMob) wolf).getCommand() == 2, "Second click did not select follow");

        state = level.getBlockState(pos);
        state.useWithoutItem(level, owner, hit);
        helper.assertTrue(((IComandableMob) wolf).getCommand() == 0, "Third click did not select wander");
        helper.assertTrue(!wolf.isOrderedToSit(), "Wander command did not clear sitting");
        helper.succeed();
    }

    private static void foxOwnership(GameTestHelper helper) {
        var level = helper.getLevel();
        var fox = helper.spawn(EntityTypes.FOX, 0, 1, 0);
        var ownerA = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "fox_owner_a"));
        var ownerB = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "fox_owner_b"));
        ModifiedToBeTameable modified = (ModifiedToBeTameable) fox;

        modified.setTameOwnerUUID(ownerA.getUUID());
        helper.assertTrue(modified.isTame(), "Fox with an owner should be tamed");
        helper.assertTrue(ownerA.getUUID().equals(modified.getTameOwnerUUID()), "Fox owner was not set");

        modified.setTameOwnerUUID(ownerB.getUUID());
        helper.assertTrue(ownerB.getUUID().equals(modified.getTameOwnerUUID()), "Fox transfer kept the old owner");

        modified.setTameOwnerUUID(null);
        helper.assertTrue(!modified.isTame(), "Fox release left the fox tamed");
        helper.assertTrue(modified.getTameOwnerUUID() == null, "Fox release left an owner UUID");
        helper.succeed();
    }

    private static void netCaptureRules(GameTestHelper helper) {
        var level = helper.getLevel();
        var ownerA = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "net_owner_a"));
        var ownerB = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "net_owner_b"));
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        wolf.tame(ownerA);

        helper.assertTrue(NetItem.canCaptureBy(ownerA, wolf), "Owner should capture their own pet");
        helper.assertTrue(!NetItem.canCaptureBy(ownerB, wolf), "Another player must not capture the pet");
        helper.assertTrue(!NetItem.canCaptureBy(ownerA, ownerB), "Players must not be capturable");
        var otherNet = new ItemStack(PHItemRegistry.NET_ITEM.get());
        ownerB.setItemInHand(InteractionHand.MAIN_HAND, otherNet);
        helper.assertTrue(!NetItem.captureEntity(ownerB, InteractionHand.MAIN_HAND, wolf, otherNet),
                "Another player captured a pet through the direct item path");
        helper.assertTrue(wolf.isAlive(), "Rejected capture discarded the pet");
        var projectile = new NetEntity(wolf.getX(), wolf.getY(), wolf.getZ(), level,
                new ItemStack(PHItemRegistry.NET_ITEM.get())) {
            void hitWolf() {
                onHit(new EntityHitResult(wolf));
            }
        };
        projectile.hitWolf();
        helper.assertTrue(wolf.isAlive() && projectile.isRemoved(), "Ownerless projectile captured a pet");

        var horse = helper.spawn(EntityTypes.HORSE, 2, 1, 0);
        var fox = helper.spawn(EntityTypes.FOX, 3, 1, 0);
        helper.assertTrue(NetItem.canCatchMob(horse), "Horse should be a valid tameable capture target");
        helper.assertTrue(NetItem.canCatchMob(fox), "Converted tameable fox should be a valid capture target");

        // A pet riding a vehicle must still serialize with its id instead of producing empty NBT.
        var boat = helper.spawn(EntityTypes.OAK_BOAT, 4, 1, 0);
        helper.assertTrue(wolf.startRiding(boat, true, false), "Wolf failed to board test boat");
        CompoundTag passengerTag = NetItem.getNBTfromEntity(wolf);
        helper.assertTrue(passengerTag != null && "minecraft:wolf".equals(NetItem.getEntityID(passengerTag)),
                "Passenger pet serialization lost its entity id");
        helper.succeed();
    }
}
