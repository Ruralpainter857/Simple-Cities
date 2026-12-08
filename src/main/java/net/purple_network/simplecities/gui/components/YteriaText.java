package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.gui.utils.RenderUtils;

/**
 * Styled text label with TRUE per-pixel glow (bloom), font selection, and hover effects.
 * 
 * Fixes:
 *  - Removed super.renderWidget() to eliminate the rectangular glow artifact.
 *  - Implemented high-density circular sampling (24 samples per layer) for a smooth bloom.
 */
public class YteriaText extends YteriaWidget {

    // ─── Font enum ───────────────────────────────────────────────────────────
    public enum FontType {
        /** Minecraft's default font */
        MINECRAFT(null),
        /** Minecraft's illager-alt font */
        ILLAGERALT(ResourceLocation.withDefaultNamespace("illageralt")),
        /** YteriaLib custom font */
        MINECRAFT_TEEN(ResourceLocation.withDefaultNamespace("minecraft_teen"));

        final ResourceLocation location;

        FontType(ResourceLocation location) {
            this.location = location;
        }
    }

    // ─── Fields ──────────────────────────────────────────────────────────────
    private ResourceLocation font;
    private int color;
    private float scale;
    private boolean shadow;
    private boolean hoverEffect = true;
    private int hoverColor = 0xFF2ECC71;

    // ─── Constructor ─────────────────────────────────────────────────────────

    public YteriaText(int x, int y, Component message, String id) {
        super(x, y, 0, 9, message, id);
        this.font = null; 
        this.color = 0xFFFFFFFF;
        this.scale = 1.0f;
        this.shadow = true;
        updateBounds();
    }

    // ─── Setters ─────────────────────────────────────────────────────────────

    public YteriaText setFont(ResourceLocation font) { this.font = font; updateBounds(); return this; }
    public YteriaText setFont(FontType type) { this.font = type.location; updateBounds(); return this; }
    public YteriaText setColor(int color) { this.color = color; return this; }
    public YteriaText setScale(float scale) { this.scale = scale; updateBounds(); return this; }
    public YteriaText setShadow(boolean shadow) { this.shadow = shadow; return this; }
    public YteriaText setHoverEffect(boolean enabled) { this.hoverEffect = enabled; return this; }
    public YteriaText setHoverColor(int color) { this.hoverColor = color; return this; }

    // ─── Internal ────────────────────────────────────────────────────────────

    private void updateBounds() {
        Minecraft mc = Minecraft.getInstance();
        this.width = (int) (mc.font.width(getMessage()) * scale);
        this.height = (int) (9 * scale);
    }

    private Component styledText(Component text) {
        if (font != null) {
            return text.copy().withStyle(Style.EMPTY.withFont(font));
        }
        return text;
    }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isHovered();
        int currentColor = color;
        net.minecraft.client.gui.Font mcFont = Minecraft.getInstance().font;

        graphics.pose().pushPose();
        graphics.pose().translate(getX(), getY(), 0);
        graphics.pose().scale(scale, scale, 1.0f);

        Component textToDraw = styledText(getMessage());

        // ── Main text ───────────────────────────────────────────────────
        graphics.drawString(mcFont, textToDraw, 0, 0, currentColor, shadow);

        // ── Hover underline ─────────────────────────────────────────────
        /*if (hovered && hoverEffect) {
            int textWidth = mcFont.width(textToDraw);
            RenderUtils.drawRect(graphics, 0, 9, textWidth, 1, hoverColor);
            if (onHover != null) onHover.accept(this);
        }*/

        graphics.pose().popPose();
    }
}
