package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.client.PetCompassScreen;
import com.github.yzqdev.pethome.client.compass.CompassListRenderer;
import com.github.yzqdev.pethome.client.compass.CompassMarker;
import com.github.yzqdev.pethome.client.compass.CompassPacket;
import com.github.yzqdev.pethome.client.gui.PetHomeConfigScreen;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

public class FabricClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        presets(context);
        compass(context);
    }

    private static void presets(ClientGameTestContext context) {
        context.setScreen(() -> new PetHomeConfigScreen(null));
        context.waitForScreen(PetHomeConfigScreen.class);
        var original = PetHomeConfig.recallSettings;
        boolean toPlayer = PetHomeConfig.petCompassTeleportPetToPlayer;
        boolean toPet = PetHomeConfig.petCompassTeleportPlayerToPet;
        boolean respawns = PetHomeConfig.petBedRespawns;
        try {
            context.clickScreenButton("config.pet_home.recall.presets");
            context.waitTicks(3);
            context.takeScreenshot("pet-home-presets");
            context.clickScreenButton("config.pet_home.recall.hardcore");
            context.waitForScreen(PetHomeConfigScreen.class);
            context.runOnClient(mc -> {
                PetHomeConfig.refreshCachedValues();
                if (PetHomeConfig.petCompassTeleportPetToPlayer || PetHomeConfig.petCompassTeleportPlayerToPet
                        || PetHomeConfig.recallSettings.whistleRange() != 32 || PetHomeConfig.petBedRespawns
                        || PetHomeConfig.recallSettings.lanternCrossDimension()) throw new AssertionError("Hardcore preset");
            });
        } finally {
            context.runOnClient(mc -> {
                PetHomeConfig.PET_COMPASS_TELEPORT_PLAYER_TO_PET.set(toPet);
                PetHomeConfig.PET_COMPASS_TELEPORT_PET_TO_PLAYER.set(toPlayer);
                PetHomeConfig.PET_BED_RESPAWNS.set(respawns);
                PetHomeConfig.WHISTLE_RANGE.set(original.whistleRange());
                PetHomeConfig.WHISTLE_LOAD_CHUNKS.set(original.whistleLoadChunks());
                PetHomeConfig.LANTERN_CROSS_DIMENSION.set(original.lanternCrossDimension());
                PetHomeConfig.refreshCachedValues();
            });
            context.setScreen(TitleScreen::new);
        }
        context.waitForScreen(TitleScreen.class);
    }

    private record TestPet(UUID id, UUID entityId) {}

    private static void compass(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            var pet = server.computeOnServer(mc -> {
                var player = mc.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                player.setItemInHand(InteractionHand.MAIN_HAND,
                        PlatformServices.get().registry().petCompass().getDefaultInstance());
                var wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.COMMAND);
                wolf.tame(player);
                wolf.setCustomName(Component.literal("Copper"));
                wolf.setPos(player.position().add(1, 15, 1));
                wolf.setNoGravity(true);
                wolf.setNoAi(true);
                ((IComandableMob) wolf).setCommand(2);
                var bed = player.blockPosition().above(5);
                level.setBlockAndUpdate(bed, BuiltInRegistries.BLOCK.getValue(
                        Identifier.fromNamespaceAndPath("pet_home", "pet_bed_white")).defaultBlockState());
                TameableUtils.setPetBedPos(wolf, bed);
                level.addFreshEntity(wolf);
                PetLifecycleService.onLeave(wolf);
                return new TestPet(PetIdentity.getPetId(wolf), wolf.getUUID());
            });
            context.waitFor(mc -> mc.player != null && mc.player.isHolding(PlatformServices.get().registry().petCompass()));
            context.runOnClient(mc -> CompassPacket.sendOpen());
            context.waitForScreen(PetCompassScreen.class);
            context.waitTicks(4);
            context.takeScreenshot("pet-home-compass");
            context.runOnClient(mc -> {
                var screen = (PetCompassScreen) mc.gui.screen();
                var layout = CompassListRenderer.layoutOf(screen.width, screen.height);
                // 名称、状态、位置、住所、指令共五行，操作区第一个按钮为追踪。
                screen.mouseClicked(new MouseButtonEvent(layout.listLeft() + 12, layout.listTop() + 73,
                        new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
            });
            context.waitFor(mc -> CompassMarker.tracks(pet.id()));
            context.runOnClient(mc -> CompassPacket.sendAction(pet.id(), "pause_rescue"));
            server.waitFor(mc -> {
                var lost = PHWorldData.get(mc.overworld()).getLanternRequest(pet.entityId());
                return lost != null && lost.isPaused();
            });
            context.runOnClient(mc -> CompassPacket.sendAction(pet.id(), "rescue"));
            server.waitFor(mc -> {
                var lost = PHWorldData.get(mc.overworld()).getLanternRequest(pet.entityId());
                return lost != null && !lost.isPaused();
            });
            context.runOnClient(mc -> mc.gui.setScreen(null));
            context.waitTicks(5);
            context.takeScreenshot("pet-home-tracking");
            server.runOnServer(mc -> PetLifecycleService.transfer(
                    (LivingEntity) mc.overworld().getEntity(pet.entityId()), UUID.randomUUID()));
            context.waitFor(mc -> !CompassMarker.tracks(pet.id()));
        }
    }
}
