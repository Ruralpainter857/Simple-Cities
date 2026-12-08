package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.purple_network.simplecities.gui.Draw;
import net.purple_network.simplecities.gui.utils.RenderUtils;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Custom text input field — implemented from scratch (NO EditBox wrapper).
 *
 * Features:
 *  - Full cursor navigation with blink
 *  - Text selection (Shift+arrows, Shift+Home/End, Ctrl+A)
 *  - Clipboard (Ctrl+C/V/X)
 *  - Word-level movement (Ctrl+Left/Right)
 *  - Ctrl+Backspace / Ctrl+Delete
 *  - Horizontal scroll for overflow text
 *  - Placeholder, validator, password mode, maxLength
 *  - onSubmit (Enter) and onChange callbacks
 *
 * This eliminates ALL sync bugs from the previous EditBox-wrapper approach.
 */
public class YteriaTextField extends YteriaWidget {

    // ─── Text state ──────────────────────────────────────────────────────────
    private String text = "";
    private int cursorPos = 0;
    private int selectionAnchor = -1; // -1 = no selection
    private int scrollPixels = 0;

    // ─── Configuration ───────────────────────────────────────────────────────
    private int maxLength = 256;
    private String placeholder = "";
    private boolean password = false;
    private boolean editable = true;

    // ─── Callbacks ───────────────────────────────────────────────────────────
    private Predicate<String> validator;
    private Consumer<String> onChange;
    private Consumer<String> onSubmit;

    // ─── Colors ──────────────────────────────────────────────────────────────
    private int accentColor  = 0xFF2ECC71;
    private int invalidColor = 0xFFE74C3C;
    private int textColor    = 0xFFFFFFFF;

    private static final int PAD = 6;

    // ─────────────────────────────────────────────────────────────────────────

    public YteriaTextField(int x, int y, int width, int height, Component placeholder, String id) {
        super(x, y, width, height, Component.empty(), id);
        this.placeholder = placeholder.getString();
    }

    // ─── Builder setters ─────────────────────────────────────────────────────

    public YteriaTextField setValue(String val) {
        this.text = val != null ? val : "";
        this.cursorPos = text.length();
        clearSelection();
        return this;
    }
    public String getValue() { return text; }

    public YteriaTextField setMaxLength(int max)             { this.maxLength = max; return this; }
    public YteriaTextField setPlaceholder(String p)          { this.placeholder = p != null ? p : ""; return this; }
    public YteriaTextField setPassword(boolean pwd)          { this.password = pwd; return this; }
    public YteriaTextField setEditable(boolean ed)           { this.editable = ed; return this; }
    public YteriaTextField setValidator(Predicate<String> v) { this.validator = v; return this; }
    public YteriaTextField setOnChange(Consumer<String> cb)  { this.onChange = cb; return this; }
    public YteriaTextField setOnSubmit(Consumer<String> cb)  { this.onSubmit = cb; return this; }
    public YteriaTextField setAccentColor(int c)             { this.accentColor = c; return this; }
    public YteriaTextField setTextColor(int c)               { this.textColor = c; return this; }

    public boolean isValid() { return validator == null || validator.test(text); }

    // ─── Display text (password mode) ────────────────────────────────────────

    private String displayText() {
        return password ? "\u2022".repeat(text.length()) : text;
    }

    // ─── Selection helpers ───────────────────────────────────────────────────

    private boolean hasSelection() {
        return selectionAnchor >= 0 && selectionAnchor != cursorPos;
    }

    private void clearSelection() { selectionAnchor = -1; }

    private String getSelectedText() {
        if (!hasSelection()) return "";
        int min = Math.min(cursorPos, selectionAnchor);
        int max = Math.max(cursorPos, selectionAnchor);
        return text.substring(min, max);
    }

    private void deleteSelected() {
        if (!hasSelection()) return;
        int min = Math.min(cursorPos, selectionAnchor);
        int max = Math.max(cursorPos, selectionAnchor);
        text = text.substring(0, min) + text.substring(max);
        cursorPos = min;
        clearSelection();
        notifyChanged();
    }

    // ─── Text manipulation ───────────────────────────────────────────────────

    private void insertTextAtCursor(String s) {
        if (hasSelection()) deleteSelected();
        // Filter invalid characters
        StringBuilder filtered = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (isAllowedChar(c)) filtered.append(c);
        }
        s = filtered.toString();
        int space = maxLength - text.length();
        if (space <= 0 || s.isEmpty()) return;
        if (s.length() > space) s = s.substring(0, space);
        text = text.substring(0, cursorPos) + s + text.substring(cursorPos);
        cursorPos += s.length();
        notifyChanged();
    }

    private void notifyChanged() {
        if (onChange != null) onChange.accept(text);
    }

    // ─── Cursor movement ─────────────────────────────────────────────────────

    private void moveCursorTo(int pos, boolean select) {
        pos = Math.max(0, Math.min(text.length(), pos));
        if (select) {
            if (selectionAnchor < 0) selectionAnchor = cursorPos;
        } else {
            clearSelection();
        }
        cursorPos = pos;
    }

    // ─── Word boundaries (Ctrl+Left/Right) ───────────────────────────────────

    private int wordBoundaryLeft(int from) {
        if (from <= 0) return 0;
        int i = from - 1;
        while (i > 0 && text.charAt(i) == ' ') i--;
        while (i > 0 && text.charAt(i - 1) != ' ') i--;
        return i;
    }

    private int wordBoundaryRight(int from) {
        if (from >= text.length()) return text.length();
        int i = from;
        while (i < text.length() && text.charAt(i) != ' ') i++;
        while (i < text.length() && text.charAt(i) == ' ') i++;
        return i;
    }

    // ─── Clipboard ───────────────────────────────────────────────────────────

    private String getClipboard() {
        try {
            long w = Minecraft.getInstance().getWindow().getWindow();
            String s = GLFW.glfwGetClipboardString(w);
            return s != null ? s : "";
        } catch (Exception e) { return ""; }
    }

    private void setClipboard(String s) {
        try {
            long w = Minecraft.getInstance().getWindow().getWindow();
            GLFW.glfwSetClipboardString(w, s);
        } catch (Exception ignored) {}
    }

    // ─── Cursor position from mouse X ────────────────────────────────────────

    private int cursorFromMouseX(double mouseX) {
        Font font = Minecraft.getInstance().font;
        String display = displayText();
        int relX = (int)(mouseX - getX() - PAD) + scrollPixels;
        if (relX <= 0) return 0;
        for (int i = 1; i <= display.length(); i++) {
            int w = font.width(display.substring(0, i));
            if (w >= relX) {
                int prev = font.width(display.substring(0, i - 1));
                return (relX - prev < w - relX) ? i - 1 : i;
            }
        }
        return display.length();
    }

    // ─── Scroll ──────────────────────────────────────────────────────────────

    private void ensureCursorVisible() {
        Font font = Minecraft.getInstance().font;
        String display = displayText();
        int visW = width - PAD * 2;
        int cursorPx = font.width(display.substring(0, Math.min(cursorPos, display.length())));
        if (cursorPx - scrollPixels > visW - 2) scrollPixels = cursorPx - visW + 2;
        if (cursorPx < scrollPixels) scrollPixels = cursorPx;
        scrollPixels = Math.max(0, scrollPixels);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  RENDERING
    // ═══════════════════════════════════════════════════════════════════════════

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        boolean focused = isFocused();
        boolean valid   = isValid();

        int textAreaX = getX() + PAD;
        int visW      = width - PAD * 2;
        int textY     = getY() + (height - 8) / 2;
        // Border
        int borderC = focused
                ? (valid ? accentColor : invalidColor)
                : (valid ? 0xFF303045 : invalidColor);

        // Background
        int bg = focused ? 0xFF1A1A2A : 0xFF141420;
        Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height, 10,3, borderC, bg);


        //RenderUtils.drawRoundedOutline(graphics, getX(), getY(), width, height, 3, 1, borderC);

        // Focused accent bar on left
        if (focused) {
            RenderUtils.drawRoundedRect(graphics, getX(), getY() + 3, 2, height - 6, 5, accentColor);
        }

        ensureCursorVisible();

        // Scissor-clip to text area
        net.purple_network.simplecities.gui.YteriaScreen.enableScaledScissor(graphics, textAreaX, getY(), textAreaX + visW, getY() + height);

        if (text.isEmpty() && !focused) {
            // Placeholder
            if (!placeholder.isEmpty()) {
                graphics.drawString(font, placeholder, textAreaX, textY, 0xFF555566, false);
            }
        } else {
            String display = displayText();
            int drawX = textAreaX - scrollPixels;
            int dLen = display.length();

            // Selection highlight
            if (hasSelection()) {
                int selMin = Math.max(0, Math.min(Math.min(cursorPos, selectionAnchor), dLen));
                int selMax = Math.max(0, Math.min(Math.max(cursorPos, selectionAnchor), dLen));
                if (selMin != selMax) {
                    int sx1 = drawX + font.width(display.substring(0, selMin));
                    int sx2 = drawX + font.width(display.substring(0, selMax));
                    graphics.fill(sx1, textY - 1, sx2, textY + 9, 0x553366CC);
                }
            }

            // Text
            graphics.drawString(font, display, drawX, textY, textColor, false);

            // Blinking cursor
            if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
                int cp = Math.max(0, Math.min(cursorPos, dLen));
                int cx = drawX + font.width(display.substring(0, cp));
                graphics.fill(cx, textY - 1, cx + 1, textY + 9, accentColor);
            }
        }

        graphics.disableScissor();

        // Invalid indicator (red bar on right)
        if (!valid && !text.isEmpty()) {
            RenderUtils.drawRect(graphics, getX() + width - 3, getY() + 3, 3, height - 6, invalidColor);
        }

        renderPostOverlay(graphics);
        if (isHovered() && onHover != null) onHover.accept(this);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  MOUSE EVENTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !active) return false;
        if (isMouseOver(mouseX, mouseY)) {
            if (button == 0 && editable) {
                int newPos = cursorFromMouseX(mouseX);
                boolean shift = Screen.hasShiftDown();
                moveCursorTo(newPos, shift);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        if (!active || !editable) return;
        if (selectionAnchor < 0) selectionAnchor = cursorPos;
        cursorPos = Math.max(0, Math.min(text.length(), cursorFromMouseX(mouseX)));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  KEYBOARD EVENTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!isFocused() || !active) return false;

        boolean ctrl  = Screen.hasControlDown();
        boolean shift = Screen.hasShiftDown();

        switch (keyCode) {

            // ── Backspace ────────────────────────────────────────────────────
            case 259:
                if (!editable) return true;
                if (hasSelection()) {
                    deleteSelected();
                } else if (cursorPos > 0) {
                    int deleteFrom = ctrl ? wordBoundaryLeft(cursorPos) : cursorPos - 1;
                    text = text.substring(0, deleteFrom) + text.substring(cursorPos);
                    cursorPos = deleteFrom;
                    clearSelection();  // Prevent stale anchor
                    notifyChanged();
                }
                return true;

            // ── Delete ───────────────────────────────────────────────────────
            case 261:
                if (!editable) return true;
                if (hasSelection()) {
                    deleteSelected();
                } else if (cursorPos < text.length()) {
                    int deleteTo = ctrl ? wordBoundaryRight(cursorPos) : cursorPos + 1;
                    text = text.substring(0, cursorPos) + text.substring(deleteTo);
                    clearSelection();  // Prevent stale anchor
                    notifyChanged();
                }
                return true;

            // ── Left ─────────────────────────────────────────────────────────
            case 263:
                if (ctrl) {
                    moveCursorTo(wordBoundaryLeft(cursorPos), shift);
                } else if (!shift && hasSelection()) {
                    int min = Math.min(cursorPos, selectionAnchor);
                    clearSelection();
                    cursorPos = min;
                } else {
                    moveCursorTo(cursorPos - 1, shift);
                }
                return true;

            // ── Right ────────────────────────────────────────────────────────
            case 262:
                if (ctrl) {
                    moveCursorTo(wordBoundaryRight(cursorPos), shift);
                } else if (!shift && hasSelection()) {
                    int max = Math.max(cursorPos, selectionAnchor);
                    clearSelection();
                    cursorPos = max;
                } else {
                    moveCursorTo(cursorPos + 1, shift);
                }
                return true;

            // ── Home ─────────────────────────────────────────────────────────
            case 268:
                moveCursorTo(0, shift);
                return true;

            // ── End ──────────────────────────────────────────────────────────
            case 269:
                moveCursorTo(text.length(), shift);
                return true;

            // ── Enter ────────────────────────────────────────────────────────
            case 257: case 335:
                if (onSubmit != null) onSubmit.accept(text);
                setFocused(false);
                return true;

            // ── Escape (unfocus — don't close the screen) ────────────────────
            case 256:
                setFocused(false);
                return true;

            // ── Ctrl+A ───────────────────────────────────────────────────────
            case 65:
                if (ctrl) {
                    selectionAnchor = 0;
                    cursorPos = text.length();
                    return true;
                }
                break;

            // ── Ctrl+C ───────────────────────────────────────────────────────
            case 67:
                if (ctrl && hasSelection()) {
                    setClipboard(getSelectedText());
                    return true;
                }
                break;

            // ── Ctrl+V ───────────────────────────────────────────────────────
            case 86:
                if (ctrl && editable) {
                    String clip = getClipboard();
                    if (!clip.isEmpty()) insertTextAtCursor(clip);
                    return true;
                }
                break;

            // ── Ctrl+X ───────────────────────────────────────────────────────
            case 88:
                if (ctrl && hasSelection() && editable) {
                    setClipboard(getSelectedText());
                    deleteSelected();
                    return true;
                }
                break;
        }

        return false;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (!isFocused() || !active || !editable) return false;
        if (isAllowedChar(c)) {
            insertTextAtCursor(String.valueOf(c));
            return true;
        }
        return false;
    }

    /** Equivalent to SharedConstants.isAllowedChatCharacter — filters control chars and § */
    private static boolean isAllowedChar(char c) {
        return c >= ' ' && c != '\u00A7';
    }
}
