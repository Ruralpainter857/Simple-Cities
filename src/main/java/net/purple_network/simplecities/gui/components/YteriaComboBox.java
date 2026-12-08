package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.YteriaScreen;
import net.purple_network.simplecities.gui.utils.RenderUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dropdown ComboBox widget — rewritten from scratch.
 *
 * Key fixes vs previous version:
 *  - justClosed guard prevents the close→reopen bug when clicking the button
 *    while the dropdown is open (the screen closes the modal, then the click
 *    falls through to the ComboBox which would re-open it)
 *  - Dropdown renders as overlay via IOverlayRenderer (outside container scissor)
 *  - parentScreen gracefully handled (null = no overlay, no crash)
 *  - Scroll support inside the dropdown
 */
public class YteriaComboBox extends YteriaWidget implements YteriaScreen.IOverlayRenderer {

    private static final int MAX_VISIBLE = 5;

    // ─── State ───────────────────────────────────────────────────────────────
    private List<String> options;
    private int selectedIndex;
    private boolean expanded = false;
    private int dropdownScrollOffset = 0;
    private Consumer<Integer> onSelect;
    private int accentColor = 0xFF2ECC71;

    // Guard: prevents re-opening on the same click that closed the dropdown.
    // Set to true when collapse() is called (via closeOverlay or directly).
    // Cleared per-frame in renderWidget.
    private boolean justClosed = false;

    // Hover animation
    private long hoverStart = 0;
    private boolean wasHovered = false;

    // ─────────────────────────────────────────────────────────────────────────

    public YteriaComboBox(int x, int y, int width, int height,
                          List<String> options, int initial, String id,
                          Consumer<Integer> onSelect) {
        super(x, y, width, height, Component.empty(), id);
        this.options       = new ArrayList<>(options);
        this.selectedIndex = Math.max(0, Math.min(initial, options.size() - 1));
        this.onSelect      = onSelect;
    }

    // ─── Builder setters ─────────────────────────────────────────────────────

    public YteriaComboBox setOptions(List<String> options) {
        this.options = new ArrayList<>(options);
        this.selectedIndex = Math.min(selectedIndex, Math.max(0, options.size() - 1));
        collapse();
        return this;
    }

    public YteriaComboBox setAccentColor(int c) { this.accentColor = c; return this; }
    public int    getSelectedIndex() { return selectedIndex; }
    public String getSelectedValue() {
        return (options.isEmpty() || selectedIndex < 0) ? "" : options.get(selectedIndex);
    }
    public boolean isExpanded() { return expanded; }

    // ─── Expand / Collapse ───────────────────────────────────────────────────

    private void expand() {
        if (options.isEmpty()) return;
        expanded = true;
        dropdownScrollOffset = 0;
        // Scroll so that selected item is visible
        if (selectedIndex >= MAX_VISIBLE) {
            dropdownScrollOffset = Math.min(selectedIndex, options.size() - MAX_VISIBLE);
        }
        // Determine direction: open UP if not enough space below
        int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int neededBelow = Math.min(MAX_VISIBLE, options.size()) * height + 4;
        openUp = (getY() + height + neededBelow > screenH) && (getY() - neededBelow >= 0);
        if (parentScreen != null) {
            parentScreen.setModalWidget(this);
        }
    }

    private void collapse() {
        if (!expanded) return;
        expanded = false;
        justClosed = true;
        if (parentScreen != null) {
            parentScreen.setModalWidget(null);
        }
    }

    // ─── Parent screen propagation ───────────────────────────────────────────

    @Override
    public void setParentScreen(YteriaScreen screen) {
        super.setParentScreen(screen);
        if (screen == null && expanded) {
            expanded = false;
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  RENDERING — main button
    // ═══════════════════════════════════════════════════════════════════════════

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Clear the justClosed guard every frame so it only blocks the
        // mouseClicked call that happens in the SAME event dispatch as close.
        // (renderWidget runs once per frame, after all events are processed)
        justClosed = false;

        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        boolean hovered = isHovered();
        if (hovered && !wasHovered) { hoverStart = System.currentTimeMillis(); wasHovered = true; }
        else if (!hovered) wasHovered = false;
        float hoverT = (hovered || expanded)
                ? Math.min(1f, (System.currentTimeMillis() - hoverStart) / 120f) : 0f;
        if (expanded) hoverT = 1f;

        // Border
        int border = expanded ? accentColor
                : (hovered ? RenderUtils.lerpColor(0xFF303040, accentColor, hoverT) : 0xFF454545);

        // Background
        Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height, 10,3, border, 0xFF1C1C28);

        //RenderUtils.drawRoundedOutline(graphics, getX(), getY(), width, height, 3, 1, border);

        Font font = Minecraft.getInstance().font;

        // Selected text (ellipsis-clipped)
        String selected = options.isEmpty() ? "-" : options.get(selectedIndex);
        String clipped  = font.plainSubstrByWidth(selected, width - 22);
        graphics.drawString(font, clipped, getX() + 8, getY() + (height - 8) / 2, 0xFFFFFFFF, false);

        // Arrow
        String arrow     = expanded ? "\u25B2" : "\u25BC";
        int    arrowColor = expanded ? accentColor : 0xFF888899;
        graphics.drawString(font, arrow, getX() + width - 14, getY() + (height - 8) / 2, arrowColor, false);

        // Accent bar when expanded
        if (expanded) {
            RenderUtils.drawRoundedRect(graphics, getX(), getY() + 3, 2, height - 6, 5, accentColor);
        }

        renderPostOverlay(graphics);
        if (hovered && onHover != null) onHover.accept(this);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  OVERLAY RENDERING — dropdown list
    // ═══════════════════════════════════════════════════════════════════════════

    /** Whether the dropdown opens upward (computed in expand()). */
    private boolean openUp = false;

    private int dropdownStartY() {
        int visible = Math.min(MAX_VISIBLE, options.size());
        int totalH  = visible * height + 2;
        return openUp ? getY() - totalH - 2 : getY() + height + 2;
    }

    private int dropdownTotalH() {
        return Math.min(MAX_VISIBLE, options.size()) * height + 2;
    }

    @Override
    public void renderOverlay(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!expanded || options.isEmpty()) return;

        Font font    = Minecraft.getInstance().font;
        int  visible = Math.min(MAX_VISIBLE, options.size());
        int  itemH   = height;
        int  totalH  = dropdownTotalH();
        int  startY  = dropdownStartY();

        // Push to high Z so it renders above everything
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);

        // Shadow
        RenderUtils.drawShadow(graphics, getX(), startY, width, totalH, 6);

        // Background
        Draw.roundedRectWithBorder(graphics, getX(), startY, width, totalH, 10,5,
                RenderUtils.withAlpha(accentColor, 0.7f), 0xF5080810);
        //RenderUtils.drawRoundedOutline(graphics, getX(), startY, width, totalH, 5, 1,
                //RenderUtils.withAlpha(accentColor, 0.7f));

        // Items
        for (int i = 0; i < visible; i++) {
            int idx = i + dropdownScrollOffset;
            if (idx >= options.size()) break;

            int     itemY       = startY + 1 + i * itemH;
            boolean itemHovered = mouseX >= getX() && mouseX < getX() + width
                               && mouseY >= itemY && mouseY < itemY + itemH;
            boolean isSelected  = idx == selectedIndex;

            // Item background
            if (isSelected) {
                RenderUtils.drawRect(graphics, getX() + 1, itemY, width - 2, itemH,
                        RenderUtils.withAlpha(accentColor, 0.18f));
            } else if (itemHovered) {
                RenderUtils.drawRect(graphics, getX() + 1, itemY, width - 2, itemH, 0xFF16162A);
            }

            // Selected indicator bar
            if (isSelected) {
                RenderUtils.drawRoundedRect(graphics, getX() + 1, itemY + 2, 2, itemH - 4, 5, accentColor);
            }

            // Text
            int    textColor = isSelected ? accentColor : (itemHovered ? 0xFFFFFFFF : 0xFFCCCCCC);
            String itemText  = font.plainSubstrByWidth(options.get(idx), width - 20);
            graphics.drawString(font, itemText, getX() + 10, itemY + (itemH - 8) / 2, textColor, false);
        }

        // Scrollbar
        if (options.size() > MAX_VISIBLE) {
            int trackH   = totalH - 4;
            int barH     = Math.max(12, trackH * MAX_VISIBLE / options.size());
            int maxScroll = options.size() - MAX_VISIBLE;
            int barY     = startY + 2 + (int)((float) dropdownScrollOffset / maxScroll * (trackH - barH));
            RenderUtils.drawRect(graphics, getX() + width - 5, startY + 2, 2, trackH, 0x22FFFFFF);
            RenderUtils.drawRect(graphics, getX() + width - 5, barY,       2, barH,
                    RenderUtils.withAlpha(accentColor, 0.6f));
        }

        graphics.pose().popPose();
    }

    @Override
    public boolean isMouseOverOverlay(double mouseX, double mouseY) {
        if (!expanded) return false;
        int totalH  = dropdownTotalH();
        int startY  = dropdownStartY();
        return mouseX >= getX() && mouseX < getX() + width
            && mouseY >= startY && mouseY < startY + totalH;
    }

    @Override
    public void closeOverlay() {
        collapse();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  MOUSE EVENTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !active) return false;

        // ── Click on dropdown item ──────────────────────────────────────────
        if (expanded && isMouseOverOverlay(mouseX, mouseY)) {
            int startY = dropdownStartY() + 1;
            for (int i = 0; i < Math.min(MAX_VISIBLE, options.size()); i++) {
                int idx   = i + dropdownScrollOffset;
                if (idx >= options.size()) break;
                int itemY = startY + i * height;
                if (mouseX >= getX() && mouseX < getX() + width
                        && mouseY >= itemY && mouseY < itemY + height) {
                    selectedIndex = idx;
                    if (onSelect != null) onSelect.accept(idx);
                    collapse();
                    return true;
                }
            }
            return true; // Click was in overlay area but between items
        }

        // ── Click on main button ────────────────────────────────────────────
        if (isMouseOver(mouseX, mouseY)) {
            if (justClosed) {
                justClosed = false;
                return true;
            }
            if (expanded) {
                collapse();
            } else {
                expand();
            }
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (expanded) {
            if (isMouseOverOverlay(mouseX, mouseY) || isMouseOver(mouseX, mouseY)) {
                int maxScroll = Math.max(0, options.size() - MAX_VISIBLE);
                dropdownScrollOffset = Math.max(0, Math.min(maxScroll,
                        dropdownScrollOffset - (int) Math.signum(scrollY)));
                return true;
            }
            collapse();
            return true;
        }
        return false;
    }

    // ─── Focus ───────────────────────────────────────────────────────────────

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused && expanded) {
            collapse();
        }
    }
}
