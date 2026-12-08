package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.utils.RenderUtils;

/**
 * Card widget — a styled panel with a title header and vertical list of children.
 *
 * Usage:
 *   YteriaCard card = new YteriaCard(x, y, 200, 120, Component.literal("Settings"), "card1");
 *   card.addChild(new YteriaCheckBox(...));
 *   addYteriaWidget(card);
 */
public class YteriaCard extends YteriaContainer {

    private static final int TITLE_H = 22;

    private final Component title;
    private int bgColor       = 0xFF12121E;
    private int headerBgColor = 0xFF0E0E1A;
    private int accentColor   = 0xFF2ECC71;
    private int titleColor    = 0xFFEEEEEE;
    private int borderColor   = 0xFF252538;

    public YteriaCard(int x, int y, int width, int height, Component title, String id) {
        super(x, y, width, height, id);
        this.title = title;
        this.padding = 6;
        this.spacing = 5;
    }

    // ─── Builder ─────────────────────────────────────────────────────────────

    public YteriaCard setAccentColor(int c)   { this.accentColor = c;   return this; }
    public YteriaCard setHeaderColor(int c)   { this.headerBgColor = c; return this; }
    public YteriaCard setCardBgColor(int c)   { this.bgColor = c;       return this; }
    public YteriaCard setTitleColor(int c)    { this.titleColor = c;    return this; }

    // ─── Layout ──────────────────────────────────────────────────────────────

    @Override
    protected void updateLayout() {
        int startY = getY() + TITLE_H + padding;
        for (AbstractWidget child : children) {
            child.setX(getX() + padding);
            child.setY(startY);
            startY += child.getHeight() + spacing;
        }
    }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Card body
        Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height, 10, 8,borderColor, bgColor);

        // Header
        RenderUtils.drawRoundedRect(graphics, getX(), getY(), width, TITLE_H, 5, headerBgColor);
        // Fill bottom half of header (no rounded bottom)
        RenderUtils.drawRoundedRect(graphics, getX(), getY() + TITLE_H / 2, width, TITLE_H / 2 + 1,5, headerBgColor);

        // Accent left stripe
        RenderUtils.drawRoundedRect(graphics, getX(), getY() + 4, 3, TITLE_H - 8, 5, accentColor);

        // Accent separator below header
        RenderUtils.drawRoundedRect(graphics, getX() + 3, getY() + TITLE_H, width - 3, 1,2, accentColor);

        // Border
        //RenderUtils.drawRoundedOutline(graphics, getX(), getY(), width, height, 5, 1, borderColor);

        // Title
        Minecraft mc = Minecraft.getInstance();
        graphics.drawString(mc.font, title, getX() + 10, getY() + (TITLE_H - 8) / 2, titleColor, false);

        for (AbstractWidget child : children) {
            child.render(graphics, mouseX, mouseY, partialTick);
        }
    }
}
