package net.purple_network.simplecities.gui;

import net.minecraft.client.gui.GuiGraphics;


/**
 * Colour control: a row of preset swatches over three channel sliders.
 *
 * <p>The swatches cover the palette almost every module wants, so the common
 * case is one click; the sliders are there for the rest. Both write the same
 * value, and the hex is shown so a colour can be copied between modules.
 */
public final class ColorPicker {

    /** The brand palette, plus the neutrals people reach for. */
    private static final int[] SWATCHES = {
        0xFF0A0A12,
        Theme.PRIMARY, Theme.SECONDARY, Theme.ACCENT, Theme.TEXT,
        Theme.SUCCESS, Theme.INFO, Theme.WARNING, Theme.ERROR,
        Theme.CHROMA
    };

    private static final int SWATCH = 14;
    private static final int SWATCH_GAP = 3;
    private static final int SLIDER_HEIGHT = 9;
    private static final int ROW_GAP = 4;

    private static final int SQUARE_SIZE = 50;
    private static final int BAR_WIDTH = 8;
    private static final int BAR_GAP = 4;

    private int squareX;
    private int squareY;
    private float hue = 0F;
    private float sat = 1F;
    private float value = 1F;
    private boolean draggingSquare;
    private boolean draggingBar;

    public ColorPicker() {
    }

    public static int width() {
        return Math.max(
                SWATCHES.length * SWATCH + (SWATCHES.length - 1) * SWATCH_GAP,
                SQUARE_SIZE + BAR_GAP + BAR_WIDTH
        );
    }

    public static int height() {
        return SWATCH + ROW_GAP + SQUARE_SIZE;
    }

    public int getSelectedColor() {
        return hsvToRgb(hue, sat, value);
    }

    private static int hsvToRgb(float h, float s, float v) {
        float r = Math.max(0F, Math.min(1F, Math.abs(fract(h + 1.0F) * 6.0F - 3.0F) - 1.0F));
        float g = Math.max(0F, Math.min(1F, Math.abs(fract(h + 2.0F / 3.0F) * 6.0F - 3.0F) - 1.0F));
        float b = Math.max(0F, Math.min(1F, Math.abs(fract(h + 1.0F / 3.0F) * 6.0F - 3.0F) - 1.0F));
        r = v * (1.0F + s * (r - 1.0F));
        g = v * (1.0F + s * (g - 1.0F));
        b = v * (1.0F + s * (b - 1.0F));
        int ri = Math.round(r * 255F) & 0xFF;
        int gi = Math.round(g * 255F) & 0xFF;
        int bi = Math.round(b * 255F) & 0xFF;
        return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }

    private static float fract(float x) {
        return x - (float) Math.floor(x);
    }

    /**
     * Draws the preset swatches, the HSV hue-saturation square with its cursor,
     * and the vertical brightness bar.
     */
    public void render(GuiGraphics ctx, int x, int y, int width, int mouseX, int mouseY) {
        int swatchX = x;
        for (int swatch : SWATCHES) {
            Draw.roundedRect(ctx, swatchX, y, SWATCH, SWATCH, 3, swatch);
            swatchX += SWATCH + SWATCH_GAP;
        }

        this.squareX = x;
        this.squareY = y + SWATCH + ROW_GAP;

        Draw.hsvSquare(ctx, this.squareX, this.squareY, SQUARE_SIZE, SQUARE_SIZE, 3F);

        int cursorX = this.squareX + Math.round(hue * SQUARE_SIZE);
        int cursorY = this.squareY + Math.round((1F - sat) * SQUARE_SIZE);
        Draw.rect(ctx, cursorX - 2, cursorY - 2, 5, 5, 0xFF000000);
        Draw.rect(ctx, cursorX - 1, cursorY - 1, 3, 3, 0xFFFFFFFF);

        int barX = this.squareX + SQUARE_SIZE + BAR_GAP;
        int barY = this.squareY;
        Draw.roundedGradientV(ctx, barX, barY, BAR_WIDTH, SQUARE_SIZE, 2F, hsvToRgb(hue, sat, 1F), 0xFF000000);

        int barCursorY = barY + Math.round((1F - value) * SQUARE_SIZE);
        Draw.rect(ctx, barX - 1, barCursorY - 1, BAR_WIDTH + 2, 3, 0xFFFFFFFF);
    }


    //------------------------------------------------------------------------------------------------------------------

    private void channel(GuiGraphics ctx, int x, int y, int width, String label, int value, int tint) {
        Draw.text(ctx, label, x, y + 1, Theme.TEXT_DIM);
        int trackX = x + 10;
        int trackWidth = width - 10;

        Draw.rect(ctx, trackX, y + 3, trackWidth, 3, 0x55000000);
        int filled = Math.round(trackWidth * (value / 255F));
        Draw.rect(ctx, trackX, y + 3, filled, 3, tint);
        Draw.rect(ctx, trackX + Math.max(0, filled - 1), y, 3, SLIDER_HEIGHT, 0xFFFFFFFF);
        Draw.textRight(ctx, String.valueOf(value), x + width, y + 1, Theme.TEXT_FAINT);
    }

    /**
     * Handles a click.
     *
     * @return the new colour as {@code 0xAARRGGBB}, or {@code current} untouched
     */
    public int mouseClicked(double mouseX, double mouseY, int x, int y, int width, int current) {
        int swatchX = x;
        for (int swatch : SWATCHES) {
            if (Draw.hovered(mouseX, mouseY, swatchX, y, SWATCH, SWATCH)) {
                return swatch;
            }
            swatchX += SWATCH + SWATCH_GAP;
        }
        int sqY = y + SWATCH + ROW_GAP;
        if (Draw.hovered(mouseX, mouseY, x, sqY, SQUARE_SIZE, SQUARE_SIZE)) {
            this.squareX = x;
            this.squareY = sqY;
            this.draggingSquare = true;
            this.draggingBar = false;
            updateSquareFromMouse(mouseX, mouseY);
            return getSelectedColor();
        }
        int barX = x + SQUARE_SIZE + BAR_GAP;
        if (Draw.hovered(mouseX, mouseY, barX, sqY, BAR_WIDTH, SQUARE_SIZE)) {
            this.squareX = x;
            this.squareY = sqY;
            this.draggingBar = true;
            this.draggingSquare = false;
            updateBarFromMouse(mouseY);
            return getSelectedColor();
        }
        return current;
    }

    /** Continues a square or brightness-bar drag; returns the colour unchanged when idle. */
    public int mouseDragged(double mouseX, double mouseY, int x, int width, int current) {
        if (draggingSquare) {
            updateSquareFromMouse(mouseX, mouseY);
            return getSelectedColor();
        }
        if (draggingBar) {
            updateBarFromMouse(mouseY);
            return getSelectedColor();
        }
        return current;
    }

    public void mouseReleased() {
        draggingSquare = false;
        draggingBar = false;
    }

    private void updateSquareFromMouse(double mouseX, double mouseY) {
        this.hue = Math.max(0F, Math.min(1F, (float) (mouseX - squareX) / SQUARE_SIZE));
        this.sat = Math.max(0F, Math.min(1F, 1F - (float) (mouseY - squareY) / SQUARE_SIZE));
    }

    private void updateBarFromMouse(double mouseY) {
        this.value = Math.max(0F, Math.min(1F, 1F - (float) (mouseY - squareY) / SQUARE_SIZE));
    }

    private static int valueAt(double mouseX, int trackX, int trackWidth) {
        float pct = (float) (mouseX - trackX) / trackWidth;
        return Math.round(Math.max(0F, Math.min(1F, pct)) * 255F);
    }

    private static int apply(int current, int channel, int value) {
        int shift = channel == 0 ? 16 : channel == 1 ? 8 : 0;
        int cleared = current & ~(0xFF << shift);
        return cleared | (value << shift) | 0xFF000000;
    }
}
