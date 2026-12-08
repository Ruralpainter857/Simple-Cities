package net.purple_network.simplecities.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.gui.components.YteriaWidget;
import net.purple_network.simplecities.gui.utils.RenderUtils;

/**
 * Base screen for all YteriaLib GUIs.
 *
 * Features:
 *  - Optional centered panel with accent borders
 *  - Theme color (accent) customizable
 *  - Modal widget system (for dropdown overlays)
 *  - Beautiful frosted-glass background
 *  - keyPressed lets focused widgets handle Escape before closing the screen
 *  - mouseScrolled forwards to modal overlay when present
 */
public abstract class YteriaScreen extends Screen {

    // ─── Theme ───────────────────────────────────────────────────────────────
    protected int backgroundColor = 0x88080C12;
    protected int panelColor     = 0xFF12161E;
    protected int accentColor    = 0xFF2ECC71;
    protected int panelBorder    = 0xFF1E2430;

    // ─── Panel geometry ──────────────────────────────────────────────────────
    protected int panelWidth  = -1;
    protected int panelHeight = -1;
    protected int panelX, panelY;

    public static final double TARGET_GUI_SCALE = 3.0;

    // ─── Modal overlay (e.g. ComboBox dropdown) ──────────────────────────────
    private IOverlayRenderer modalWidget;

    protected YteriaScreen(Component title) {
        super(title);
    }

    public float getGuiScaleFactor() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null) return 1.0F;
        double currentScale = mc.getWindow().getGuiScale();
        if (currentScale <= 0) return 1.0F;
        return (float) (TARGET_GUI_SCALE / currentScale);
    }

    public static void enableScaledScissor(GuiGraphics graphics, int minX, int minY, int maxX, int maxY) {
        float factor = 1.0F;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.screen instanceof YteriaScreen ys) {
            factor = ys.getGuiScaleFactor();
        }
        graphics.enableScissor(
                Math.round(minX * factor),
                Math.round(minY * factor),
                Math.round(maxX * factor),
                Math.round(maxY * factor)
        );
    }

    // ─── Configuration ───────────────────────────────────────────────────────

    public void setPanelSize(int width, int height) {
        this.panelWidth  = width;
        this.panelHeight = height;
    }

    public void setAccentColor(int color)  { this.accentColor = color; }
    public int  getAccentColor()           { return accentColor; }
    public void setPanelColor(int color)   { this.panelColor = color; }
    public void setBgColor(int color)      { this.backgroundColor = color; }

    // ─── Init ────────────────────────────────────────────────────────────────

    @Override
    protected void init() {
        // Clear stale modal reference (screen is being re-initialized e.g. on resize)
        modalWidget = null;

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getWindow() != null) {
            this.width = (int) Math.ceil(mc.getWindow().getScreenWidth() / TARGET_GUI_SCALE);
            this.height = (int) Math.ceil(mc.getWindow().getScreenHeight() / TARGET_GUI_SCALE);
        }

        if (panelWidth > 0 && panelHeight > 0) {
            this.panelX = (this.width  - panelWidth)  / 2;
            this.panelY = (this.height - panelHeight) / 2;
        } else {
            this.panelX      = 0;
            this.panelY      = 0;
            this.panelWidth  = this.width;
            this.panelHeight = this.height;
        }
    }

    // ─── Widget registration ─────────────────────────────────────────────────

    public <T extends GuiEventListener & Renderable & NarratableEntry> T addYteriaWidget(T widget) {
        if (widget instanceof YteriaWidget yw) {
            yw.setParentScreen(this);
        }
        return super.addRenderableWidget(widget);
    }

    // ─── Modal system ────────────────────────────────────────────────────────

    public void setModalWidget(IOverlayRenderer widget) {
        this.modalWidget = widget;
    }

    // ─── Screen overrides ────────────────────────────────────────────────────

    @Override
    public boolean isPauseScreen() { return false; }

    // ── Render ───────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float scaleFactor = getGuiScaleFactor();
        int scaledMouseX = Math.round(mouseX / scaleFactor);
        int scaledMouseY = Math.round(mouseY / scaleFactor);

        graphics.pose().pushPose();
        graphics.pose().scale(scaleFactor, scaleFactor, 1.0F);
        renderBackground(graphics, scaledMouseX, scaledMouseY, partialTick);
        super.render(graphics, scaledMouseX, scaledMouseY, partialTick);
        // Overlays (dropdowns etc.) are drawn AFTER everything else
        renderOverlays(graphics, scaledMouseX, scaledMouseY, partialTick);
        graphics.pose().popPose();
    }

    protected void renderOverlays(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (modalWidget != null) {
            modalWidget.renderOverlay(graphics, mouseX, mouseY, partialTick);
        }
    }

    // ── Mouse clicked ────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scaleFactor = getGuiScaleFactor();
        double sx = mouseX / scaleFactor;
        double sy = mouseY / scaleFactor;
        if (modalWidget != null) {
            // If inside the overlay → forward
            if (modalWidget.isMouseOverOverlay(sx, sy)) {
                if (((GuiEventListener) modalWidget).mouseClicked(sx, sy, button)) {
                    return true;
                }
            }
            // Click was outside → close the overlay, then let the click pass through
            modalWidget.closeOverlay();
            modalWidget = null;
            // Fall through to super to handle the actual click target
        }
        return super.mouseClicked(sx, sy, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        float scaleFactor = getGuiScaleFactor();
        return super.mouseReleased(mouseX / scaleFactor, mouseY / scaleFactor, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        float scaleFactor = getGuiScaleFactor();
        return super.mouseDragged(mouseX / scaleFactor, mouseY / scaleFactor, button, dragX / scaleFactor, dragY / scaleFactor);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        float scaleFactor = getGuiScaleFactor();
        super.mouseMoved(mouseX / scaleFactor, mouseY / scaleFactor);
    }

    // ── Mouse scrolled (KEY FIX: forward to overlay) ─────────────────────────

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float scaleFactor = getGuiScaleFactor();
        double sx = mouseX / scaleFactor;
        double sy = mouseY / scaleFactor;
        if (modalWidget != null) {
            // Forward scroll to overlay widget if mouse is over it
            if (modalWidget instanceof GuiEventListener gel) {
                if (gel.mouseScrolled(sx, sy, scrollX, scrollY)) {
                    return true;
                }
            }
            // Scroll outside the overlay closes it
            modalWidget.closeOverlay();
            modalWidget = null;
            return true;
        }
        return super.mouseScrolled(sx, sy, scrollX, scrollY);
    }

    // ── Key pressed (KEY FIX: focused widget handles Escape first) ───────────

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Let focused widgets handle keys FIRST.
        // This allows a focused TextField to consume Escape (to unfocus)
        // without immediately closing the screen.
        if (this.getFocused() != null && this.getFocused().keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        // Then handle screen-level Escape
        if (keyCode == 256 && this.shouldCloseOnEsc()) {
            this.onClose();
            return true;
        }
        return false;
    }

    // ── Background rendering ─────────────────────────────────────────────────

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Dark vignette background
        RenderUtils.drawGradientV(graphics, 0, 0, this.width, this.height, backgroundColor, 0xE8050810);

        if (panelWidth > 0 && panelHeight > 0 && panelWidth < this.width) {
            // Drop shadow
            //RenderUtils.drawShadow(graphics, panelX, panelY, panelWidth, panelHeight, 8);
            // Panel body
            /*RenderUtils.drawRoundedRect(graphics, panelX, panelY, panelWidth, panelHeight, 6,
                    Theme.alpha(0xFFD99C52, 0.5F));*/
            graphics.blit(
                    ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "textures/gui_bg.png"),
                    panelX, panelY + 2,0,0, panelWidth, panelHeight, width, height
            );

            // Subtle inner gradient
            //RenderUtils.drawGradientV(graphics, panelX + 1, panelY + 1, panelWidth - 2, panelHeight / 4,
                    //HudConfig.get().guiPrimaryColor(), 0x00FFFFFF);
            // Accent top bar
            RenderUtils.drawRoundedRect(graphics, panelX, panelY, panelWidth, 3, 2, 0xFF528FD9);
            // Border
            //RenderUtils.drawRoundedOutline(graphics, panelX, panelY, panelWidth, panelHeight, 6, 1, panelBorder);
        }
    }

    // ─── Modal interface ─────────────────────────────────────────────────────

    public interface IOverlayRenderer {
        void renderOverlay(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);
        boolean isMouseOverOverlay(double mouseX, double mouseY);
        void closeOverlay();
    }
}
