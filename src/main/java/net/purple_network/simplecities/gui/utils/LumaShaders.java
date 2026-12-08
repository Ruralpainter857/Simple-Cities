package net.purple_network.simplecities.gui.utils;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.purple_network.simplecities.Simplecities;

import java.io.IOException;

@EventBusSubscriber(
        modid = Simplecities.MOD_ID,
        value = Dist.CLIENT
)
public final class LumaShaders {

    private LumaShaders() {}

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "rounded_rect"),
                        DefaultVertexFormat.POSITION_TEX_COLOR
                ),
                LumaRenderTypes::setRoundedRectShader
        );
        event.registerShader(
                new ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "purpleluma_bg_pattern"),
                        DefaultVertexFormat.POSITION_TEX_COLOR
                ),
                LumaRenderTypes::setBackgroundPatternShader
        );
    }
}
