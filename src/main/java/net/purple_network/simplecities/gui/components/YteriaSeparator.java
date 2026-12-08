package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.utils.RenderUtils;

/**
 * Horizontal or vertical separator line, optionally with a centered label.
 */
public class YteriaSeparator extends YteriaWidget {

    public enum Orientation { HORIZONTAL, VERTICAL }

    private final Orientation orientation;
    private int lineColor = 0xFF303045;
    private String label  = null;
    private int labelColor = 0xFF666688;

    public YteriaSeparator(int x, int y, int size, Orientation orientation, String id) {
        super(x, y,
              orientation == Orientation.HORIZONTAL ? size : 6,
              orientation == Orientation.VERTICAL   ? size : 6,
              Component.empty(), id);
        this.orientation = orientation;
    }

    public YteriaSeparator setColor(int color)      { this.lineColor = color; return this; }
    public YteriaSeparator setLabel(String label)   { this.label = label; return this; }
    public YteriaSeparator setLabelColor(int color) { this.labelColor = color; return this; }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        if (orientation == Orientation.HORIZONTAL) {
            int lineY = getY() + height / 2;
            if (label == null || label.isEmpty()) {
                // Simple line with gradient fade
                RenderUtils.drawGradientH(graphics, getX(), lineY, width / 4, 1, 0x00000000, lineColor);
                RenderUtils.drawRoundedRect(graphics, getX() + width / 4, lineY, width / 2, 1,2, lineColor);
                RenderUtils.drawGradientH(graphics, getX() + 3 * width / 4, lineY, width / 4, 1, lineColor, 0x00000000);
            } else {
                Minecraft mc = Minecraft.getInstance();
                int lw  = mc.font.width(label) + 10;
                int cx  = getX() + width / 2;
                int lx  = cx - lw / 2;
                // Left line fade
                RenderUtils.drawGradientH(graphics, getX(), lineY, lx - getX() - 4, 1, 0x00000000, lineColor);
                RenderUtils.drawRect(graphics, getX() + 20, lineY, lx - getX() - 24, 1, lineColor);
                // Right line fade
                int rx = lx + lw + 4;
                RenderUtils.drawRect(graphics, rx, lineY, getX() + width - rx - 20, 1, lineColor);
                RenderUtils.drawGradientH(graphics, getX() + width - 20, lineY, 20, 1, lineColor, 0x00000000);
                // Label
                graphics.drawCenteredString(mc.font, label, cx, lineY - 4, labelColor);
            }
        } else {
            int lineX = getX() + width / 2;
            RenderUtils.drawRect(graphics, lineX, getY(), 1, height, lineColor);
        }
    }
}
