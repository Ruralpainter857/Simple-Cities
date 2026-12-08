package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.purple_network.simplecities.gui.utils.RenderUtils;

/**
 * Animated progress bar widget.
 *
 * Supports:
 *  - Horizontal or vertical orientation
 *  - Optional gradient fill
 *  - Animated smooth progress
 *  - Centered label with value
 */
public class YteriaProgressBar extends YteriaWidget {

    public enum Orientation { HORIZONTAL, VERTICAL }

    private double  progress    = 0.0;   // 0.0 – 1.0
    private double  displayProg = 0.0;   // animated
    private Orientation orientation = Orientation.HORIZONTAL;
    private int     fillColor   = 0xFF2ECC71;
    private int     fillColor2  = 0;     // if != 0, use gradient
    private int     trackColor  = 0xFF1C1C28;
    private int     labelColor  = 0xFFFFFFFF;
    private boolean showLabel   = true;
    private String  labelFmt    = "%.0f%%";

    public YteriaProgressBar(int x, int y, int width, int height, String id) {
        super(x, y, width, height, Component.empty(), id);
    }

    // ─── Builder ─────────────────────────────────────────────────────────────

    public YteriaProgressBar setProgress(double p)        { this.progress = Mth.clamp(p, 0, 1); return this; }
    public YteriaProgressBar setFillColor(int c)          { this.fillColor = c; return this; }
    public YteriaProgressBar setGradientFill(int c1, int c2) { this.fillColor = c1; this.fillColor2 = c2; return this; }
    public YteriaProgressBar setTrackColor(int c)         { this.trackColor = c; return this; }
    public YteriaProgressBar setShowLabel(boolean s)      { this.showLabel = s; return this; }
    public YteriaProgressBar setLabelFormat(String fmt)   { this.labelFmt = fmt; return this; }
    public YteriaProgressBar setOrientation(Orientation o){ this.orientation = o; return this; }
    public double            getProgress()                { return progress; }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        // Smooth animation
        displayProg += (progress - displayProg) * 0.15;
        if (Math.abs(displayProg - progress) < 0.001) displayProg = progress;

        int r = Math.min(height / 2, 4);

        // Track
        RenderUtils.drawRoundedRect(graphics, getX(), getY(), width, height, r, trackColor);

        if (orientation == Orientation.HORIZONTAL) {
            int fillW = (int)(displayProg * (width - 2));
            if (fillW >= 2) {
                if (fillColor2 != 0) {
                    // Gradient fill
                    RenderUtils.drawRoundedRect(graphics, getX() + 1, getY() + 1, fillW, height - 2, r, fillColor);
                    RenderUtils.drawGradientH(graphics, getX() + 1, getY() + 1, fillW, height - 2, fillColor, fillColor2);
                } else {
                    RenderUtils.drawRoundedRect(graphics, getX() + 1, getY() + 1, fillW, height - 2, r, fillColor);
                }
                // Shine
                RenderUtils.drawRect(graphics, getX() + 1, getY() + 1, fillW, (height - 2) / 2, 0x18FFFFFF);
            }
        } else {
            int fillH = (int)(displayProg * (height - 2));
            if (fillH >= 2) {
                int fillY = getY() + height - 1 - fillH;
                RenderUtils.drawRoundedRect(graphics, getX() + 1, fillY, width - 2, fillH, r, fillColor);
            }
        }

        // Border
        RenderUtils.drawRoundedOutline(graphics, getX(), getY(), width, height, r, 1, 0xFF30304A);

        // Label
        if (showLabel) {
            String label = String.format(labelFmt, displayProg * 100);
            Minecraft mc = Minecraft.getInstance();
            graphics.drawCenteredString(mc.font, label, getX() + width / 2, getY() + (height - 8) / 2, labelColor);
        }
    }
}
