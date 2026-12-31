package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.network.PetCompassActionPacket;
import com.github.yzqdev.pethome.network.PetCompassDataPacket;
import com.github.yzqdev.pethome.network.PetCompassForgetRequest;
import com.github.yzqdev.pethome.network.PetCompassOpenPacket;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.registry.PHDataComponents;
import com.github.yzqdev.pethome.registry.PHEntityRegistry;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.util.CitadelEntityData;
import com.github.yzqdev.pethome.util.PHAttachments;
import com.github.yzqdev.pethome.util.TameableUtils;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

final class PlatformGameTests {
    static void attachments(GameTestHelper helper) {
        var level = helper.getLevel();
        var wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.EVENT);
        PetEnchantmentService.lookup(wolf);
        helper.assertTrue(wolf.getExistingDataOrNull(PHAttachments.PETHOME_DATA) == null
                && wolf.getExistingDataOrNull(PHAttachments.ENCHANT_CACHE) == null, "Empty query allocated pet data");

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
        helper.assertTrue(TameableUtils.getHealingAuraTime(loaded) == -42 && TameableUtils.getFrozenTime(loaded) == 31,
                "Legacy timers not migrated");
        PetEnchantmentService.lookup(loaded);
        var next = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        loaded.saveWithoutId(next);
        var data = next.buildResult().getCompoundOrEmpty("neoforge:attachments");
        var tag = data.getCompoundOrEmpty("pet_home:pet_home_entity_data").getCompoundOrEmpty("PetHomeData");
        helper.assertTrue(!tag.contains("PetHealingAuraTime") && !tag.contains("PetFrozenTime")
                && tag.getStringOr("PetId", "").equals("12000000-4321-4321-4321-000000000001")
                && tag.getStringOr("UnknownField", "").equals("keep"), "Legacy pet data corrupted");
        helper.assertTrue(data.getCompoundOrEmpty("pet_home:pet_healing_aura_time").getIntOr("value", 0) == -42
                && data.getCompoundOrEmpty("pet_home:pet_frozen_time").getIntOr("value", 0) == 31
                && !data.contains("pet_home:pet_enchant_cache"), "Attachment names or persistence changed");
        helper.succeed();
    }

    static void callbacks(GameTestHelper helper) {
        var level = helper.getLevel();
        var items = PlatformServices.get().registry();
        helper.assertTrue(items.filledNet() == PHItemRegistry.NET_HAS_ITEM.get()
                && items.entityHolder() == PHDataComponents.ENTITY_HOLDER.get(), "Wrong registry bindings");
        var stack = new ItemStack(items.filledNet());
        stack.set(items.entityHolder(), new CompoundTag());
        var dropped = new ItemEntity(level, 0, level.getMinY() - 2, 0, stack);
        dropped.tick();
        helper.assertTrue(dropped.isAlive() && dropped.getAge() == -32768 && dropped.isInvulnerable()
                && dropped.isNoGravity() && dropped.getY() >= level.getMinY(), "Captured net lost drop protection");
        var bubble = PHEntityRegistry.GIANT_BUBBLE.get().create(level, EntitySpawnReason.EVENT);
        helper.assertTrue(bubble != null && !bubble.shouldRiderSit(), "Bubble lost NeoForge rider hook");
        helper.succeed();
    }

    static void compassProtocol(GameTestHelper helper) {
        var action = new CompoundTag();
        action.putString("PetId", "12000000-4321-4321-4321-000000000001");
        var forget = action.copy();
        action.putString("Action", "to_player");
        var data = new CompoundTag();
        data.putBoolean("CfgToPet", true);
        data.putInt("Count", 0);
        checkPacket(helper, "pet_compass_open", PetCompassOpenPacket.STREAM_CODEC, PetCompassOpenPacket.INSTANCE, null);
        checkPacket(helper, "pet_compass_action", PetCompassActionPacket.STREAM_CODEC, new PetCompassActionPacket(action), action);
        checkPacket(helper, "pet_compass_forget", PetCompassForgetRequest.STREAM_CODEC, new PetCompassForgetRequest(forget), forget);
        checkPacket(helper, "pet_compass_data", PetCompassDataPacket.STREAM_CODEC, new PetCompassDataPacket(data), data);
        helper.succeed();
    }

    private static <T extends CustomPacketPayload> void checkPacket(GameTestHelper helper, String id,
            StreamCodec<FriendlyByteBuf, T> codec, T packet, CompoundTag legacyTag) {
        helper.assertTrue(packet.type().id().toString().equals("pet_home:" + id), "Wrong packet ID " + id);
        var expected = new FriendlyByteBuf(Unpooled.buffer());
        var actual = new FriendlyByteBuf(Unpooled.buffer());
        try {
            if (legacyTag != null) expected.writeNbt(legacyTag);
            codec.encode(actual, packet);
            helper.assertTrue(expected.equals(actual), "Packet wire format changed " + id);
            helper.assertTrue(codec.decode(expected).equals(packet) && !expected.isReadable(), "Cannot read old packet " + id);
        } finally {
            expected.release();
            actual.release();
        }
    }
}
