package net.purple_network.simplecities.gui.components;


import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.YteriaScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract container widget that manages a list of child widgets.
 *
 * Key fixes vs previous version:
 *  - setParentScreen() propagates to ALL children (fixes ComboBox in List)
 *  - setX/setY() calls updateLayout() so nested containers reflow
 *  - focusedChild tracking for proper key/char routing
 *  - Optional background and border rendering
 */
public abstract class YteriaContainer extends YteriaWidget {

    protected final List<AbstractWidget> children = new ArrayList<>();
    protected int spacing = 5;
    protected int padding = 5;

    // Focus tracking — which child currently has keyboard focus
    protected AbstractWidget focusedChild = null;

    // Optional visuals
    protected int bgColor     = 0;    // 0 = transparent
    protected int borderColor = 0;
    protected int borderThick = 1;

    public YteriaContainer(int x, int y, int width, int height, String id) {
        super(x, y, width, height, Component.empty(), id);
    }

    // ─── Configuration ───────────────────────────────────────────────────────

    public YteriaContainer setSpacing(int spacing) { this.spacing = spacing; updateLayout(); return this; }
    public YteriaContainer setPadding(int padding) { this.padding = padding; updateLayout(); return this; }
    public YteriaContainer setBackground(int color) { this.bgColor = color; return this; }
    public YteriaContainer setBorder(int color, int thickness) { this.borderColor = color; this.borderThick = thickness; return this; }
    public void clearChildren() { children.clear(); focusedChild = null; updateLayout(); }

    // ─── Parent screen propagation (KEY FIX) ─────────────────────────────────

    @Override
    public void setParentScreen(YteriaScreen screen) {
        super.setParentScreen(screen);
        for (AbstractWidget child : children) {
            if (child instanceof YteriaWidget yw) {
                yw.setParentScreen(screen);
            }
        }
    }

    // ─── Position propagation (KEY FIX) ──────────────────────────────────────

    @Override
    public void setX(int x) {
        super.setX(x);
        updateLayout();
    }

    @Override
    public void setY(int y) {
        super.setY(y);
        updateLayout();
    }

    // ─── Child management ─────────────────────────────────────────────────────

    public void addChild(AbstractWidget widget) {
        if (widget instanceof YteriaWidget yw) {
            yw.setParentScreen(this.parentScreen);
        }
        children.add(widget);
        updateLayout();
    }

    protected abstract void updateLayout();

    // ─── Rendering ───────────────────────────────────────────────────────────

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        if (bgColor != 0) {
            Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height, 8, 10, borderColor, bgColor);
        }
        /*if (borderColor != 0) {
            RenderUtils.drawOutline(graphics, getX(), getY(), width, height, borderThick, borderColor);
        }*/

        for (AbstractWidget child : children) {
            child.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    // ─── Mouse events ────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isMouseOver(mouseX, mouseY)) return false;

        for (AbstractWidget child : children) {
            if (child.mouseClicked(mouseX, mouseY, button)) {
                // Transfer focus to this child
                if (focusedChild != null && focusedChild != child) {
                    focusedChild.setFocused(false);
                }
                focusedChild = child;
                child.setFocused(true);
                return true;
            }
        }
        // Clicked inside container but not on any child → unfocus current child
        if (focusedChild != null) {
            focusedChild.setFocused(false);
            focusedChild = null;
        }
        return true; // Consume the click (it was inside our bounds)
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (AbstractWidget child : children) {
            if (child.mouseReleased(mouseX, mouseY, button)) return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (focusedChild != null && focusedChild.mouseDragged(mouseX, mouseY, button, dx, dy)) return true;
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        for (AbstractWidget child : children) child.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (AbstractWidget child : children) {
            if (child.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
        }
        return false;
    }

    // ─── Keyboard events ─────────────────────────────────────────────────────

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focusedChild != null && focusedChild.keyPressed(keyCode, scanCode, modifiers)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (focusedChild != null && focusedChild.charTyped(c, modifiers)) return true;
        return super.charTyped(c, modifiers);
    }

    // ─── Focus management ────────────────────────────────────────────────────

    /**
     * CRITICAL: Minecraft's Screen.setFocused(widget) calls
     *   widget.setFocused(false)  then  widget.setFocused(true)
     * on EVERY click, even if the widget is already focused.
     *
     * If we cleared focusedChild on setFocused(false), we'd lose
     * the TextField cursor, ComboBox dropdown, and Slider drag target
     * on EVERY click. Instead, we keep the reference and restore
     * the child's focus when the container is refocused.
     *
     * Child focus is managed exclusively by mouseClicked (click on
     * a child → focus it, click empty space → clearFocus).
     */
    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused && focusedChild != null) {
            // Restore child focus after the refocus cycle
            focusedChild.setFocused(true);
        }
        // Note: we intentionally do NOT clear focusedChild on !focused.
        // mouseClicked and clearFocus handle that explicitly.
    }

    protected void clearChildFocus() {
        if (focusedChild != null) {
            focusedChild.setFocused(false);
            focusedChild = null;
        }
    }
}
