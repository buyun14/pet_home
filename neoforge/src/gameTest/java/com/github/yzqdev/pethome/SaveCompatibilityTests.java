package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.RespawnRequest;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;

final class SaveCompatibilityTests {
    // Hand-written pre-container snapshot. Do not derive the fixture from the current codec.
    private static final String LEGACY = """
            {
              PetRecords: {
                "00000000-0000-0000-0000-000000000001": {
                  petId:"00000000-0000-0000-0000-000000000001", ownerId:"00000000-0000-0000-0000-000000000002",
                  entityType:"minecraft:wolf", displayName:"Wolf", dimension:"minecraft:overworld",
                  x:1, y:64, z:2, entityUuid:"00000000-0000-0000-0000-000000000003", lastKnownTime:24L, alive:0b
                }
              },
              RespawnList: [{
                entity_type:"minecraft:wolf", dimension:"minecraft:overworld",
                entity_data:{UUID:[I;0,0,0,3],extra:{unknown_field:7}}, bed_position:[I;1,64,2], timestamp:24L, nametag:"Wolf"
              }],
              LanternList: [{
                PetUUID:[I;0,0,0,4], EntityType:"minecraft:cat", OwnerUUID:[I;0,0,0,2],
                ChunkPosition:[I;8,64,2], Timestamp:20L
              }]
            }
            """;

    static void legacyWorldData(GameTestHelper helper) {
        CompoundTag tag;
        try {
            tag = TagParser.parseCompoundFully(LEGACY);
        } catch (CommandSyntaxException invalidFixture) {
            throw new AssertionError(invalidFixture);
        }
        helper.assertTrue(PHWorldData.TYPE.id().toString().equals("pet_home:pet_home_world_data"), "Save key changed");
        var world = PHWorldData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        var owner = new UUID(0, 2);
        var record = world.getPetRecord(new UUID(0, 1));
        helper.assertTrue(!record.alive() && !record.inBall() && record.ballUuid().isEmpty()
                && record.ballKind().equals("recall") && record.home().isEmpty() && record.command() == -1, "Legacy record defaults changed");
        helper.assertTrue(world.getPetRecordsFor(owner).contains(record), "Missing owner index");
        var lantern = world.getLanternRequestsFor(owner).getFirst();
        helper.assertTrue(lantern.getDimension().equals("minecraft:overworld"), "Old lantern dimension changed");
        var encoded = PHWorldData.CODEC.encodeStart(NbtOps.INSTANCE, world).getOrThrow();
        helper.assertTrue(tag.equals(encoded), "Old save fields changed: " + encoded);
        var entity = new UUID(0, 3);
        var bed = new BlockPos(1, 64, 2);
        var request = world.getRespawnRequestsFor(helper.getLevel().getServer().overworld(), bed).getFirst();
        world.setDirty(false);
        world.putPetRecord(record);
        helper.assertTrue(!world.isDirty() && world.hasRespawnRequestFor(entity), "Unchanged read/write dirtied data");
        var duplicate = new RespawnRequest(request.entityType(), request.dimension(), request.entityData().copy(),
                bed.above(), 25L, request.nametag());
        world.addRespawnRequest(duplicate);
        world.removeRespawnRequest(request);
        helper.assertTrue(world.hasRespawnRequestFor(entity), "Removed another bed's request");
        world.removeRespawnRequest(duplicate);
        helper.assertTrue(!world.hasRespawnRequestFor(entity), "Stale respawn index");
        helper.succeed();
    }
}
