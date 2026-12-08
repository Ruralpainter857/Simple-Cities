package net.purple_network.simplecities.gui.components;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.YteriaScreen;
import net.purple_network.simplecities.gui.utils.RenderUtils;

import java.util.function.Consumer;

/**
 * Base class for all YteriaLib widgets.
 * Provides: glow, hover callback, click callback, tooltip, disabled state.
 */
public abstract class YteriaWidget extends AbstractWidget {

    protected String id;
    protected Consumer<YteriaWidget> onClick;
    protected Consumer<YteriaWidget> onHover;
    protected YteriaScreen parentScreen;

    // Visual
    protected int cornerRadius = 8;

    public YteriaWidget(int x, int y, int width, int height, Component message, String id) {
        super(x, y, width, height, message);
        this.id = id;
    }

    // ─── Accessors ───────────────────────────────────────────────────────────

    public String getWidgetId() { return id; }

    public void setParentScreen(YteriaScreen screen) {
        this.parentScreen = screen;
    }

    // ─── Builder setters ─────────────────────────────────────────────────────

    public YteriaWidget setOnClick(Consumer<YteriaWidget> onClick)   { this.onClick = onClick; return this; }
    public YteriaWidget setOnHover(Consumer<YteriaWidget> onHover)   { this.onHover = onHover; return this; }

    public YteriaWidget setTooltipText(Component text) {
        if (text != null) this.setTooltip(Tooltip.create(text));
        return this;
    }
    public YteriaWidget setTooltipText(String text) {
        return setTooltipText(Component.literal(text));
    }



    public YteriaWidget setCornerRadius(int r) { this.cornerRadius = r; return this; }

    public YteriaWidget setDisabled(boolean disabled) {
        this.active = !disabled;
        return this;
    }

    public boolean isDisabled() { return !this.active; }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    /** Called after subclass renderWidget to draw final overlays (e.g. disabled). */
    protected final void renderPostOverlay(GuiGraphics graphics) {
        if (!active && visible) {
            RenderUtils.drawRect(graphics, getX(), getY(), width, height, 0x88090909);
        }
    }

    // ─── Event delegation ────────────────────────────────────────────────────

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (this.onClick != null) this.onClick.accept(this);
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
