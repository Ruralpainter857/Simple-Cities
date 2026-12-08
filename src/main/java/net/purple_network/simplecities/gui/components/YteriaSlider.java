package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.purple_network.simplecities.gui.utils.RenderUtils;

import java.util.function.Consumer;

/**
 * Styled slider widget.
 *
 * Fixes:
 *  - Handle position clamped to [0, width-handleW] (no more out-of-bounds)
 *  - Inline value label (no overflow outside panel)
 *
 * New:
 *  - setRange(min, max) for real-value range
 *  - setStep(step) for discrete values
 *  - setLabelFormat(format) for custom display
 *  - Smooth handle with glow
 */
public class YteriaSlider extends YteriaWidget {

    private static final int HANDLE_W = 10;
    private static final int TRACK_H  = 4;

    private double value;        // 0.0 – 1.0 normalised
    private double minVal  = 0;
    private double maxVal  = 100;
    private double step    = 0;  // 0 = continuous
    private String labelFmt = "%.0f";
    private String unit = "%";
    private boolean showValue = true;
    private int accentColor = 0xFF2ECC71;
    private Consumer<Double> onChange;

    // Hover animation
    private long hoverStart = 0;
    private boolean wasHovered = false;

    public YteriaSlider(int x, int y, int width, int height, Component label,
                        double defaultValue, String id, Consumer<Double> onChange) {
        super(x, y, width, height, label, id);
        this.value    = Mth.clamp(defaultValue, 0.0, 1.0);
        this.onChange = onChange;
    }

    // ─── Builder ─────────────────────────────────────────────────────────────

    public YteriaSlider setRange(double min, double max) {
        this.minVal = min; this.maxVal = max;
        return this;
    }
    public YteriaSlider setStep(double step) {
        this.step = step;
        return this;
    }
    public YteriaSlider setLabelFormat(String fmt, String unit) {
        this.labelFmt = fmt;
        this.unit     = unit;
        return this;
    }
    public YteriaSlider setShowValue(boolean show) { this.showValue = show; return this; }
    public YteriaSlider setAccentColor(int c)      { this.accentColor = c; return this; }
    public YteriaSlider setValue(double normalised) { this.value = Mth.clamp(normalised, 0, 1); return this; }

    /** Returns the real value in [minVal, maxVal]. */
    public double getRealValue() {
        double raw = minVal + value * (maxVal - minVal);
        if (step > 0) raw = Math.round(raw / step) * step;
        return raw;
    }

    public double getNormalisedValue() { return value; }

    // ─── Internal helpers ────────────────────────────────────────────────────

    private int handleX() {
        int trackWidth = width - HANDLE_W;
        return getX() + Mth.clamp((int)(value * trackWidth), 0, trackWidth);
    }

    private String valueLabel() {
        return String.format(labelFmt, getRealValue()) + unit;
    }

    private void applyMouseX(double mouseX) {
        int trackWidth = width - HANDLE_W;
        double raw = (mouseX - getX() - HANDLE_W / 2.0) / trackWidth;
        if (step > 0 && (maxVal - minVal) > 0) {
            double realRaw = minVal + Mth.clamp(raw, 0, 1) * (maxVal - minVal);
            realRaw = Math.round(realRaw / step) * step;
            this.value = Mth.clamp((realRaw - minVal) / (maxVal - minVal), 0.0, 1.0);
        } else {
            this.value = Mth.clamp(raw, 0.0, 1.0);
        }
        if (onChange != null) onChange.accept(getRealValue());
    }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        boolean hovered = isHovered();
        if (hovered && !wasHovered) { hoverStart = System.currentTimeMillis(); wasHovered = true; }
        else if (!hovered) wasHovered = false;
        float hoverT = hovered ? Math.min(1.0f, (System.currentTimeMillis() - hoverStart) / 120.0f) : 0f;

        int trackY  = getY() + height / 2 - TRACK_H / 2;
        int hdX     = handleX();

        // Label above if showValue
        if (showValue) {
            String lbl = valueLabel();
            int lblW = Minecraft.getInstance().font.width(lbl);
            int lblX = Mth.clamp(hdX + HANDLE_W / 2 - lblW / 2, getX(), getX() + width - lblW);
            graphics.drawString(Minecraft.getInstance().font, lbl, lblX, getY(), 0xFFCCCCCC, false);
        }

        // Track background
        RenderUtils.drawRoundedRect(graphics, getX(), trackY, width, TRACK_H, 2, 0xFF252535);

        // Filled portion
        int fillW = hdX - getX() + HANDLE_W / 2;
        if (fillW > 2) {
            RenderUtils.drawRoundedRect(graphics, getX(), trackY, fillW, TRACK_H, 2, accentColor);
        }

        // Handle glow on hover
        if (hoverT > 0.1f) {
            RenderUtils.drawGlow(graphics, hdX, getY() + height / 2 - HANDLE_W / 2,
                    HANDLE_W, HANDLE_W, (int)(hoverT * 8), RenderUtils.withAlpha(accentColor, 0.6f), false);
        }

        // Handle circle
        int handleColor = RenderUtils.lerpColor(0xFFBBBBBB, 0xFFFFFFFF, hoverT);
        RenderUtils.drawRoundedRect(graphics, hdX, getY() + height / 2 - HANDLE_W / 2, HANDLE_W, HANDLE_W, HANDLE_W / 2, handleColor);
        //RenderUtils.drawRoundedOutline(graphics, hdX, getY() + height / 2 - HANDLE_W / 2, HANDLE_W, HANDLE_W, HANDLE_W / 2, 1, accentColor);

        if (hovered && onHover != null) onHover.accept(this);
    }

    // ─── Events ──────────────────────────────────────────────────────────────

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        applyMouseX(mouseX);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        applyMouseX(mouseX);
        super.onClick(mouseX, mouseY);
    }
}
