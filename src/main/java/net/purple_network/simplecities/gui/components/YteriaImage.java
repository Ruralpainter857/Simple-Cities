package net.purple_network.simplecities.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class YteriaImage extends YteriaWidget {
    private ResourceLocation texture;
    private int u, v;
    private int texWidth, texHeight;

    public YteriaImage(int x, int y, int width, int height, ResourceLocation texture, String id) {
        this(x, y, width, height, texture, 0, 0, width, height, id);
    }

    public YteriaImage(int x, int y, int width, int height, ResourceLocation texture, int u, int v, int texWidth, int texHeight, String id) {
        super(x, y, width, height, Component.empty(), id);
        this.texture = texture;
        this.u = u;
        this.v = v;
        this.texWidth = texWidth;
        this.texHeight = texHeight;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        RenderSystem.setShaderTexture(0, texture);
        graphics.blit(texture, getX(), getY(), u, v, width, height, texWidth, texHeight);
        
        if (isHovered() && onHover != null) {
            onHover.accept(this);
        }
    }
}
