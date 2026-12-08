package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.utils.RenderUtils;

import java.util.function.Consumer;

/**
 * Checkbox with a proper ✓ checkmark and optional toggle-switch style.
 */
public class YteriaCheckBox extends YteriaWidget {

    public enum Style { CHECKBOX, TOGGLE }

    private Style style    = Style.CHECKBOX;
    private boolean checked;
    private Consumer<Boolean> onToggle;
    private int accentColor = 0xFF2ECC71;
    private int boxSize;

    // Toggle animation
    private long animStart = 0;
    private boolean animating = false;
    private float   animProgress; // 0=off, 1=on

    public YteriaCheckBox(int x, int y, int size, Component label, boolean initial, String id, Consumer<Boolean> onToggle) {
        super(x, y, computeWidth(size, Style.CHECKBOX, label), size, label, id);
        this.boxSize    = size;
        this.checked    = initial;
        this.animProgress = initial ? 1f : 0f;
        this.onToggle   = onToggle;
    }

    private static int computeWidth(int size, Style s, Component label) {
        int labelW = label.getString().isEmpty() ? 0 : 5 + Minecraft.getInstance().font.width(label);
        return (s == Style.TOGGLE ? size * 2 : size) + labelW;
    }

    // ─── Builder ─────────────────────────────────────────────────────────────

    public YteriaCheckBox setStyle(Style s) {
        this.style = s;
        this.width = computeWidth(boxSize, s, getMessage());
        return this;
    }
    public YteriaCheckBox setAccentColor(int c) { this.accentColor = c; return this; }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        // Update animation
        if (animating) {
            float elapsed = (System.currentTimeMillis() - animStart) / 150.0f;
            animProgress = checked ? Math.min(1.0f, elapsed) : Math.max(0.0f, 1.0f - elapsed);
            if (elapsed >= 1.0f) animating = false;
        }

        boolean hovered = isHovered();

        if (style == Style.CHECKBOX) {
            renderCheckbox(graphics, mouseX, mouseY, hovered);
        } else {
            renderToggle(graphics, mouseX, mouseY, hovered);
        }

        if (hovered && onHover != null) onHover.accept(this);
    }

    private void renderCheckbox(GuiGraphics g, int mx, int my, boolean hovered) {
        // Box background
        int bg = checked ? RenderUtils.withAlpha(accentColor, 0.2f) : 0xFF1C1C28;
        int border = (hovered || checked) ? accentColor : 0xFF404055;
        Draw.roundedRectWithBorder(g, getX(), getY(), boxSize, boxSize, 10,4,border, bg);

        // Border
        //RenderUtils.drawRoundedOutline(g, getX(), getY(), boxSize, boxSize, 2, 1, border);

        // Checkmark
        if (checked || animProgress > 0.01f) {
            int alpha = (int)(animProgress * 255);
            int checkColor = (alpha << 24) | (accentColor & 0x00FFFFFF);
            RenderUtils.drawCheckmark(g, getX() + 1, getY() + 1, boxSize - 2, checkColor);
        }

        // Label
        if (!getMessage().getString().isEmpty()) {
            g.drawString(Minecraft.getInstance().font, getMessage(),
                    getX() + boxSize + 6, getY() + (boxSize - 8) / 2, 0xFFCCCCCC, false);
        }
    }

    private void renderToggle(GuiGraphics g, int mx, int my, boolean hovered) {
        int trackW = boxSize * 2, trackH = boxSize;
        int trackColor = RenderUtils.lerpColor(0xFF3A3A50, accentColor, animProgress);
        RenderUtils.drawRoundedRect(g, getX(), getY(), trackW, trackH, trackH / 2, trackColor);

        // Thumb
        int thumbSize = trackH - 4;
        int thumbTravel = trackW - thumbSize - 4;
        int thumbX = getX() + 2 + (int)(thumbTravel * animProgress);
        RenderUtils.drawRoundedRect(g, thumbX, getY() + 2, thumbSize, thumbSize, thumbSize / 2, 0xFFFFFFFF);

        // Label
        if (!getMessage().getString().isEmpty()) {
            g.drawString(Minecraft.getInstance().font, getMessage(),
                    getX() + trackW + 6, getY() + (trackH - 8) / 2, 0xFFCCCCCC, false);
        }
    }

    // ─── Click ───────────────────────────────────────────────────────────────

    @Override
    public void onClick(double mouseX, double mouseY) {
        checked    = !checked;
        animating  = true;
        animStart  = System.currentTimeMillis();
        if (onToggle != null) onToggle.accept(checked);
        super.onClick(mouseX, mouseY);
    }

    public boolean isChecked() { return checked; }
}
