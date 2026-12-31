package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.client.compass.CompassPacket;
import com.github.yzqdev.pethome.compass.CompassQuery;
import com.github.yzqdev.pethome.enchantment.tick.TetheredTeleport;
import com.github.yzqdev.pethome.pet.PetResidence;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.pet.lifecycle.PetRecordMaintenance;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.recall.ChunkLoader;
import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.recall.RecallBudget;
import com.github.yzqdev.pethome.recall.SafePetPlacement;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.server.block.DrumBlock;
import com.github.yzqdev.pethome.server.block.DrumBlockEntity;
import com.github.yzqdev.pethome.server.block.WaywardLanternBlockEntity;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** 共享两端 GameTest，所有操作都使用当前测试世界内的宠物。 */
final class PetTravelGameTests {
    static void residence(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        wolf.tame(player);
        ((IComandableMob) wolf).setCommand(2);
        var bed = wolf.blockPosition();
        TameableUtils.setPetBedPos(wolf, bed);
        TameableUtils.setPetBedDimension(wolf, level.dimension().toString());
        PetLifecycleService.onJoin(wolf);
        var expected = GlobalPos.of(level.dimension(), bed);
        var data = PHWorldData.get(level);
        var id = PetIdentity.getPetId(wolf);
        var old = data.getPetRecord(id);
        helper.assertTrue(old.command() == 2 && expected.equals(old.home().orElse(null)), "Legacy home not indexed");
        var encoded = PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        var copy = PHWorldData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        helper.assertTrue(old.equals(copy.getPetRecord(id)), "Home and command not saved");
        var filled = NetItem.prepareCapture(player, wolf);
        var entityId = wolf.getUUID();
        PetLifecycleService.onPetCapturedByNet(wolf, player);
        wolf.discard();
        helper.assertTrue(!filled.isEmpty() && data.getPetRecord(id).home().equals(old.home()), "Capture lost home");
        helper.assertTrue(NetItem.releaseAt(filled, level, bed.below()), "Release failed");
        var released = (LivingEntity) level.getEntity(entityId);
        helper.assertTrue(PetResidence.command(released) == 1 && !TameableUtils.shouldUnloadToLantern(released)
                && id.equals(PetIdentity.getPetId(released)) && expected.equals(PetResidence.home(released, null).orElse(null)),
                "Released pet left, lost identity or lost its home");
        helper.succeed();
    }

    private static ServerPlayer owner(GameTestHelper helper) {
        var level = helper.getLevel();
        return new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "traveler"),
                ClientInformation.createDefault()) {
            @Override public void sendSystemMessage(Component message, boolean overlay) {}
        };
    }

    static void drumRedstone(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = owner(helper);
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var other = helper.spawn(EntityTypes.WOLF, 0, 1, 1);
        wolf.tame(player);
        other.tame(owner(helper));
        for (var pet : List.of(wolf, other)) ((IComandableMob) pet).setCommand(2);

        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var drum = block("drum");
        var state = drum.defaultBlockState().setValue(DrumBlock.COMMAND, 1);
        level.setBlockAndUpdate(pos, state);
        drum.setPlacedBy(level, pos, state, player, ItemStack.EMPTY);
        var saved = level.getBlockEntity(pos).saveWithoutMetadata(level.registryAccess());
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos, state);
        var loaded = (DrumBlockEntity) level.getBlockEntity(pos);
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertTrue(player.getUUID().equals(loaded.getPlacerUUID()), "Drum lost placer after reload");

        level.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(level.getBlockState(pos).getValue(DrumBlock.POWERED), "Drum ignored redstone power");
        helper.assertTrue(wolf.isOrderedToSit() && ((IComandableMob) wolf).getCommand() == 1,
                "Powered drum ignored the placer's pet");
        helper.assertTrue(((IComandableMob) other).getCommand() == 2, "Powered drum commanded another player's pet");
        ((IComandableMob) wolf).setCommand(2);
        level.removeBlock(pos.above(), false);
        helper.assertTrue(!level.getBlockState(pos).getValue(DrumBlock.POWERED)
                && ((IComandableMob) wolf).getCommand() == 2, "Drum did not reset on falling edge");
        helper.succeed();
    }

    static void whistle(GameTestHelper helper) {
        var player = owner(helper);
        var level = helper.getLevel();
        var destination = helper.absolutePos(new BlockPos(1, 1, 1));
        player.setPos(Vec3.atBottomCenterOf(destination));
        var follower = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var staying = helper.spawn(EntityTypes.WOLF, 0, 1, 1);
        var roaming = helper.spawn(EntityTypes.WOLF, 1, 1, 0);
        var foreign = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        foreign.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        ((IComandableMob) foreign).setCommand(2);
        for (var wolf : List.of(staying, roaming, follower)) {
            wolf.tame(player);
            ((IComandableMob) wolf).setCommand(wolf == staying ? 1 : wolf == roaming ? 0 : 2);
            PetLifecycleService.onJoin(wolf);
        }
        level.setBlockAndUpdate(destination.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(destination, Blocks.AIR.defaultBlockState());
        helper.assertTrue(TameableUtils.shouldUnloadToLantern(follower), "Setup: pet is not following");
        helper.assertTrue(!player.isSpectator() && player.isAlive(), "Setup: inactive owner");
        helper.assertTrue(SafePetPlacement.safe(helper.getLevel(), follower, player.blockPosition()),
                "Setup: obstructed landing at " + player.blockPosition() + " expected " + destination
                        + " floor=" + level.getBlockState(player.blockPosition().below())
                        + " feet=" + level.getBlockState(player.blockPosition())
                        + " occupied=" + level.getEntities(follower, follower.getDimensions(follower.getPose()).makeBoundingBox(player.position())));
        helper.assertTrue(helper.getLevel().getEntity(follower.getUUID()) == follower, "Setup: follower not tracked");
        Vec3 a = staying.position(), b = roaming.position(), d = foreign.position();
        PetRecallService.recallAllPets(player);
        helper.assertTrue(a.equals(staying.position()) && b.equals(roaming.position()) && d.equals(foreign.position()),
                "Whistle gathered a non-follower or foreign pet");
        helper.assertTrue(follower.distanceToSqr(player) < 1, "Whistle failed to gather follower: " + follower.position() + " owner " + player.position()
                + " queued=" + PHWorldData.get(helper.getLevel()).recalls().contains(PetIdentity.getPetId(follower)));
        player.setPos(player.position().add(300, 0, 0));
        var original = follower.position();
        PetRecallService.recallAllPets(player);
        var data = PHWorldData.get(helper.getLevel());
        helper.assertTrue(follower.position().equals(original) && !data.recalls().contains(PetIdentity.getPetId(follower)),
                "Default whistle exceeded range");
        helper.succeed();
    }

    static void landing(GameTestHelper helper) {
        var level = helper.getLevel();
        var wolf = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(1, 0, 1, Blocks.MAGMA_BLOCK);
        helper.assertTrue(!SafePetPlacement.safe(level, wolf, pos), "Magma floor");
        helper.setBlock(1, 0, 1, Blocks.STONE);
        helper.setBlock(1, 1, 1, Blocks.STONE);
        helper.assertTrue(!SafePetPlacement.safe(level, wolf, pos), "Solid wall");
        helper.setBlock(1, 1, 1, Blocks.WATER);
        var axolotl = helper.spawn(EntityTypes.AXOLOTL, 0, 1, 0);
        helper.assertTrue(!SafePetPlacement.safe(level, wolf, pos) && SafePetPlacement.safe(level, axolotl, pos),
                "Aquatic landing");
        helper.setBlock(1, 1, 1, Blocks.AIR);
        helper.assertTrue(SafePetPlacement.safe(level, wolf, pos) && !SafePetPlacement.safe(level, axolotl, pos),
                "Dry landing");
        helper.spawn(EntityTypes.CAT, 1, 1, 1);
        helper.assertTrue(!SafePetPlacement.safe(level, wolf, pos), "Occupied landing");
        helper.succeed();
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("pet_home", name));
    }

    private static WaywardLanternBlockEntity place(GameTestHelper helper, BlockPos pos, ServerPlayer player) {
        var level = helper.getLevel();
        var block = block("wayward_lantern");
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, player, ItemStack.EMPTY);
        return (WaywardLanternBlockEntity) level.getBlockEntity(pos);
    }

    static void lanternOwner(GameTestHelper helper) {
        var owner = owner(helper);
        var other = owner(helper);
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var state = block("wayward_lantern").defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var lamp = (WaywardLanternBlockEntity) level.getBlockEntity(pos);
        var legacy = new CompoundTag();
        legacy.putInt("CheckAgainIn", 24);
        lamp.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), legacy));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        state.useWithoutItem(level, other, hit);
        helper.assertTrue(lamp.owner() == null && lamp.lamp() == null, "Legacy lamp automatically claimed");
        owner.setShiftKeyDown(true);
        state.useWithoutItem(level, owner, hit);
        helper.assertTrue(owner.getUUID().equals(lamp.owner()) && lamp.lamp() != null, "Claim failed");
        other.setShiftKeyDown(true);
        state.useWithoutItem(level, other, hit);
        helper.assertTrue(owner.getUUID().equals(lamp.owner()), "Claim stolen");
        var saved = lamp.saveWithoutMetadata(level.registryAccess());
        var token = lamp.lamp();
        level.removeBlock(pos, false);
        helper.assertTrue(lamp.lamp() == null, "Broken lamp still registered");
        level.setBlockAndUpdate(pos, state);
        var loaded = (WaywardLanternBlockEntity) level.getBlockEntity(pos);
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertTrue(owner.getUUID().equals(loaded.owner()) && loaded.lamp() != null && token != loaded.lamp(),
                "Lamp reload lost owner or reused token");
        helper.succeed();
    }

    private static LivingEntity lostWolf(GameTestHelper helper, ServerPlayer player, BlockPos start, BlockPos bed) {
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        wolf.setPos(Vec3.atBottomCenterOf(start));
        wolf.tame(player);
        ((IComandableMob) wolf).setCommand(2);
        if (bed != null) TameableUtils.setPetBedPos(wolf, bed);
        PetLifecycleService.onJoin(wolf);
        PetLifecycleService.onLeave(wolf);
        var data = PHWorldData.get(helper.getLevel());
        var lost = data.getLanternRequest(wolf.getUUID());
        PetLifecycleService.onJoin(wolf);
        helper.assertTrue(lost != null && data.getLanternRequest(wolf.getUUID()) == lost, "Join lost pending rescue");
        return wolf;
    }

    static void lanternRescue(GameTestHelper helper) {
        var owner = owner(helper);
        var other = owner(helper);
        var level = helper.getLevel();
        var data = PHWorldData.get(level);
        var service = data.lanternService();
        var bed = helper.absolutePos(new BlockPos(1, 1, 1)).above(24);
        var distant = bed.above(20);
        var start = bed.above(36);
        long now = level.getGameTime();
        owner.setPos(Vec3.atCenterOf(bed));
        other.setPos(owner.position());
        var power = bed.west().above();
        try {
            level.setBlockAndUpdate(bed.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(bed.north().below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(bed, block("pet_bed_white").defaultBlockState());
            level.setBlockAndUpdate(distant, block("pet_bed_white").defaultBlockState());
            place(helper, bed.west(), owner);
            var lamp = place(helper, bed.east(), owner);
            level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(bed.east().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            var wolf = lostWolf(helper, owner, start, bed);
            var remote = lostWolf(helper, owner, start, distant);
            var foreign = lostWolf(helper, other, start, bed);
            var unbound = lostWolf(helper, owner, start, null);
            var lost = data.getLanternRequest(wolf.getUUID());
            data.setRescuePaused(lost, true);
            var copy = PHWorldData.CODEC.parse(NbtOps.INSTANCE,
                    PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
            helper.assertTrue(copy.getLanternRequest(wolf.getUUID()).isPaused()
                    && copy.findPetByEntity(wolf.getUUID()).petId().equals(PetIdentity.getPetId(wolf)), "Rescue state not saved");
            helper.assertTrue(service.interact(owner, lamp.lamp(), data, true).equals("paused"), "Ignored redstone");
            for (int t = 0; t <= 110; t += 10) service.sample(owner, data, now + t);
            level.removeBlock(power, false);
            level.removeBlock(bed.east().above(), false);
            for (int t = 120; t <= 230; t += 10) {
                service.sample(other, data, now + t);
                service.sample(owner, data, now + t);
            }
            helper.assertTrue(wolf.blockPosition().equals(start), "Paused pet moved");
            data.setRescuePaused(lost, false);
            owner.setPos(Vec3.atCenterOf(bed.above(40)));
            service.sample(owner, data, now + 240);
            owner.setPos(Vec3.atCenterOf(bed));
            for (int t = 250; t < 350; t += 10) service.sample(owner, data, now + t);
            helper.assertTrue(wolf.blockPosition().equals(start), "Ignored owner delay");
            service.sample(owner, data, now + 350);
            helper.assertTrue(wolf.blockPosition().distSqr(bed) < 10 && PetResidence.command(wolf) == 1
                    && data.getLanternRequest(wolf.getUUID()) == null, "Bed rescue failed at " + wolf.blockPosition()
                    + " expected " + bed + " retry " + lost.retryAfter());
            helper.assertTrue(foreign.blockPosition().equals(start) && remote.blockPosition().equals(start)
                    && unbound.blockPosition().equals(start), "Wrong pet or base");
            helper.assertTrue(service.interact(owner, lamp.lamp(), data, true).equals("manual"), "Manual rescue not armed");
            level.setBlockAndUpdate(bed.south().below(), Blocks.STONE.defaultBlockState());
            service.sample(owner, data, now + 400);
            helper.assertTrue(unbound.blockPosition().distSqr(bed) < 10 && PetResidence.command(unbound) == 1
                    && remote.blockPosition().equals(start) && data.getLanternRequestsFor(owner.getUUID()).size() == 1,
                    "Manual rescue stole a bound pet or missed an unbound pet");
            PetLifecycleService.onLeave(unbound);
            helper.assertTrue(data.getLanternRequest(unbound.getUUID()) == null, "Stationary pet marked lost");
            for (var pet : List.of(wolf, remote, foreign, unbound)) {
                data.removePetRecord(PetIdentity.getPetId(pet));
                pet.discard();
            }
        } finally {
            for (var pos : List.of(power, bed.east().above(), bed, distant, bed.west(), bed.east(),
                    bed.below(), bed.south().below(), bed.north().below())) level.removeBlock(pos, false);
        }
        helper.succeed();
    }

    /** 实际等待远端测试区块卸载、保存，再经异步地形探测和临时票据把实体读回来。 */
    static void remoteRescue(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = owner(helper);
        var bed = helper.absolutePos(new BlockPos(1, 1, 1)).above(16);
        var source = bed.offset(1024, 0, 0);
        var data = PHWorldData.get(level);
        var service = data.lanternService();
        player.setPos(Vec3.atCenterOf(bed));
        level.setBlockAndUpdate(bed, block("pet_bed_white").defaultBlockState());
        level.setBlockAndUpdate(bed.north().below(), Blocks.STONE.defaultBlockState());
        place(helper, bed.south(), player);
        // 在隔离测试世界预生成远端地形，召回阶段必须经过磁盘探测。
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) level.getChunkAt(source.offset(dx * 16, 0, dz * 16));
        }
        ChunkLoader.refresh(level, source, 0);
        helper.runAfterDelay(1, new Runnable() {
            UUID entityId;
            UUID petId;
            long unloadedAt = -1;
            long probeAt = -1;

            // GameTestServer 不按 20 TPS 限速，异步 IO 可能跨越数百个测试刻。
            @Override
            public void run() {
                if (!step()) helper.runAfterDelay(1, this::run);
            }

            boolean step() {
                long now = level.getGameTime();
                long tick = helper.getTick();
                if (entityId == null) {
                    helper.assertTrue(tick < 3000, "Source never started ticking");
                    if (!level.isPositionEntityTicking(source)) {
                        if (tick % 20 == 0) ChunkLoader.refresh(level, source, 0);
                        return false;
                    }
                    var pet = EntityTypes.WOLF.create(level, EntitySpawnReason.COMMAND);
                    pet.setPos(Vec3.atCenterOf(source));
                    pet.setNoGravity(true);
                    pet.setNoAi(true);
                    pet.tame(player);
                    ((IComandableMob) pet).setCommand(2);
                    TameableUtils.setPetBedPos(pet, bed);
                    helper.assertTrue(level.addFreshEntity(pet), "Failed to add remote pet");
                    entityId = pet.getUUID();
                    petId = PetIdentity.getPetId(pet);
                    return false;
                }
                if (unloadedAt < 0) {
                    helper.assertTrue(tick < 4000, "Source never unloaded");
                    if (level.getEntity(entityId) != null || level.hasChunkAt(source)
                            || level.areEntitiesLoaded(ChunkPos.pack(source))) return false;
                    helper.assertTrue(data.getLanternRequest(entityId) != null, "Unload callback missed a following pet");
                    unloadedAt = tick;
                    return false;
                }
                if (tick - unloadedAt < 10) return false;
                if (level.getEntity(entityId) == null) {
                    if (probeAt < 0) probeAt = tick;
                    helper.assertTrue(tick - probeAt < 7000, "Source ticket failed to load pet");
                    var result = data.budget().request(level, source, now, 4);
                    helper.assertTrue(result != RecallBudget.Result.MISSING, "Saved source failed asynchronous probe");
                    return false;
                }
                helper.assertTrue(probeAt >= 0 && data.getLanternRequest(entityId) != null, "Ticket join dropped rescue");
                for (int t = 0; t <= 100; t += 10) service.sample(player, data, now + t);
                var pet = (LivingEntity) level.getEntity(entityId);
                helper.assertTrue(pet != null && pet.blockPosition().distSqr(bed) < 9
                        && petId.equals(PetIdentity.getPetId(pet)) && PetResidence.command(pet) == 1
                        && data.getLanternRequest(entityId) == null, "Remote recovery failed");
                pet.discard();
                data.removePetRecord(petId);
                for (var pos : List.of(bed, bed.south(), bed.north().below())) level.removeBlock(pos, false);
                helper.succeed();
                return true;
            }
        });
    }

    static void compassRescue(GameTestHelper helper) {
        var owner = owner(helper);
        var level = helper.getLevel();
        var bed = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(bed, block("pet_bed_white").defaultBlockState());
        owner.setPos(Vec3.atCenterOf(bed));
        var wolf = lostWolf(helper, owner, bed.above(16), bed);
        var data = PHWorldData.get(level);
        var lost = data.getLanternRequest(wolf.getUUID());
        var record = data.findPetByEntity(wolf.getUUID());
        var views = List.of(new PetRecordMaintenance.View(record, null));
        String dim = level.dimension().identifier().toString();
        var packet = CompassQuery.build(owner, views, false);
        var entry = CompassPacket.parse(packet, dim).entries().getFirst();
        helper.assertTrue(entry.lost() && entry.rescue().equals("waiting") && !entry.stale()
                && entry.home() != null && entry.home().dim().equals(dim) && entry.home().x() == bed.getX()
                && entry.cmd() == 2 && !entry.loaded(), "Missing home or last command");
        var other = owner(helper);
        helper.assertTrue(CompassQuery.build(other, views, false).getIntOr("Count", -1) == 0, "Leaked another owner's home");
        data.setRescuePaused(lost, true);
        packet = CompassQuery.build(owner, views, true);
        helper.assertTrue(CompassPacket.parse(packet, dim).entries().getFirst().rescue().equals("paused"), "Missing pause");
        data.setRescuePaused(lost, false);
        lost.backOff(level.getGameTime());
        packet = CompassQuery.build(owner, views, true);
        helper.assertTrue(CompassPacket.parse(packet, dim).entries().getFirst().retrySeconds() == 30, "Missing retry");
        var legacy = new CompoundTag();
        legacy.putInt("Count", 1);
        var old = new CompoundTag();
        old.putBoolean("Alive", true);
        old.putString("PetId", record.petId().toString());
        legacy.put("Pet0", old);
        entry = CompassPacket.parse(legacy, dim).entries().getFirst();
        helper.assertTrue(!entry.lost() && entry.home() == null && entry.cmd() == -1
                && entry.petId().equals(record.petId()), "Legacy packet defaults");
        PetLifecycleService.transfer(wolf, other.getUUID());
        helper.assertTrue(data.getLanternRequest(wolf.getUUID()) == null, "Old owner kept the rescue");
        wolf.discard();
        data.removePetRecord(record.petId());
        helper.succeed();
    }

    static void noRespawn(GameTestHelper helper) {
        var config = PlatformServices.get().config();
        helper.assertTrue(!config.petBedRespawns() && !config.petCompassTeleportPlayerToPet()
                && !config.petCompassTeleportPetToPlayer() && config.recallSettings().whistleRange() == 32
                && !config.recallSettings().lanternCrossDimension(), "Hardcore preset did not apply");
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        wolf.tame(owner(helper));
        TameableUtils.setPetBedPos(wolf, wolf.blockPosition());
        PetLifecycleService.onJoin(wolf);
        var data = PHWorldData.get(helper.getLevel());
        var id = PetIdentity.getPetId(wolf);
        helper.assertTrue(data.getPetRecord(id).home().isPresent(), "Disabled respawn prevented home registration");
        PetLifecycleService.onPetDeath(wolf);
        helper.assertTrue(data.getPetRecord(id) == null && !data.hasRespawnRequestFor(wolf.getUUID()),
                "Disabled respawn still queued a pet");
        wolf.discard();
    }

    static void tetheredTravel(GameTestHelper helper) {
        var owner = owner(helper);
        var level = helper.getLevel();
        var data = PHWorldData.get(level);
        long now = level.getGameTime();
        var origin = helper.absolutePos(new BlockPos(1, 1, 1));
        var destination = origin.above(16);
        var start = origin.above(5);
        owner.setPos(Vec3.atCenterOf(origin));
        var follower = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        var sitter = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        for (var pet : List.of(follower, sitter)) {
            pet.tame(owner);
            pet.setPos(Vec3.atCenterOf(start));
            ((IComandableMob) pet).setCommand(pet == follower ? 2 : 1);
            PetMechanicsGameTests.enchant(pet, PHEnchantments.TETHERED_TELEPORT, 1);
            PetLifecycleService.onJoin(pet);
        }
        try {
            level.setBlockAndUpdate(origin.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(destination.below(), Blocks.STONE.defaultBlockState());
            TetheredTeleport.teleportNearbyPets(owner, owner.position(), level);
            helper.assertTrue(!data.followers().isEmpty(), "Follow request missing");
            data.followers().tick(id -> owner, data, now);
            helper.assertTrue(follower.blockPosition().equals(start), "Cancelled teleport gathered pets");
            TetheredTeleport.teleportNearbyPets(owner, owner.position(), level);
            owner.setPos(Vec3.atCenterOf(destination));
            data.followers().tick(id -> owner, data, now + 1);
            helper.assertTrue(follower.blockPosition().equals(destination) && sitter.blockPosition().equals(start)
                    && data.followers().isEmpty(), "Tethered teleport ignored command or landing");
        } finally {
            level.removeBlock(destination.below(), false);
            for (var pet : List.of(follower, sitter)) {
                data.removePetRecord(PetIdentity.getPetId(pet));
                pet.discard();
            }
        }
        helper.succeed();
    }

    static void recallBudget(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = helper.absolutePos(new BlockPos(1, 1, 1));
        var second = first.east(16);
        level.getChunkAt(second);
        var budget = new RecallBudget();
        long now = level.getGameTime();
        helper.assertTrue(budget.tryMove(now, 2) && budget.tryMove(now, 2)
                && !budget.tryMove(now, 2) && budget.tryMove(now + 1, 2), "Per-tick transfer limit");
        now++;
        helper.assertTrue(budget.request(level, first, now, 1) == RecallBudget.Result.WAITING
                && budget.request(level, first.above(), now, 1) == RecallBudget.Result.WAITING,
                "Duplicate source did not reuse its ticket");
        helper.assertTrue(budget.request(level, second, now + ChunkLoader.REFRESH_INTERVAL + 1, 1)
                == RecallBudget.Result.BUSY, "Freed a slot before its ticket expired");
        helper.assertTrue(budget.request(level, second, now + ChunkLoader.TICKET_LIFETIME, 1)
                == RecallBudget.Result.WAITING, "Expired slot blocked other owners");
        helper.succeed();
    }

    static void crossRescue(GameTestHelper helper) {
        var source = helper.getLevel().getServer().getLevel(Level.END);
        var start = new BlockPos(128, 160, 128);
        source.getChunkAt(start);
        ChunkLoader.refresh(source, start, 0);
        helper.runAfterDelay(1, new Runnable() {
            @Override
            public void run() {
                if (source.isPositionEntityTicking(start)) {
                    rescueFromEnd(helper, source, start);
                } else {
                    if (helper.getTick() % 20 == 0) ChunkLoader.refresh(source, start, 0);
                    helper.runAfterDelay(1, this::run);
                }
            }
        });
    }

    private static void rescueFromEnd(GameTestHelper helper, ServerLevel source, BlockPos start) {
        var level = helper.getLevel();
        var owner = owner(helper);
        var data = PHWorldData.get(level);
        var service = data.lanternService();
        var bed = helper.absolutePos(new BlockPos(1, 1, 1)).above(26);
        var floor = bed.north().below();
        var power = bed.south().above();
        owner.setPos(Vec3.atCenterOf(bed));
        var wolf = EntityTypes.WOLF.create(source, EntitySpawnReason.COMMAND);
        wolf.tame(owner);
        wolf.setPos(Vec3.atCenterOf(start));
        ((IComandableMob) wolf).setCommand(2);
        TameableUtils.setPetBedPos(wolf, bed);
        TameableUtils.setPetBedDimension(wolf, level.dimension().identifier().toString());
        helper.assertTrue(source.addFreshEntity(wolf), "Foreign dimension pet missing");
        var petId = PetIdentity.getPetId(wolf);
        try {
            level.setBlockAndUpdate(bed, block("pet_bed_white").defaultBlockState());
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            place(helper, bed.south(), owner);
            PetLifecycleService.onLeave(wolf);
            var lost = data.getLanternRequest(wolf.getUUID());
            helper.assertTrue(lost != null && lost.getDimensionKey() == Level.END, "Wrong source dimension");
            long now = level.getGameTime();
            for (int t = 0; t < 100; t += 10) service.sample(owner, data, now + t);
            int limit = PlatformServices.get().config().recallSettings().recallTransfersPerTick();
            for (int i = 0; i < limit; i++) data.budget().tryMove(now + 100, limit);
            service.sample(owner, data, now + 100);
            helper.assertTrue(service.working(lost) && source.getEntity(wolf.getUUID()) == wolf, "Bypassed move cap");
            level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
            service.advance(owner, data, now + 101);
            helper.assertTrue(!service.working(lost) && data.getLanternRequest(wolf.getUUID()) == lost
                    && source.getEntity(wolf.getUUID()) == wolf, "Redstone failed to interrupt a pending rescue");
            level.removeBlock(power, false);
            for (int t = 110; t <= 250; t += 10) service.sample(owner, data, now + t);
            var arrived = (LivingEntity) level.getEntity(wolf.getUUID());
            helper.assertTrue(arrived != null && source.getEntity(wolf.getUUID()) == null
                    && arrived.blockPosition().distSqr(bed) < 9 && petId.equals(PetIdentity.getPetId(arrived))
                    && TameableUtils.isPetOf(owner, arrived) && PetResidence.command(arrived) == 1
                    && data.getLanternRequest(wolf.getUUID()) == null, "Cross-dimensional rescue lost or duplicated the pet");
        } finally {
            for (var pos : List.of(bed, floor, bed.south(), power)) level.removeBlock(pos, false);
            var pet = level.getEntityInAnyDimension(wolf.getUUID());
            if (pet != null) pet.discard();
            data.removePetRecord(petId);
        }
        helper.succeed();
    }
}
