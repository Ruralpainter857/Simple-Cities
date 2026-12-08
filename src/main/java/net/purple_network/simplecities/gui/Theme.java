package net.purple_network.simplecities.gui;

import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

/**
 * The PurpleSMP palette and the two fonts, in one place.
 *
 * <p>Colours are stored as {@code 0xAARRGGBB} because that is what
 * {@code GuiGraphics} takes; the {@code #RRGGBB} values of the brand sheet are
 * the low 24 bits, so a colour can be read straight off the design doc.
 */
public final class Theme {

    private Theme() {
    }

    // Feedback palette.

    /** #3498db */
    public static final int INFO = 0xFF3498DB;
    /** #f1c40f */
    public static final int WARNING = 0xFFF1C40F;
    /** #28b463 */
    public static final int SUCCESS = 0xFF28B463;
    /** #e74c3c */
    public static final int ERROR = 0xFFE74C3C;

    // In-game palette.

    /** #FAF5FF — body text. */
    public static final int TEXT = 0xFFFFFBF5;
    /** #C4B4FF — primary value, the brand colour. */
    public static final int PRIMARY = 0xFF00FFA1;
    /** #A684FF — secondary value. */
    public static final int SECONDARY = 0xFFFFBD84;
    /** Deep accent used for glows and pressed states. */
    public static final int ACCENT = 0xFF2EFF90;

    /** Body text at 65% opacity, for labels next to a value. */
    public static final int TEXT_DIM = 0xA6FAF5FF;
    /** Body text at 40% opacity, for hints. */
    public static final int TEXT_FAINT = 0x66FAF5FF;

    // Surfaces.

    /** Panel fill. Dark enough to read over any world. */
    public static final int SURFACE = 0xCC120C1E;
    /** Panel fill for the layer above, e.g. a focused chat tab. */
    public static final int SURFACE_RAISED = 0xE61C1430;
    /** Hairline on the lit edge of a panel. */
    public static final int BORDER_LIGHT = 0x40FAF5FF;
    /** Hairline on the shaded edge of a panel. */
    public static final int BORDER_DARK = 0x55000000;
    /** Full-screen scrim behind a modal. */
    public static final int SCRIM = 0xB0000000;

    // Fonts.

    /**
     * 04B_03 pixel face, used for titles, buttons and tab labels.
     *
     * <p>Deliberately not used for numbers that change every frame: at this size
     * its glyphs are not monospaced, so a counter would jitter.
     */
    public static ResourceLocation getFontTitle() {
        return ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "pixel");
    }

    /** Style that switches a {@code Component} to the pixel face. */
    public static final Style TITLE_STYLE =
            Style.EMPTY.withFont(getFontTitle());

    /**
     * Sentinel meaning "cycle through the spectrum" rather than a fixed colour.
     *
     * <p>Stored like any other value so nothing downstream needs a special case;
     * it is only resolved at draw time by {@link #resolve(int)}. The value is a
     * fully transparent magenta, which no real accent can collide with.
     */
    public static final int CHROMA = 0x0000FFA1;

    /** Milliseconds for one full trip around the hue wheel. */
    private static final long CHROMA_PERIOD_MS = 6000L;

    /** True when this value is the chroma sentinel rather than a colour. */
    public static boolean isChroma(int argb) {
        return argb == CHROMA;
    }

    /**
     * Turns a stored colour into the one to draw with.
     *
     * <p>Chroma becomes the current point on the hue wheel; everything else
     * passes straight through. Wall-clock driven, so every widget using chroma
     * stays in step regardless of framerate.
     */
    /**
     * The base accent chosen in the settings, resolved for this frame.
     *
     * <p>Modules without a colour of their own follow it, so one change
     * re-themes the whole HUD.
     */

    public static int resolve(int argb) {
        if (!isChroma(argb)) {
            return argb;
        }
        float hue = (System.currentTimeMillis() % CHROMA_PERIOD_MS) / (float) CHROMA_PERIOD_MS;
        return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, 0.75F, 1F) & 0xFFFFFF);
    }

    // Helpers.

    /** Same colour at a different opacity; {@code factor} is relative to the current alpha. */
    public static int alpha(int argb, float factor) {
        int a = (int) (((argb >>> 24) & 0xFF) * Math.max(0F, Math.min(1F, factor)));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    /** Opaque colour from a {@code 0xRRGGBB} value sent by the server. */
    public static int opaque(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    /** Linear blend between two ARGB colours; {@code t} is clamped to {@code [0, 1]}. */
    public static int lerp(int from, int to, float t) {
        t = Math.max(0F, Math.min(1F, t));
        int a = lerpChannel(from >>> 24, to >>> 24, t);
        int r = lerpChannel((from >> 16) & 0xFF, (to >> 16) & 0xFF, t);
        int g = lerpChannel((from >> 8) & 0xFF, (to >> 8) & 0xFF, t);
        int b = lerpChannel(from & 0xFF, to & 0xFF, t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int lerpChannel(int from, int to, float t) {
        return (int) (from + (to - from) * t) & 0xFF;
    }
}
