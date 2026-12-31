package com.github.yzqdev.pethome.client.gui;

import com.github.yzqdev.pethome.recall.RecallSettings.Preset;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** A preset is a one-time edit. Saving and per-option overrides stay in the parent screen. */
final class RecallPresetScreen extends Screen {
    private final Screen parent;
    private final Consumer<Preset> apply;

    RecallPresetScreen(Screen parent, Consumer<Preset> apply) {
        super(Component.translatable("config.pet_home.recall.presets"));
        this.parent = parent;
        this.apply = apply;
    }

    @Override
    protected void init() {
        int y = height / 2 - 66;
        for (Preset preset : Preset.values()) {
            addRenderableWidget(Button.builder(Component.translatable("config.pet_home.recall." + preset.key), b -> {
                apply.accept(preset);
                onClose();
            }).bounds(width / 2 - 100, y, 200, 20).build());
            y += 44;
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 - 100, height / 2 + 70, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, height / 2 - 90, 0xFFFFFFFF);
        int y = height / 2 - 41;
        for (Preset preset : Preset.values()) {
            graphics.centeredText(font, Component.translatable("config.pet_home.recall." + preset.key + ".tooltip"),
                    width / 2, y, 0xFFCCCCCC);
            y += 44;
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
