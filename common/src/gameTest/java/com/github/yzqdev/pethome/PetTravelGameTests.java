package com.github.yzqdev.pethome;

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
}
