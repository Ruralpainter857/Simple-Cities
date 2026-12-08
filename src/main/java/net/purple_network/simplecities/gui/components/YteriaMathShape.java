package net.purple_network.simplecities.gui.components;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.utils.RenderUtils;

public class YteriaMathShape extends YteriaWidget {
    public interface ParametricFunction {
        float getRadius(float theta);
    }

    private ParametricFunction function;
    private int color;
    private int segments = 64;

    public YteriaMathShape(int x, int y, int size, ParametricFunction function, String id) {
        super(x, y, size, size, Component.empty(), id);
        this.function = function;
        this.color = 0xFFFFFFFF;
    }

    public YteriaMathShape setColor(int color) { this.color = color; return this; }
    public YteriaMathShape setSegments(int segments) { this.segments = segments; return this; }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        float centerX = getX() + width / 2f;
        float centerY = getY() + height / 2f;
        float maxRadius = width / 2f;

        float[] xPts = new float[segments + 1];
        float[] yPts = new float[segments + 1];

        for (int i = 0; i <= segments; i++) {
            float theta = (float) (i * Math.PI * 2 / segments);
            float r = function.getRadius(theta) * maxRadius;
            xPts[i] = (float) (centerX + Math.cos(theta) * r);
            yPts[i] = (float) (centerY + Math.sin(theta) * r);
        }

        RenderUtils.drawPolygon(graphics, xPts, yPts, color);
        
        if (isHovered() && onHover != null) onHover.accept(this);
    }
    
    // Static utility for common shapes
    public static final ParametricFunction HEART = (theta) -> {
        // Heart formula approximation
        return (float) (Math.sin(theta) * Math.sqrt(Math.abs(Math.cos(theta))) / (Math.sin(theta) + 1.414) - 2 * Math.sin(theta) + 2);
    };
    
    public static final ParametricFunction STAR = (theta) -> {
        return (float) (1.0 + 0.5 * Math.sin(5 * theta));
    };
}
