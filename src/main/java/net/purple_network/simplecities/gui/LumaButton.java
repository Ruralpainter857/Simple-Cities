package net.purple_network.simplecities.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;

/**
 * The PurpleLuma button.
 *
 * <p>Three flavours, one shape. Hover is driven by wall-clock time rather than
 * frames so the fade looks identical at 30 and at 240 fps, and the label sits in
 * the pixel face to match the rest of the brand.
 */
public final class LumaButton extends AbstractWidget {

    public enum Kind {
        /** Filled white. The one obvious action of the screen. */
        PRIMARY,
        /** Dark glass with a hairline border. */
        SECONDARY,
        /** Secondary with the error accent, for leaving. */
        DANGER
    }

    /** Seconds for a full hover fade, in or out. */
    private static final float HOVER_TIME = 0.12F;

    private final Kind kind;
    private final Runnable action;

    private float hover;
    private long lastFrame = Util.getMillis();

    public LumaButton(int x, int y, int width, int height, String label, Kind kind, Runnable action) {
        super(x, y, width, height, Component.literal(label));
        this.kind = kind;
        this.action = action;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (action != null) {
            action.run();
        }
    }

    @Override
    protected void renderWidget(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        advanceHover(isHovered() && active);

        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();

        int accent = kind == Kind.DANGER ? Theme.ERROR : Theme.ACCENT;

        // Flat surfaces, one hairline, nothing else. The only thing that moves
        // on hover is the tint, which is enough to read as interactive without
        // turning the menu into a light show.
        int base = kind == Kind.PRIMARY ? Theme.alpha(accent, 0.85F) : 0x40000000;
        int hovered = kind == Kind.PRIMARY ? accent : Theme.alpha(accent, 0.20F);

        int fill = Theme.lerp(base, hovered, hover);
        int border = Theme.lerp(kind == Kind.PRIMARY ? accent : 0x33FFFFFF, accent, hover);
        // The primary keeps its purple plate and a white label on top, which
        // reads as the one obvious action without shouting.
        int label = kind == Kind.PRIMARY
                ? 0xFFFFFFFF
                : Theme.lerp(Theme.TEXT, accent, hover);

        if (!active) {
            fill = 0x30000000;
            border = 0x22FFFFFF;
            label = Theme.TEXT_FAINT;
        }

        Draw.rect(ctx, x, y, w, h, fill);
        Draw.outline(ctx, x, y, w, h, border);

        Draw.titleCentered(ctx, getMessage().getString(), x + w / 2, y + (h - 8) / 2, 1F, label);
    }

    private void advanceHover(boolean hovering) {
        long now = Util.getMillis();
        float elapsed = (now - lastFrame) / 1000F;
        lastFrame = now;

        float step = elapsed / HOVER_TIME;
        hover = Math.max(0F, Math.min(1F, hover + (hovering ? step : -step)));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
        defaultButtonNarrationText(builder);
    }
}
