package net.purple_network.simplecities.gui.components;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.Theme;
import net.purple_network.simplecities.gui.utils.RenderUtils;

public class YteriaShape extends YteriaWidget {
    public enum ShapeType { RECTANGLE, CIRCLE, TRIANGLE, POLYGON, NO_RADIUS_RECT }

    protected ShapeType type;
    protected int fillColor;
    protected int borderColor;
    protected int borderThickness;
    protected ResourceLocation texture;

    public YteriaShape(int x, int y, int width, int height, ShapeType type, String id) {
        super(x, y, width, height, Component.empty(), id);
        this.type = type;
        this.fillColor = 0xFFFFFFFF;
        this.borderColor = 0;
        this.borderThickness = 0;
    }

    public void setFill(int color) { this.fillColor = color; }
    public void setBorder(int color, int thickness) { this.borderColor = color; this.borderThickness = thickness; }
    public void setTexture(ResourceLocation texture) { this.texture = texture; }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (texture != null) {
            RenderSystem.setShaderTexture(0, texture);
            // Image fill logic
            graphics.blit(texture, getX(), getY(), 0, 0, width, height, width, height);
        }

        switch (type) {
            case NO_RADIUS_RECT:
                RenderUtils.drawRect(graphics, getX(), getY(), width, height, fillColor);
                RenderUtils.drawOutline(graphics, getX(), getY(), width, height, 4, fillColor);
            case RECTANGLE:
                RenderUtils.drawRoundedRect(graphics, getX(), getY(), width, height, 15, fillColor);
                Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height, 10,15, fillColor,
                        Theme.alpha(fillColor, 0.25F));
                break;
            case CIRCLE:
                RenderUtils.drawCircle(graphics, getX() + width / 2f, getY() + height / 2f, width / 2f, fillColor);
                if (borderThickness > 0) {
                    // Approximate border circle
                    RenderUtils.drawCircle(graphics, getX() + width / 2f, getY() + height / 2f, width / 2f + borderThickness, borderColor);
                    RenderUtils.drawCircle(graphics, getX() + width / 2f, getY() + height / 2f, width / 2f, fillColor);
                }
                break;
            case TRIANGLE:
                RenderUtils.drawTriangle(graphics, getX() + width / 2, getY(), getX(), getY() + height, getX() + width, getY() + height, fillColor);
                break;
            case POLYGON:
                // Example Hexagon
                float[] xPts = {getX() + width/2f, getX() + width, getX() + width, getX() + width/2f, getX(), getX()};
                float[] yPts = {getY(), getY() + height/3f, getY() + 2*height/3f, getY() + height, getY() + 2*height/3f, getY() + height/3f};
                RenderUtils.drawPolygon(graphics, xPts, yPts, fillColor);
                break;
        }

        if (isHovered() && onHover != null) onHover.accept(this);
    }
}
