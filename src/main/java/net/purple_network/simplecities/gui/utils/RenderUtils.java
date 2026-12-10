package net.purple_network.simplecities.gui.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.gui.Draw;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import java.io.IOException;

@EventBusSubscriber(modid = Simplecities.MOD_ID, value = Dist.CLIENT)
public class RenderUtils {
    public static ShaderInstance blurShader;

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("simplecities", "blur"), DefaultVertexFormat.POSITION_TEX_COLOR), shader -> {
                blurShader = shader;
            });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ─── Basic Shapes ───────────────────────────────────────────────────────────

    public static void drawRect(GuiGraphics g, int x, int y, int w, int h, int color) {
        Draw.rect(g, x, y, w, h, color);
    }

    public static void drawOutline(GuiGraphics g, int x, int y, int w, int h, int t, int color) {
        Draw.outline(g, x, y, w, h, color);
    }

    // ─── Gradients ──────────────────────────────────────────────────────────────

    public static void drawGradientV(GuiGraphics g, int x, int y, int w, int h, int colorTop, int colorBot) {
        Draw.gradientV(g, x, y, w, h, colorTop, colorBot);
    }

    public static void drawGradientH(GuiGraphics g, int x, int y, int w, int h, int colorLeft, int colorRight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = g.pose().last().pose();
        buf.addVertex(mat, x,     y,     0).setColor(colorLeft);
        buf.addVertex(mat, x,     y + h, 0).setColor(colorLeft);
        buf.addVertex(mat, x + w, y + h, 0).setColor(colorRight);
        buf.addVertex(mat, x + w, y,     0).setColor(colorRight);
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }

    // ─── Rounded Rectangles ─────────────────────────────────────────────────────

    public static void drawRoundedRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        Draw.roundedRect(g, x, y, w, h, r, color);
    }

    /** Draw a rectangle through the blur shader (used for square Lunar-style panels). */

    public static void drawRoundedOutline(GuiGraphics g, int x, int y, int w, int h, int r, int t, int color) {
        Draw.roundedOutline(g, x, y, w, h, r, t, color);
    }

    // ─── Lunar-Style Widget Backdrop ────────────────────────────────────────────

    /**
     * Dark liquid-glass HUD backdrop: real gaussian blur of the game framebuffer
     * + near-black tint + subtle green accent glow + thin highlighted border.
     */
    public static void drawWidgetBackdrop(GuiGraphics g, int x, int y, int w, int h) {
        if (blurShader != null) {
            //fillShader(g, x, y, w, h, 0x660A0A0A, cfg.blurRadius);
        } else {
            drawRect(g, x, y, w, h, 0xB30A0A0A);
        }

        // 2. Subtle green accent wash so the glass reads as themed
        drawGradientV(g, x, y, w, h, 0x2237BC7D, 0x0837BC7D);

        // 3. Inner top highlight (very soft shine along the top)
        drawGradientV(g, x, y, w, Math.max(1, h / 3), 0x22FFFFFF, 0x00FFFFFF);

        // 4. Border — crisp 1px with a greenish tint on the top edge
        drawRect(g, x,         y,         w, 1, 0x55FFFFFF);
        drawRect(g, x,         y + h - 1, w, 1, 0x55000000);
        drawRect(g, x,         y,         1, h, 0x33FFFFFF);
        drawRect(g, x + w - 1, y,         1, h, 0x33FFFFFF);
    }

    /** Like {@link #drawWidgetBackdrop} but with a coloured left accent strip (2px). */
    public static void drawWidgetBackdropAccent(GuiGraphics g, int x, int y, int w, int h, int accent) {
        drawWidgetBackdrop(g, x, y, w, h);
        // 2px bright accent strip + soft glow to the right
        drawRect(g, x, y, 1, h, accent);
        drawRect(g, x + 1, y, 1, h, withAlpha(accent, 0.45f));
        drawRect(g, x + 2, y, 1, h, withAlpha(accent, 0.18f));
    }

    public static void drawShadow(GuiGraphics g, int x, int y, int w, int h, int size) {
        int baseColor = 0xAA000000;
        for (int i = 0; i < size; i++) {
            float s = 1.0f - (float) i / size;
            int a = (int)(((baseColor >> 24) & 0xFF) * s * s);
            int c = (a << 24);
            g.fill(x + i, y + h + i, x + w - i + size - i, y + h + i + 1, c);
            g.fill(x + w + i, y + i, x + w + i + 1, y + h - i + size - i, c);
        }
    }

    @Deprecated
    public static void drawGlow(GuiGraphics g, int x, int y, int w, int h, int size, int color, boolean animated) {}
    public static void drawFilledArc(GuiGraphics g, int cx, int cy, int r, int startDeg, int endDeg, int color) {}

    // ─── GPU Shapes ──────────────────────────────────────────────────────────────

    public static void drawCircle(GuiGraphics g, float cx, float cy, float r, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = g.pose().last().pose();
        buf.addVertex(mat, cx, cy, 0).setColor(color);
        int seg = 48;
        for (int i = 0; i <= seg; i++) {
            float a = (float)(i * Math.PI * 2 / seg);
            buf.addVertex(mat, cx + (float)Math.cos(a) * r, cy + (float)Math.sin(a) * r, 0).setColor(color);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }

    public static void drawRing(GuiGraphics g, float cx, float cy, float outerR, float innerR, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = g.pose().last().pose();
        int seg = 48;
        for (int i = 0; i <= seg; i++) {
            float a = (float)(i * Math.PI * 2 / seg);
            float cosA = (float)Math.cos(a), sinA = (float)Math.sin(a);
            buf.addVertex(mat, cx + cosA * outerR, cy + sinA * outerR, 0).setColor(color);
            buf.addVertex(mat, cx + cosA * innerR, cy + sinA * innerR, 0).setColor(color);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }

    public static void drawTriangle(GuiGraphics g, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = g.pose().last().pose();
        buf.addVertex(mat, x1, y1, 0).setColor(color);
        buf.addVertex(mat, x2, y2, 0).setColor(color);
        buf.addVertex(mat, x3, y3, 0).setColor(color);
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }

    public static void drawPolygon(GuiGraphics g, float[] xs, float[] ys, int color) {
        if (xs.length < 3) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = g.pose().last().pose();
        for (int i = 0; i < xs.length; i++) {
            buf.addVertex(mat, xs[i], ys[i], 0).setColor(color);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }

    public static void drawCheckmark(GuiGraphics g, int x, int y, int size, int color) {
        float s = size / 10.0f;
        drawThickLine(g, (int)(x + 1*s), (int)(y + 5*s), (int)(x + 3*s), (int)(y + 7*s), color);
        drawThickLine(g, (int)(x + 3*s), (int)(y + 7*s), (int)(x + 9*s), (int)(y + 1*s), color);
    }

    private static void drawThickLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int dx = Math.abs(x2 - x1), dy = Math.abs(y2 - y1);
        int steps = Math.max(dx, dy);
        if (steps == 0) { g.fill(x1, y1, x1 + 2, y1 + 2, color); return; }
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / steps;
            int y = y1 + (y2 - y1) * i / steps;
            g.fill(x, y, x + 2, y + 2, color);
        }
    }

    // ─── Utilities ──────────────────────────────────────────────────────────────

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aA = (a >> 24) & 0xFF, rA = (a >> 16) & 0xFF, gA = (a >> 8) & 0xFF, bA = a & 0xFF;
        int aB = (b >> 24) & 0xFF, rB = (b >> 16) & 0xFF, gB = (b >> 8) & 0xFF, bB = b & 0xFF;
        return ((int)(aA + (aB - aA) * t) << 24)
             | ((int)(rA + (rB - rA) * t) << 16)
             | ((int)(gA + (gB - gA) * t) << 8)
             |  (int)(bA + (bB - bA) * t);
    }

    public static int withAlpha(int color, float factor) {
        int a = (int)(((color >> 24) & 0xFF) * factor);
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int hoverColor(int base, int hover, boolean isHovered) {
        return isHovered ? hover : base;
    }
}
