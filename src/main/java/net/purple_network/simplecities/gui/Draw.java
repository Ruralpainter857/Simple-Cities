package net.purple_network.simplecities.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.purple_network.simplecities.gui.utils.LumaRenderTypes;

import static java.lang.Math.max;
import static java.lang.Math.min;

/**
 * Portable drawing primitives shared by the HUD, menus and screens.
 *
 * <p>The Fabric source used the 1.21.10 deferred GUI pipeline. NeoForge 1.21.1
 * still exposes the classic {@link GuiGraphics} API, so all primitives here
 * intentionally use fills, gradients and the pose stack only.
 */
public final class Draw {

    private static float fade = 1F;

    private Draw() {
    }

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public static void pushFade(float value) {
        fade = Mth.clamp(value, 0F, 1F);
    }

    public static void popFade() {
        fade = 1F;
    }

    public static float fade() {
        return fade;
    }

    public static int fadeTint() {
        return (Math.round(fade * 255F) << 24) | 0x00FFFFFF;
    }

    public static int tint(int color) {
        return fade >= 0.999F ? color : Theme.alpha(color, fade);
    }

    public static void rect(GuiGraphics ctx, int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) {
            ctx.fill(x, y, x + w, y + h, tint(color));
        }
    }

    public static void outline(GuiGraphics ctx, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        rect(ctx, x, y, w, 1, color);
        rect(ctx, x, y + h - 1, w, 1, color);
        rect(ctx, x, y + 1, 1, max(0, h - 2), color);
        rect(ctx, x + w - 1, y + 1, 1, max(0, h - 2), color);
    }

    /** One-pixel rounded outline, drawn entirely inside the supplied bounds. */
    public static void outline(GuiGraphics ctx, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        int r = clampRadius(radius, w, h);
        if (r == 0) {
            outline(ctx, x, y, w, h, color);
            return;
        }
        rect(ctx, x + r, y, w - r * 2, 1, color);
        rect(ctx, x + r, y + h - 1, w - r * 2, 1, color);
        rect(ctx, x, y + r, 1, h - r * 2, color);
        rect(ctx, x + w - 1, y + r, 1, h - r * 2, color);
        for (int row = 0; row < r; row++) {
            int inset = roundedInset(row, h, r);
            rect(ctx, x + inset, y + row, 1, 1, color);
            rect(ctx, x + w - inset - 1, y + row, 1, 1, color);
            rect(ctx, x + inset, y + h - row - 1, 1, 1, color);
            rect(ctx, x + w - inset - 1, y + h - row - 1, 1, 1, color);
        }
    }
    public static void roundedNotifWithBorder(
            GuiGraphics ctx,
            int x, int y,
            int w, int h,
            int thickness,
            int radius,
            int color
    ) {
        roundedRect(ctx, x, y, w, h, radius, Theme.alpha(color, 0.9F));
        roundedRect(ctx, x + thickness / 8, y + thickness / 8, w - thickness / 4, h - thickness / 4, radius,
                0xFFD99C52);

    }
    public static void roundedRectWithBorder(
            GuiGraphics ctx,
            int x, int y,
            int w, int h,
            int thickness,
            int radius,
            int color,
            int insideColor
    ) {
        float opacity = 0.25F;
        roundedRect(ctx, x, y, w, h, radius, Theme.alpha(color, opacity));
        roundedRect(ctx, x + thickness / 8, y + thickness / 8, w - thickness / 4, h - thickness / 4, radius,
                insideColor);
    }

    public static void gradientV(GuiGraphics ctx, int x, int y, int w, int h, int top, int bottom) {
        if (w > 0 && h > 0) {
            ctx.fillGradient(x, y, x + w, y + h, tint(top), tint(bottom));
        }
    }

    public static void roundedRect(GuiGraphics ctx, int x, int y, int w, int h, float radius, int color) {
        roundedGradientV(ctx, x, y, w, h, radius, color, color);
    }

    public static void roundedRect(GuiGraphics ctx, int x, int y, int w, int h, int radius, int color) {
        roundedRect(ctx, x, y, w, h, (float) radius, color);
    }

    /**
     * Rounded vertical gradient implemented with horizontal scan lines. This
     * is small and predictable for the HUD-sized rectangles drawn by Luma.
     */
    public static void roundedGradientV(GuiGraphics ctx, int x, int y, int w, int h,
                                        float radius, int top, int bottom) {
        if (w <= 0 || h <= 0) {
            return;
        }
        drawShaderQuad(ctx, LumaRenderTypes.ROUNDED_RECT, x, y, w, h, radius, top, bottom);
        /*int r = clampRadius(Math.round(radius), w, h);
        if (r == 0) {
            gradientV(ctx, x, y, w, h, top, bottom);
            return;
        }
        for (int row = 0; row < h; row++) {
            int inset = roundedInset(row, h, r);
            int color = Theme.lerp(top, bottom, h == 1 ? 0F : row / (float) (h - 1));
            rect(ctx, x + inset, y + row, w - inset * 2, 1, color);
        }*/
    }

    public static void roundedOutline(GuiGraphics ctx, int x, int y, int w, int h,
                                      float radius, float borderWidth, int color) {
        int lines = max(1, Math.round(borderWidth));
        for (int line = 0; line < lines; line++) {
            outline(ctx, x + line, y + line, w - line * 2, h - line * 2,
                    max(0, Math.round(radius) - line), color);
        }
    }

    public static void roundedOutline(GuiGraphics ctx, int x, int y, int w, int h,
                                      float radius, int color) {
        roundedOutline(ctx, x, y, w, h, (float) Math.round(radius), 1, color);
    }

    /** A lightweight pattern fallback for configured widget backdrops. */
    public static void roundedPattern(GuiGraphics ctx, int x, int y, int w, int h, float radius,
                                      boolean diamonds, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        if (LumaRenderTypes.getBackgroundPatternShader() != null) {
            // Select the requested procedural pattern before emitting its quad.
            Uniform patternType = LumaRenderTypes.getBackgroundPatternShader().getUniform("PatternType");
            if (patternType != null) {
                patternType.set(diamonds ? 1 : 2);
            }
            drawShaderQuad(ctx, LumaRenderTypes.BG_PATTERN, x, y, w, h, radius, color, color);
            return;
        }
        int spacing = diamonds ? 8 : 10;
        if (diamonds) {
            for (int py = y + 3; py < y + h - 2; py += spacing) {
                for (int px = x + 3 + ((py - y) / spacing & 1) * (spacing / 2);
                     px < x + w - 2; px += spacing) {
                    rect(ctx, px, py, 1, 1, color);
                    rect(ctx, px - 1, py + 1, 3, 1, color);
                    rect(ctx, px, py + 2, 1, 1, color);
                }
            }
            return;
        }
        for (int inset = 4; inset < min(w, h) / 2; inset += spacing) {
            roundedOutline(ctx, x + inset, y + inset, w - inset * 2, h - inset * 2,
                    max(2, Math.round(radius) - inset / 2), color);
        }
    }

    /** HSV hue/saturation picker used by the module configuration UI. */
    public static void hsvSquare(GuiGraphics ctx, int x, int y, int w, int h, float radius) {
        if (w <= 0 || h <= 0) {
            return;
        }
        for (int column = 0; column < w; column++) {
            float hue = w == 1 ? 0F : column / (float) (w - 1);
            for (int row = 0; row < h; row++) {
                float saturation = h == 1 ? 1F : 1F - row / (float) (h - 1);
                int rgb = java.awt.Color.HSBtoRGB(hue, saturation, 1F);
                rect(ctx, x + column, y + row, 1, 1, 0xFF000000 | (rgb & 0xFFFFFF));
            }
        }
        outline(ctx, x, y, w, h, Math.round(radius), Theme.alpha(Theme.TEXT, 0.25F));
    }

    public static void roundedPickerGradient(GuiGraphics ctx, int x, int y, int w, int h,
                                             float radius, int top) {
        roundedGradientV(ctx, x, y, w, h, radius, top, 0xFF111111);
    }

    /** Compatibility helper retained for callers created during the 1.21.10 port. */
    public static void drawDiagonalGradient(GuiGraphics ctx, int x1, int y1, int x2, int y2,
                                            int topRightColor) {
        gradientV(ctx, x1, y1, x2 - x1, y2 - y1, topRightColor, 0xFF000000);
    }

    /**
     * The local framebuffer blur has no equivalent in 1.21.1. A translucent
     * rounded surface preserves contrast when an old caller reaches this path.
     */
    public static void roundedBlur(GuiGraphics ctx, int x, int y, int w, int h, float radius) {
        roundedRect(ctx, x, y, w, h, radius, 0x66120C1E);
    }

    public static void roundedAccent(GuiGraphics ctx, int x, int y, int w, int h,
                                     float radius, int accent) {
        int inset = 2;
        int barHeight = max(2, h - inset * 2);
        roundedRect(ctx, x + inset, y + inset, 2, barHeight, 1F, accent);
        roundedRect(ctx, x + inset + 2, y + inset, 1, barHeight, 1F,
                Theme.alpha(accent, 0.35F));
    }

    public static void panel(GuiGraphics ctx, int x, int y, int w, int h) {
        rect(ctx, x, y, w, h, Theme.SURFACE);
        gradientV(ctx, x, y, w, h, 0x26C4B4FF, 0x08C4B4FF);
        gradientV(ctx, x, y, w, max(1, h / 3), 0x1EFAF5FF, 0x00FAF5FF);
        rect(ctx, x, y, w, 1, Theme.BORDER_LIGHT);
        rect(ctx, x, y + h - 1, w, 1, Theme.BORDER_DARK);
        rect(ctx, x, y, 1, h, Theme.alpha(Theme.BORDER_LIGHT, 0.6F));
        rect(ctx, x + w - 1, y, 1, h, Theme.alpha(Theme.BORDER_LIGHT, 0.6F));
    }

    public static void panelAccent(GuiGraphics ctx, int x, int y, int w, int h, int accent) {
        panel(ctx, x, y, w, h);
        rect(ctx, x, y, 1, h, accent);
        rect(ctx, x + 1, y, 1, h, Theme.alpha(accent, 0.45F));
        rect(ctx, x + 2, y, 1, h, Theme.alpha(accent, 0.18F));
    }

    public static void shadow(GuiGraphics ctx, int x, int y, int w, int h, int size) {
        for (int i = 0; i < size; i++) {
            float falloff = 1F - (float) i / size;
            int color = (int) (0x55 * falloff * falloff) << 24;
            rect(ctx, x + i + 1, y + h + i, w + size - i - 1, 1, color);
            rect(ctx, x + w + i, y + i + 1, 1, h + size - i - 1, color);
        }
    }

    public static void progressBar(GuiGraphics ctx, int x, int y, int w, int h,
                                   float progress, int color) {
        float clamped = Mth.clamp(progress, 0F, 1F);
        rect(ctx, x, y, w, h, 0x66000000);
        int filled = Math.round(w * clamped);
        if (filled > 0) {
            gradientV(ctx, x, y, filled, h, Theme.alpha(color, 0.75F), color);
        }
        outline(ctx, x, y, w, h, Theme.alpha(color, 0.35F));
    }

    public static int textWidth(String text) {
        return font().width(text);
    }

    public static void text(GuiGraphics ctx, String text, int x, int y, int color) {
        ctx.drawString(font(), Component.literal(text), x, y, tint(color), false);
    }

    public static void textShadow(GuiGraphics ctx, String text, int x, int y, int color) {
        ctx.drawString(font(), text, x, y, tint(color), true);
    }

    public static void textCentered(GuiGraphics ctx, String text, int cx, int y, int color) {
        ctx.drawString(font(), text, cx - (textWidth(text) - 1) / 2, y, tint(color), false);
    }

    public static void textRight(GuiGraphics ctx, String text, int rightX, int y, int color) {
        ctx.drawString(font(), text, rightX - textWidth(text), y, tint(color), false);
    }

    public static void title(GuiGraphics ctx, String text, int x, int y, float scale, int color) {
        Component styled = Component.literal(text).setStyle(Theme.TITLE_STYLE);
        ctx.pose().pushPose();
        ctx.pose().translate(x, y, 0);
        ctx.pose().scale(scale, scale, 1F);
        ctx.drawString(font(), styled, 0, 0, tint(color), true);
        ctx.pose().popPose();
    }

    public static int titleWidth(String text, float scale) {
        return Math.round(font().width(Component.literal(text).setStyle(Theme.TITLE_STYLE)) * scale);
    }

    public static void titleCentered(GuiGraphics ctx, String text, int cx, int y,
                                     float scale, int color) {
        title(ctx, text, cx - (titleWidth(text, scale) - 1) / 2, y, scale, color);
    }

    public static boolean hovered(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static float pulse(long periodMs) {
        double phase = (System.currentTimeMillis() % periodMs) / (double) periodMs;
        return (float) ((1D - Math.cos(phase * Math.PI * 2D)) / 2D);
    }

    private static int clampRadius(int radius, int w, int h) {
        return max(0, min(radius, min(w, h) / 2));
    }

    /** Emits a GUI quad whose Z component carries the radius to the SDF shader. */
    public static void drawShaderQuad(GuiGraphics ctx, RenderType type, int x, int y, int w, int h,
                                       float radius, int top, int bottom) {
        RoundedQuadRenderState quad = new RoundedQuadRenderState(
                ctx.pose().last().pose(), x, y, w, h, radius, tint(top), tint(bottom));
        quad.setupVertices(ctx.bufferSource().getBuffer(type));
        ctx.bufferSource().endBatch(type);
    }

    private static int roundedInset(int row, int height, int radius) {
        if (radius == 0 || (row >= radius && row < height - radius)) {
            return 0;
        }
        int edgeRow = row < radius ? row : height - row - 1;
        float distance = radius - edgeRow - 0.5F;
        return max(0, (int) Math.ceil(radius - Math.sqrt(radius * radius - distance * distance)));
    }
}
