package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.Theme;
import net.purple_network.simplecities.gui.YteriaScreen;
import net.purple_network.simplecities.gui.utils.RenderUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabbed panel widget — tabs along the top, swappable content below.
 *
 * Usage:
 *   YteriaTabPanel panel = new YteriaTabPanel(x, y, w, h, "panel");
 *   int tab0 = panel.addTab(Component.literal("Settings"));
 *   panel.addToTab(tab0, new YteriaCheckBox(...));
 */
public class YteriaTabPanel extends YteriaWidget {

    private static final int TAB_H = 24;

    private final List<Component>         tabLabels  = new ArrayList<>();
    private final List<List<AbstractWidget>> tabPages = new ArrayList<>();
    private int selectedTab   = 0;
    private int accentColor   = 0xFF2ECC71;

    // Focus tracking
    private AbstractWidget focusedChild = null;

    public YteriaTabPanel(int x, int y, int width, int height, String id) {
        super(x, y, width, height, Component.empty(), id);
    }

    // ─── Tab management ──────────────────────────────────────────────────────

    /** Adds a tab and returns its index. */
    public int addTab(Component label) {
        tabLabels.add(label);
        tabPages.add(new ArrayList<>());
        return tabLabels.size() - 1;
    }

    /** Adds a widget to a specific tab page with auto vertical layout. */
    public void addToTab(int tabIndex, AbstractWidget child) {
        if (tabIndex < 0 || tabIndex >= tabPages.size()) return;
        if (child instanceof YteriaWidget yw) {
            yw.setParentScreen(parentScreen);
        }
        tabPages.get(tabIndex).add(child);
        layoutTab(tabIndex);
    }

    public int getSelectedTab() { return selectedTab; }
    public void setSelectedTab(int i) {
        if (i >= 0 && i < tabLabels.size()) {
            selectedTab = i;
            clearFocus();
        }
    }

    public YteriaTabPanel setAccentColor(int c) { this.accentColor = c; return this; }

    // ─── Layout ──────────────────────────────────────────────────────────────

    private void layoutTab(int idx) {
        return;
        /*int startY = getY() + TAB_H + 8;
        for (AbstractWidget child : tabPages.get(idx)) {
            child.setX(getX() + 8);
            child.setY(startY);
            startY += child.getHeight() + 6;
        }*/
    }

    private void relayoutAll() {
        for (int i = 0; i < tabPages.size(); i++) layoutTab(i);
    }

    @Override
    public void setX(int x) { super.setX(x); relayoutAll(); }
    @Override
    public void setY(int y) { super.setY(y); relayoutAll(); }

    // ─── parentScreen propagation ─────────────────────────────────────────────

    @Override
    public void setParentScreen(YteriaScreen screen) {
        this.parentScreen = screen;
        for (List<AbstractWidget> page : tabPages) {
            for (AbstractWidget child : page) {
                if (child instanceof YteriaWidget yw) yw.setParentScreen(screen);
            }
        }
    }

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        // Content background
        Draw.roundedRectWithBorder(graphics, getX(), getY() + TAB_H, width, height - TAB_H,8,5,0xFF282840,
                Theme.alpha(0xFF12121E, 0.2F));
        //RenderUtils.drawRoundedOutline(graphics, getX(), getY() + TAB_H - 1, width, height - TAB_H + 1, 3, 1, 0xFF282840);

        // Draw tab buttons
        int numTabs = tabLabels.size();
        if (numTabs == 0) return;
        int tabW = width / numTabs;

        for (int i = 0; i < numTabs; i++) {
            int tabX   = getX() + i * tabW;
            boolean active   = i == selectedTab;
            boolean tabHover = mouseX >= tabX && mouseX < tabX + tabW
                            && mouseY >= getY() && mouseY < getY() + TAB_H;

            int bg = active ? 0xFF1E1E30 : (tabHover ? 0xFF161622 : 0xFF0E0E18);
            RenderUtils.drawRect(graphics, tabX, getY(), tabW, TAB_H, bg);

            // Active accent underline
            if (active) {
                RenderUtils.drawRoundedRect(graphics, tabX + 2, getY() + TAB_H - 2, tabW - 4, 2,2, accentColor);
            }

            // Tab separator
            if (i < numTabs - 1) {
                RenderUtils.drawRoundedRect(graphics, tabX + tabW - 1, getY() + 4, 1, TAB_H - 8,2, 0xFF303040);
            }

            int labelColor = active ? accentColor : (tabHover ? 0xFFCCCCCC : 0xFF888899);
            graphics.drawCenteredString(Minecraft.getInstance().font, tabLabels.get(i),
                    tabX + tabW / 2, getY() + (TAB_H - 8) / 2, labelColor);
        }

        // Top border for tab area
        RenderUtils.drawRect(graphics, getX(), getY(), tabW* numTabs, 1, 0xFF282840);
        RenderUtils.drawRect(graphics, getX(), getY() + TAB_H - 1, width, 1, 0xFF282840);

        // Render active tab children clipped to content area
        if (selectedTab < tabPages.size()) {
            net.purple_network.simplecities.gui.YteriaScreen.enableScaledScissor(graphics, getX(), getY() + TAB_H, getX() + width, getY() + height);
            for (AbstractWidget child : tabPages.get(selectedTab)) {
                child.render(graphics, mouseX, mouseY, partialTick);
            }
            graphics.disableScissor();
        }
    }

    // ─── Events ──────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int numTabs = tabLabels.size();
        if (numTabs > 0) {
            int tabW = width / numTabs;
            for (int i = 0; i < numTabs; i++) {
                int tabX = getX() + i * tabW;
                if (mouseX >= tabX && mouseX < tabX + tabW && mouseY >= getY() && mouseY < getY() + TAB_H) {
                    selectedTab = i;
                    clearFocus();
                    return true;
                }
            }
        }
        if (selectedTab < tabPages.size() && mouseY >= getY() + TAB_H) {
            for (AbstractWidget child : tabPages.get(selectedTab)) {
                if (child.mouseClicked(mouseX, mouseY, button)) {
                    if (focusedChild != null && focusedChild != child) focusedChild.setFocused(false);
                    focusedChild = child;
                    child.setFocused(true);
                    return true;
                }
            }
            // Clicked in content area but not on any child → unfocus
            if (isMouseOver(mouseX, mouseY)) {
                clearFocus();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (selectedTab < tabPages.size()) {
            for (AbstractWidget child : tabPages.get(selectedTab)) {
                if (child.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (selectedTab < tabPages.size()) {
            for (AbstractWidget child : tabPages.get(selectedTab)) {
                if (child.mouseReleased(mouseX, mouseY, button)) return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (focusedChild != null && focusedChild.mouseDragged(mouseX, mouseY, button, dx, dy)) return true;
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focusedChild != null && focusedChild.keyPressed(keyCode, scanCode, modifiers)) return true;
        return false;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (focusedChild != null && focusedChild.charTyped(c, modifiers)) return true;
        return false;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        // Restore child focus after the Screen's refocus cycle (false→true)
        if (focused && focusedChild != null) {
            focusedChild.setFocused(true);
        }
        // Don't clear focusedChild on !focused — mouseClicked handles that.
    }

    private void clearFocus() {
        if (focusedChild != null) {
            focusedChild.setFocused(false);
            focusedChild = null;
        }
    }
}
