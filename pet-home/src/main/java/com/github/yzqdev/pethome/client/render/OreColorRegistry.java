package com.github.yzqdev.pethome.client.render;

import com.github.yzqdev.pethome.PetHomeMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;


public class OreColorRegistry {

    public static final BlockState FALLBACK_BLOCK = Blocks.IRON_ORE.defaultBlockState();
    public static Map<String, Integer> TEXTURES_TO_COLOR = new HashMap<>();

    public static int getBlockColor(BlockState stack) {
        String blockName = stack.toString();
        if (TEXTURES_TO_COLOR.get(blockName) != null) {
            return TEXTURES_TO_COLOR.get(blockName).intValue();
        } else {
            int colorizer = -1;
            try {
                colorizer = Minecraft.getInstance().getBlockColors().getTintSource(stack, 0).color(stack);
            } catch (Exception e) {
                PetHomeMod.LOGGER.warn("Another mod did not use block colorizers correctly.");
            }
            int color = 0XFFFFFF;
            if (colorizer == -1) {
                BufferedImage texture = null;
                try {
                    Color texColour = getAverageColour(getTextureAtlas(stack));
                    color = texColour.getRGB();
                } catch (NullPointerException e) {
                    PetHomeMod.LOGGER.error("Failed to read texture atlas for block {}: {}", blockName, e.toString());
                }
            } else {
                color = colorizer;
            }
            TEXTURES_TO_COLOR.put(blockName, color);
            return color;
        }
    }

    private static Color getAverageColour(TextureAtlasSprite image) {
        float red = 0;
        float green = 0;
        float blue = 0;
        float count = 0;
        int uMax = image.contents().width();
        int vMax = image.contents().height();
        var pixels = image.contents().getOriginalImage();
        for (int i = 0; i < uMax; i++)
            for (int j = 0; j < vMax; j++) {
                int pixel = pixels.getPixel(i, j);
                if ((pixel >>> 24) == 0) {
                    continue;
                }
                int localRed = (pixel >>> 16) & 255;
                int localGreen = (pixel >>> 8) & 255;
                int localBlue = pixel & 255;
                if (Math.abs(Math.max(localRed, Math.max(localGreen, localBlue)) - Math.min(localRed, Math.min(localGreen, localBlue))) < 10) {
                    continue;
                }
                red += localRed;
                green += localGreen;
                blue += localBlue;
                count++;
            }
        // 求平均颜色
        return count == 0 ? Color.WHITE : new Color((int) (red / count), (int) (green / count), (int) (blue / count));
    }

    private static TextureAtlasSprite getTextureAtlas(BlockState state) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
    }
}
