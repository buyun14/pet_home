package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.registry.PHBlockRegistry;
import com.github.yzqdev.pethome.registry.PHDataComponents;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.storage.LanternRequest;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.util.CitadelEntityData;
import com.github.yzqdev.pethome.util.PHAttachments;
import com.github.yzqdev.pethome.util.TameableUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public class FabricGameTests {
    @GameTest(maxTicks = 12000)
    public void crossRescue(GameTestHelper helper) {
        PetTravelGameTests.crossRescue(helper);
    }

    @GameTest
    public void drumRedstone(GameTestHelper helper) {
        PetTravelGameTests.drumRedstone(helper);
    }

    @GameTest
    public void recallBudget(GameTestHelper helper) {
        PetTravelGameTests.recallBudget(helper);
    }

    @GameTest
    public void tetheredTravel(GameTestHelper helper) {
        PetTravelGameTests.tetheredTravel(helper);
    }

    @GameTest
    public void compassRescue(GameTestHelper helper) {
        PetTravelGameTests.compassRescue(helper);
    }

    @GameTest(maxTicks = 12000)
    public void remoteRescue(GameTestHelper helper) {
        PetTravelGameTests.remoteRescue(helper);
    }

    @GameTest
    public void lanternRescue(GameTestHelper helper) {
        PetTravelGameTests.lanternRescue(helper);
    }

    @GameTest
    public void lanternOwner(GameTestHelper helper) {
        PetTravelGameTests.lanternOwner(helper);
    }

    @GameTest
    public void landing(GameTestHelper helper) {
        PetTravelGameTests.landing(helper);
    }

    @GameTest
    public void whistle(GameTestHelper helper) {
        PetTravelGameTests.whistle(helper);
    }

    @GameTest
    public void residence(GameTestHelper helper) {
        PetTravelGameTests.residence(helper);
    }

    @GameTest
    public void mechanicsCarrot(GameTestHelper helper) {
        PetMechanicsGameTests.carrot(helper, (player, target) -> UseEntityCallback.EVENT.invoker()
                .interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, target, null));
    }

    @GameTest
    public void mechanicsOwnership(GameTestHelper helper) {
        PetMechanicsGameTests.ownership(helper, (player, target) -> UseEntityCallback.EVENT.invoker()
                .interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, target, null));
    }

    @GameTest
    public void mechanicsExperience(GameTestHelper helper) {
        PetMechanicsGameTests.experience(helper);
    }

    @GameTest
    public void mechanicsShield(GameTestHelper helper) {
        PetMechanicsGameTests.shield(helper);
    }

    @GameTest
    public void mechanicsCounterattack(GameTestHelper helper) {
        PetMechanicsGameTests.counterattack(helper);
    }

    @GameTest
    public void mechanicsShare(GameTestHelper helper) {
        PetMechanicsGameTests.share(helper);
    }

    @GameTest
    public void mechanicsBlight(GameTestHelper helper) {
        PetMechanicsGameTests.blight(helper);
    }

    @GameTest
    public void mechanicsLoot(GameTestHelper helper) {
        PetMechanicsGameTests.loot(helper);
    }

    @GameTest
    public void mechanicsCapture(GameTestHelper helper) {
        PetMechanicsGameTests.capture(helper);
    }

    @GameTest
    public void attachments(GameTestHelper helper) {
        var level = helper.getLevel();
        var wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.EVENT);
        PetEnchantmentService.lookup(wolf);
        helper.assertTrue(wolf.getAttached(PHAttachments.PETHOME_DATA) == null
                && wolf.getAttached(PHAttachments.ENCHANT_CACHE) == null, "Empty query allocated pet data");

        // 直接使用历史 NBT 键构造样本，避免写入和读取同时改名时误通过。
        var legacy = new CompoundTag();
        legacy.putInt("PetHealingAuraTime", -42);
        legacy.putInt("PetFrozenTime", 31);
        legacy.putString("PetId", "12000000-4321-4321-4321-000000000001");
        legacy.putString("UnknownField", "keep");
        legacy.put("StoredPetEnchantments", new ListTag());
        CitadelEntityData.setCitadelTag(wolf, legacy);
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        wolf.saveWithoutId(output);
        var saved = output.buildResult();
        var loaded = EntityTypes.WOLF.create(level, EntitySpawnReason.EVENT);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        loaded.setPos(helper.absoluteVec(new Vec3(1, 1, 1)));
        helper.assertTrue(level.addFreshEntity(loaded), "Loaded pet did not join level");
        helper.assertTrue(TameableUtils.getHealingAuraTime(loaded) == -42 && TameableUtils.getFrozenTime(loaded) == 31,
                "Legacy timers not migrated");
        PetEnchantmentService.lookup(loaded);
        var next = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        loaded.saveWithoutId(next);
        var data = next.buildResult().getCompoundOrEmpty("fabric:attachments");
        var tag = data.getCompoundOrEmpty("pet_home:pet_home_entity_data");
        helper.assertTrue(!tag.contains("PetHealingAuraTime") && !tag.contains("PetFrozenTime")
                && tag.getStringOr("PetId", "").equals("12000000-4321-4321-4321-000000000001")
                && tag.getStringOr("UnknownField", "").equals("keep"), "Legacy pet data corrupted");
        helper.assertTrue(data.getIntOr("pet_home:pet_healing_aura_time", 0) == -42
                && data.getIntOr("pet_home:pet_frozen_time", 0) == 31
                && !data.contains("pet_home:pet_enchant_cache"), "Attachment names or persistence changed");
        helper.succeed();
    }

    @GameTest
    public void captureOnlyByOwner(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        var pet = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        pet.tame(owner);
        var hand = InteractionHand.MAIN_HAND;
        stranger.setItemInHand(hand, new ItemStack(PHItemRegistry.NET_ITEM));
        var use = UseEntityCallback.EVENT.invoker();
        use.interact(stranger, level, hand, pet, null);
        helper.assertTrue(pet.isAlive() && stranger.getItemInHand(hand).is(PHItemRegistry.NET_ITEM),
                "Stranger captured a pet");
        owner.setItemInHand(hand, new ItemStack(PHItemRegistry.NET_ITEM));
        var result = use.interact(owner, level, hand, pet, null);
        helper.assertTrue(result == InteractionResult.SUCCESS && pet.isRemoved()
                && NetItem.containsEntity(owner.getItemInHand(hand)), "Owner capture failed");
        helper.succeed();
    }

    @GameTest
    public void callbacks(GameTestHelper helper) {
        var level = helper.getLevel();
        var items = PlatformServices.get().registry();
        helper.assertTrue(items.filledNet() == PHItemRegistry.NET_HAS_ITEM
                && items.entityHolder() == PHDataComponents.ENTITY_HOLDER, "Wrong registry bindings");
        var stack = new ItemStack(items.filledNet());
        stack.set(items.entityHolder(), new CompoundTag());
        var dropped = new ItemEntity(level, 0, level.getMinY() - 2, 0, stack);
        dropped.tick();
        helper.assertTrue(dropped.isAlive() && dropped.getAge() == -32768 && dropped.isInvulnerable()
                && dropped.isNoGravity() && dropped.getY() >= level.getMinY(), "Captured net lost drop protection");
        helper.assertTrue(PHBlockRegistry.DRUM.asItem() == PHBlockRegistry.DRUM_ITEM,
                "Block to item mapping missing");
        helper.assertTrue(PHBlockRegistry.PET_BED_BLOCKS.size() == 16, "Missing pet bed colors");
        helper.succeed();
    }

    @GameTest(maxTicks = 50)
    public void lifecycleAndDamage(GameTestHelper helper) {
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        wolf.tame(owner);
        var level = helper.getLevel();
        float health = wolf.getHealth();
        wolf.hurtServer(level, level.damageSources().playerAttack(owner), 2.0F);
        helper.assertTrue(wolf.getHealth() == health, "Owner damage was not blocked");
        wolf.hurtServer(level, level.damageSources().generic(), 2.0F);
        helper.assertTrue(wolf.getHealth() < health, "Unrelated damage was blocked");
        helper.runAfterDelay(22, () -> {
            UUID id = PetIdentity.getPetId(wolf);
            var data = PHWorldData.get(level);
            helper.assertTrue(id != null && data.getPetRecord(id) != null
                    && data.getPetRecord(id).ownerId().equals(owner.getUUID()), "Staggered record update missing");
            helper.succeed();
        });
    }

    @GameTest
    public void worldRoundTrip(GameTestHelper helper) throws IOException {
        var level = helper.getLevel();
        var server = level.getServer();
        var owner = UUID.randomUUID();
        var pet = UUID.randomUUID();
        Path dir = Files.createTempDirectory("pet-home-test-");
        Path file = Identifier.fromNamespaceAndPath("pet_home", "pet_home_world_data.dat").resolveAgainst(dir);
        try {
            try (var storage = new SavedDataStorage(dir, server.getFixerUpper(), level.registryAccess())) {
                var data = storage.computeIfAbsent(PHWorldData.TYPE);
                data.addLanternRequest(new LanternRequest(pet, "minecraft:wolf", owner,
                        BlockPos.ZERO, 123L, "legacy", "minecraft:the_nether"));
                storage.saveAndJoin();
            }
            helper.assertTrue(Files.isRegularFile(file), "Saved data ID changed");
            try (var storage = new SavedDataStorage(dir, server.getFixerUpper(), level.registryAccess())) {
                var data = storage.get(PHWorldData.TYPE);
                helper.assertTrue(data != null && data.getLanternRequestsFor(owner).size() == 1
                        && data.getLanternRequestsFor(owner).getFirst().getPetUUID().equals(pet),
                        "Lost lantern request after reopening storage");
            }
        } finally {
            Files.deleteIfExists(file);
            if (!file.getParent().equals(dir)) Files.deleteIfExists(file.getParent());
            Files.deleteIfExists(dir);
        }
        helper.succeed();
    }

    @GameTest
    public void entityMixins(GameTestHelper helper) {
        helper.spawn(EntityTypes.FROG, 0, 1, 0);
        helper.spawn(EntityTypes.AXOLOTL, 1, 1, 1);
        helper.spawn(EntityTypes.RABBIT, 2, 1, 1);
        helper.spawn(EntityTypes.FOX, 1, 1, 2);
        helper.spawn(EntityTypes.CAT, 0, 1, 2);
        var origin = helper.absoluteVec(Vec3.ZERO);
        helper.getLevel().explode(null, origin.x, origin.y, origin.z, 0.1F, Level.ExplosionInteraction.NONE);
        helper.runAfterDelay(3, helper::succeed);
    }

    @GameTest
    public void legacyConfig(GameTestHelper helper) throws IOException {
        var spec = PetHomeConfig.SPEC;
        var original = spec.getFile();
        var dir = Files.createTempDirectory("pet-home-config-");
        var legacy = dir.resolve("pet_home-common.toml");
        var current = dir.resolve("pet_home.toml");
        try {
            Files.writeString(legacy, """
                    teleportPlayerToPet = false
                    teleportPetToPlayer = true
                    pet_bed_respawns = false
                    """);
            spec.load(current);
            PetHomeConfig.refreshCachedValues();
            helper.assertTrue(!PetHomeConfig.petCompassTeleportPlayerToPet && PetHomeConfig.petCompassTeleportPetToPlayer
                    && !PetHomeConfig.petBedRespawns, "Legacy settings overwritten");
            helper.assertTrue(Files.isRegularFile(legacy) && Files.readString(current).contains("whistleRange = 128")
                    && !PetHomeConfig.recallSettings.whistleLoadChunks(), "Legacy migration lost defaults");

            Files.writeString(current, """
                    [general]
                    teleportPlayerToPet = true
                    teleportPetToPlayer = false
                    pet_bed_respawns = true
                    lanternOwnerRange = 19
                    """);
            spec.load(current);
            PetHomeConfig.refreshCachedValues();
            helper.assertTrue(PetHomeConfig.petCompassTeleportPlayerToPet && !PetHomeConfig.petCompassTeleportPetToPlayer
                    && PetHomeConfig.petBedRespawns && PetHomeConfig.recallSettings.lanternOwnerRange() == 19,
                    "Current file did not override legacy values");
            PetHomeConfig.applyPreset(com.github.yzqdev.pethome.recall.RecallSettings.Preset.HARDCORE);
            PetHomeConfig.refreshCachedValues();
            PetTravelGameTests.noRespawn(helper);
            helper.assertTrue(PetHomeConfig.recallSettings.lanternOwnerRange() == 19, "Preset touched unrelated settings");
        } finally {
            spec.load(original);
            PetHomeConfig.refreshCachedValues();
            Files.deleteIfExists(current);
            Files.deleteIfExists(legacy);
            Files.deleteIfExists(dir);
        }
        helper.succeed();
    }
}
