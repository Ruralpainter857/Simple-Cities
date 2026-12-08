package net.purple_network.simplecities.gui.components;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.utils.RenderUtils;

/**
 * Vertical scrollable list container.
 *
 * Fixes:
 *  - updateLayout() uses dynamic getX/getY (not stale position)
 *  - Scroll via mouse wheel; content is scissor-clipped
 *  - Optional scrollbar
 */
public class YteriaList extends YteriaContainer {

    private int scrollOffset = 0;
    private boolean scrollable = true;
    private int scrollbarWidth = 4;
    private int scrollbarColor = 0x882ECC71;

    public YteriaList(int x, int y, int width, int height, String id) {
        super(x, y, width, height, id);
    }

    public YteriaList setScrollable(boolean s) { this.scrollable = s; return this; }

    // ─── Layout ──────────────────────────────────────────────────────────────

    @Override
    protected void updateLayout() {
        int currentY = getY() + padding - scrollOffset;
        for (AbstractWidget child : children) {
            child.setX(getX() + padding);
            child.setY(currentY);
            currentY += child.getHeight() + spacing;
        }
    }

    private int getTotalContentHeight() {
        int total = padding * 2;
        for (AbstractWidget child : children) {
            total += child.getHeight() + spacing;
        }
        return total;
    }

    private int getMaxScroll() {
        return Math.max(0, getTotalContentHeight() - height);
    }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Background (optional)
        Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height, 10, 10, borderColor, bgColor);


        // Clip children to list bounds
        net.purple_network.simplecities.gui.YteriaScreen.enableScaledScissor(graphics, getX(), getY(), getX() + width, getY() + height);
        for (AbstractWidget child : children) {
            child.render(graphics, mouseX, mouseY, partialTick);
        }
        graphics.disableScissor();

        // Scrollbar
        if (scrollable && getMaxScroll() > 0) {
            int totalH = getTotalContentHeight();
            int barH   = Math.max(20, height * height / totalH);
            int barY   = getY() + (int)((float) scrollOffset / getMaxScroll() * (height - barH));
            int barX   = getX() + width - scrollbarWidth - 1;
            RenderUtils.drawRoundedRect(graphics, barX, getY(), scrollbarWidth, height,10, 0x33FFFFFF);
            RenderUtils.drawRoundedRect(graphics, barX, barY, scrollbarWidth, barH,10, scrollbarColor);
        }


    }

    // ─── Scroll ──────────────────────────────────────────────────────────────

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!scrollable || !isMouseOver(mouseX, mouseY)) return false;

        // First try children (nested scroll)
        for (AbstractWidget child : children) {
            if (child instanceof YteriaList nested && nested.isMouseOver(mouseX, mouseY)) {
                if (nested.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
            }
        }

        int oldOffset = scrollOffset;
        scrollOffset = Math.max(0, Math.min(getMaxScroll(), scrollOffset - (int)(scrollY * 12)));
        if (scrollOffset != oldOffset) {
            updateLayout();
        }
        return true;
    }

    // ─── Mouse events (account for scrolling) ────────────────────────────────

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Only process if within the visible area
        if (!isMouseOver(mouseX, mouseY)) return false;
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
