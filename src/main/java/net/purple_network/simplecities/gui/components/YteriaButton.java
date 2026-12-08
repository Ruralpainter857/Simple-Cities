package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.LumaButton;
import net.purple_network.simplecities.gui.Theme;
import net.purple_network.simplecities.gui.utils.RenderUtils;

/**
 * Styled clickable button with multiple visual modes.
 *
 * Styles:
 *  - SOLID   : filled background (default)
 *  - OUTLINE : transparent with colored border
 *  - GHOST   : no background, no border, text only with hover underline
 */
public class YteriaButton extends YteriaWidget {

    public enum Style { SOLID, OUTLINE, GHOST}

    private Style style = Style.SOLID;

    // Colors
    private int bgColor     = 0xFF1C1C28;
    private int hoverBgColor= 0xFF272738;
    private int accentColor = 0xFF2ECC71;
    private int textColor   = 0xFFDDDDDD;
    private int hoverTextColor = 0xFFFFFFFF;

    // Optional icon
    private ResourceLocation icon = null;
    private int iconSize = 10;

    // Hover animation
    private long hoverStart = 0;
    private boolean wasHovered = false;

    public YteriaButton(int x, int y, int width, int height, Component message, String id) {
        super(x, y, width, height, message, id);
    }

    // ─── Builder ─────────────────────────────────────────────────────────────

    public YteriaButton setStyle(Style s)             { this.style = s; return this; }
    public YteriaButton setIcon(ResourceLocation icon){ this.icon = icon; return this; }
    public YteriaButton setIconSize(int size)         { this.iconSize = size; return this; }
    public YteriaButton setColors(int bg, int hoverBg, int accent, int text) {
        this.bgColor      = bg;
        this.hoverBgColor = hoverBg;
        this.accentColor  = accent;
        this.textColor    = text;
        return this;
    }
    public YteriaButton setAccentColor(int color) { this.accentColor = color; return this; }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        boolean hovered = isHovered();

        // Track hover animation
        if (hovered && !wasHovered) { hoverStart = System.currentTimeMillis(); wasHovered = true; }
        else if (!hovered) wasHovered = false;
        float hoverT = hovered ? Math.min(1.0f, (System.currentTimeMillis() - hoverStart) / 120.0f) : 0.0f;

        int r = cornerRadius > 0 ? cornerRadius : 8;

        switch (style) {
            case SOLID -> {
                int bg = RenderUtils.lerpColor(bgColor, hoverBgColor, hoverT);
                RenderUtils.drawRoundedRect(graphics, getX(), getY(), width, height, r, bg);
                
                // Bottom accent line - Subtle expansion on hover
                int lineColor = RenderUtils.lerpColor(0xFF2E2E3E, accentColor, hoverT);
                // Expands slightly from r to r-2 padding on hover
                int padding = (int) (r - (hoverT * 2));
                int lineW = width - padding * 2;
                RenderUtils.drawRoundedRect(graphics, getX() + padding, getY() + height - 2, lineW, 2,5, lineColor);
            }
            case OUTLINE -> {
                renderOutline(graphics, LumaButton.Kind.SECONDARY, getX(), getY(), getWidth(), getHeight(), isActive(),
                        hoverT, Component.empty());
                /*RenderUtils.drawRoundedRect(graphics, getX(), getY(), width, height, r,
                        RenderUtils.withAlpha(accentColor, hoverT * 0.15f));
                int borderColor = RenderUtils.lerpColor(0xFF404050, accentColor, hoverT);
                /*Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height, 10,  r,
                         borderColor, RenderUtils.withAlpha(accentColor, hoverT * 0.15f));
                RenderUtils.drawRoundedOutline(graphics, getX(), getY(), width, height, r, 1, borderColor);*/
            }
            case GHOST -> {
                // No background, no border
            }
        }

        // Draw icon (left side)
        int textOffsetX = 0;
        if (icon != null) {
            int iconX = getX() + 6;
            int iconY = getY() + (height - iconSize) / 2;
            graphics.blit(icon, iconX, iconY, 0, 0, iconSize, iconSize, iconSize, iconSize);
            textOffsetX = iconSize + 4;
        }

        // Draw label
        int lc = RenderUtils.lerpColor(textColor, hoverTextColor, hoverT);
        if (style == Style.GHOST) lc = RenderUtils.lerpColor(textColor, accentColor, hoverT);
        int textX = icon != null ? getX() + textOffsetX + 6 : getX() + width / 2;
        if (icon != null) {
            graphics.drawString(Minecraft.getInstance().font, getMessage(), textX, getY() + (height - 8) / 2, lc, false);
        } else {
            graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(), textX, getY() + (height - 8) / 2, lc);
        }

        // Ghost underline on hover
        if (style == Style.GHOST && hoverT > 0.1f) {
            int tw = Minecraft.getInstance().font.width(getMessage());
            RenderUtils.drawRect(graphics, getX() + (width - tw) / 2, getY() + height - 2, tw, 1,
                    RenderUtils.withAlpha(accentColor, hoverT));
        }

        if (hovered && onHover != null) onHover.accept(this);
    }

    public void renderOutline(GuiGraphics ctx, LumaButton.Kind kind, int x, int y, int w, int h, boolean active, float hover,
                              Component message){


        int accent = kind == LumaButton.Kind.DANGER ? Theme.ERROR : this.accentColor;

        // Flat surfaces, one hairline, nothing else. The only thing that moves
        // on hover is the tint, which is enough to read as interactive without
        // turning the menu into a light show.
        int base = kind == LumaButton.Kind.PRIMARY ? Theme.alpha(accent, 0.85F) : this.bgColor;
        int hovered = kind == LumaButton.Kind.PRIMARY ? accent : Theme.alpha(accent, 0.20F);

        int fill = Theme.lerp(base, hovered, hover);
        int border = Theme.lerp(kind == LumaButton.Kind.PRIMARY ? accent : 0x33FFFFFF, accent, hover);
        // The primary keeps its purple plate and a white label on top, which
        // reads as the one obvious action without shouting.
        int label = kind == LumaButton.Kind.PRIMARY
                ? 0xFFFFFFFF
                : Theme.lerp(Theme.TEXT, accent, hover);

        if (!active) {
            fill = 0x30000000;
            border = 0x22FFFFFF;
            label = Theme.TEXT_FAINT;
        }

        Draw.rect(ctx, x, y, w, h, fill);
        Draw.outline(ctx, x, y, w, h, border);

        Draw.titleCentered(ctx, message.getString(), x + w / 2, y + (h - 8) / 2, 1F, label);
    }
}
