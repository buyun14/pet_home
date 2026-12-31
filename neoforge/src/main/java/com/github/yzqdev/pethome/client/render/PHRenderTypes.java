package com.github.yzqdev.pethome.client.render;


import com.github.yzqdev.pethome.PetHomeMod;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;

public class PHRenderTypes {

    // 使用 26.3 的绑定组和默认反向深度测试，保留闪电混合效果。
    public static final RenderPipeline GLOW_LIGHTNING_GLEQU = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.parse(PetHomeMod.MODID + ":pipeline/glow_lightning_glequ"))
            .withVertexShader("core/glint")
            .withFragmentShader("core/glint")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    // 复用原版能量旋涡的纹理变换和自发光着色器，暗影之手使用不透明混合。
    public static final RenderPipeline SHADOW_HAND_PIPELINE = RenderPipeline.builder(RenderPipelines.ENERGY_SWIRL_SNIPPET)
            .withLocation(Identifier.parse(PetHomeMod.MODID + ":pipeline/shadow_hand"))
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .build();

    public static void registerPipelines(java.util.function.Consumer<RenderPipeline> registrar) {
        registrar.accept(SHADOW_HAND_PIPELINE);
        registrar.accept(GLOW_LIGHTNING_GLEQU);
    }

    protected static final TextureTransform IFRAME_TEXTURING = new TextureTransform("pethome_iframe_texturing",
            () -> setupIframeShading(3, 7L));

    protected static final TextureTransform SHADOW_HAND_TEXTURING = new TextureTransform("pethome_shadow_hand_texturing",
            () -> setupShadowHandShading(0.5F, 2L));

    // 1.21: EQUAL_DEPTH_TEST + GLINT_TRANSPARENCY + 实体发光着色器 → 原版 GLINT 管线即为 EQUAL 深度测试
    public static final RenderType IFRAME_GLINT = RenderType.create("iframe_glint",
            RenderSetup.builder(RenderPipelines.GLINT)
                    .withTexture("Sampler0",
                            Identifier.parse(PetHomeMod.MODID + ":textures/immunity_frame_overlay.png"),
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.NEAREST, true))
                    .setTextureTransform(IFRAME_TEXTURING)
                    .createRenderSetup());
    public static final RenderType VOID_CLOUD = RenderType.create("void_cloud",
            RenderSetup.builder(RenderPipelines.END_PORTAL)
                    .withTexture("Sampler0", TheEndPortalRenderer.END_SKY_LOCATION)
                    .withTexture("Sampler1", Identifier.parse(PetHomeMod.MODID + ":textures/void_cloud.png"))
                    .createRenderSetup());
    public static final RenderType SHADOW_HAND_ENTITY = RenderType.create("shadow_hand_entity",
            RenderSetup.builder(SHADOW_HAND_PIPELINE)
                    .withTexture("Sampler0",
                            Identifier.parse(PetHomeMod.MODID + ":textures/shadow_hand.png"),
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.NEAREST, FilterMode.NEAREST, true))
                    .setTextureTransform(SHADOW_HAND_TEXTURING)
                    .createRenderSetup());
    public static final RenderType PSYCHIC_WALL = RenderType.create("psychic_wall2",
            RenderSetup.builder(GLOW_LIGHTNING_GLEQU)
                    .withTexture("Sampler0",
                            Identifier.parse(PetHomeMod.MODID + ":textures/psychic_wall_overlay.png"),
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.NEAREST, true))
                    .createRenderSetup());
    public static final RenderType PSYCHIC_WALL_BORDER = RenderType.create("psychic_wall_border",
            RenderSetup.builder(GLOW_LIGHTNING_GLEQU)
                    .withTexture("Sampler0",
                            Identifier.parse(PetHomeMod.MODID + ":textures/psychic_wall_border.png"),
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.NEAREST, true))
                    .createRenderSetup());
    public static final RenderType HEALING_AURA = RenderType.create("healing_aura",
            RenderSetup.builder(GLOW_LIGHTNING_GLEQU)
                    .withTexture("Sampler0",
                            Identifier.parse(PetHomeMod.MODID + ":textures/healing_aura.png"),
                            () -> RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.NEAREST, true))
                    .createRenderSetup());

    private static Matrix4f setupShadowHandShading(float in, long time) {
        long i = Util.getMillis() * time;
        float f = (float) (i % 110000L) / 110000.0F;
        float f1 = (float) (i % 30000L) / 30000.0F;
        Matrix4f matrix4f = (new Matrix4f()).translation(0, -f1, 0.0F);
        matrix4f.scale(in);
        return matrix4f;
    }

    private static Matrix4f setupIframeShading(float in, long time) {
        long i = Util.getMillis() * time;
        float f1 = (float) (i % 30000L) / 30000.0F;
        Matrix4f matrix4f = (new Matrix4f()).translation(0, f1, 0.0F);
        matrix4f.rotateZ((float) (Math.PI / 4F))
                .scale(in);
        return matrix4f;
    }
}
