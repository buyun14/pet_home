package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.client.gui.PetHomeConfigScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

public class FabricClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        context.setScreen(() -> new PetHomeConfigScreen(null));
        context.waitForScreen(PetHomeConfigScreen.class);
        context.waitTicks(5);
        context.setScreen(TitleScreen::new);
        context.waitForScreen(TitleScreen.class);
    }
}
