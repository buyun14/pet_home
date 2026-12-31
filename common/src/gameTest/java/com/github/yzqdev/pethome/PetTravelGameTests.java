package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.recall.SafePetPlacement;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import com.github.yzqdev.pethome.pet.PetResidence;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;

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
        for (var wolf : java.util.List.of(staying, roaming, follower)) {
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
}
