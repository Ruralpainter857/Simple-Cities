package net.purple_network.simplecities.gui.utils;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;

public final class LumaRenderTypes extends RenderStateShard {

    private static ShaderInstance roundedRectShader;
    private static ShaderInstance backgroundPatternShader;

    private static final ShaderStateShard ROUNDED_RECT_SHADER =
            new ShaderStateShard(() -> roundedRectShader);
    private static final ShaderStateShard BACKGROUND_PATTERN_SHADER =
            new ShaderStateShard(() -> backgroundPatternShader);

    public static final RenderType ROUNDED_RECT = RenderType.create(
            "simplecities:rounded_rect",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(ROUNDED_RECT_SHADER)
                    .setTextureState(NO_TEXTURE)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );
    public static final RenderType BG_PATTERN = RenderType.create(
            "simplecities:bg_pattern",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(BACKGROUND_PATTERN_SHADER)
                    .setTextureState(NO_TEXTURE)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );

    private LumaRenderTypes() {
        super(null, null, null);
    }

    public static void setRoundedRectShader(ShaderInstance shader) {
        roundedRectShader = shader;
    }

    public static void setBackgroundPatternShader(ShaderInstance shader) {
        backgroundPatternShader = shader;
    }


    public static ShaderInstance getRoundedRectShader() {
        return roundedRectShader;
    }

    public static ShaderInstance getBackgroundPatternShader() {
        return backgroundPatternShader;
    }

}
