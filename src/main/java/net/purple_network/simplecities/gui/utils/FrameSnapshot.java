package net.purple_network.simplecities.gui.utils;

/**
 * A copy of the frame, taken just before the HUD is drawn.
 *
 * <p>Stubbed on 1.21.1 NeoForge: the 1.21.5+ {@code GpuTexture} /
 * {@code CommandEncoder} API is not available in 1.21.1, so {@link #isValid()}
 * always returns {@code false} and widget blur falls back to the layered
 * backdrop.
 */
public final class FrameSnapshot {

    private FrameSnapshot() {
    }

    /** True when a usable copy exists for the frame being drawn. */
    public static boolean isValid() {
        return false;
    }

    /** Copies the current frame (no-op on 1.21.1). */
    public static void capture() {
    }

    /** Releases any GPU resources (no-op on 1.21.1). */
    public static void close() {
    }
}
