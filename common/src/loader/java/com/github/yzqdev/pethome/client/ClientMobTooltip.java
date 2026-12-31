package com.github.yzqdev.pethome.client;

import com.github.yzqdev.pethome.util.ItemMobTooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;

import javax.annotation.Nullable;

public class ClientMobTooltip implements ClientTooltipComponent {
    private final Component name;
    private final CompoundTag entityTag;
    @Nullable
    private final EntityType<?> entityType;
    @Nullable
    private Level cachedLevel;
    @Nullable
    private LivingEntity cachedEntity;

    public ClientMobTooltip(ItemMobTooltip itemMobTooltip) {
        var tag = itemMobTooltip.compoundTag();
        String id = tag.getStringOr("id", "");
        Identifier parsed = Identifier.tryParse(id);
        this.entityType = parsed == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(parsed).orElse(null);
        this.name = this.entityType != null ? this.entityType.getDescription() : Component.literal(id);
        this.entityTag = tag;
    }

    @Override
    public int getHeight(Font font) {

        return 75;
    }

    @Override
    public int getWidth(Font font) {
        return Math.max(font.width(this.name), 50);
    }

    @Override
    public void extractImage(Font font, int pX, int pY, int w, int h, GuiGraphicsExtractor guiGraphics) {
        Level world = Minecraft.getInstance().level;
        if (world == null || this.entityType == null) {
            return;
        }
        if (this.cachedLevel != world) {
            this.cachedLevel = world;
            this.cachedEntity = null;
            Entity created = this.entityType.create(world, EntitySpawnReason.COMMAND);
            if (created instanceof LivingEntity livingEntity) {
                // Client-only previews never receive a spawn packet. Rendering requires a nonzero ID.
                livingEntity.setId(-1);
                livingEntity.setOnGround(true);
                var tagValue = TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), this.entityTag);
                livingEntity.load(tagValue);
                this.cachedEntity = livingEntity;
            }
        }
        if (this.cachedEntity != null) {
            float xAngle = (float) ((System.currentTimeMillis() / 25.0) % 720) / 20.0F;
            int width = this.getWidth(font);
            InventoryScreen.extractEntityInInventoryFollowsMouse(guiGraphics,
                    pX, pY, pX + width, pY + this.getHeight(font), 25, 0.0625F, pX + width / 2.0F + (float) Math.sin(xAngle) * 40, pY + this.getHeight(font) / 2.0F, this.cachedEntity);
        }
    }
}
