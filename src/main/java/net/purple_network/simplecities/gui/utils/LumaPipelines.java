package net.purple_network.simplecities.gui.utils;

/**
 * Capability flags for optional GPU effects.
 *
 * <p>Minecraft 1.21.1 predates the {@code RenderPipeline}/{@code GpuTexture}
 * APIs used by the Fabric 1.21.10 implementation. The UI therefore uses its
 * 2D fallback renderer on this target. The limits remain available so existing
 * configuration files continue to deserialize unchanged.
 */
public final class LumaPipelines {

    private static final int RADIUS_COUNT = 5;
    private static final int ABERRATION_COUNT = 4;

    private LumaPipelines() {
    }

    public static int radiusCount() {
        return RADIUS_COUNT;
    }

    public static int aberrationCount() {
        return ABERRATION_COUNT;
    }

    /** No deferred pipeline exists to compile on the 1.21.1 renderer. */
    public static void precompile() {
    }

    /** Framebuffer sampling is unavailable on this target. */
    public static boolean isBlurUsable() {
        return false;
    }

    /** Pattern shaders use the same unavailable pipeline API. */
    public static boolean isPatternUsable() {
        return false;
    }

    /** Rounded rectangles are rendered through the portable 2D fallback. */
    public static boolean isRoundedRectUsable() {
        return false;
    }
}
