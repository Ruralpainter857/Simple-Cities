package net.purple_network.simplecities.gui.components;

import net.minecraft.client.gui.components.AbstractWidget;

/**
 * Horizontal row container with alignment support.
 *
 * Fixes: updateLayout() uses dynamic getX/getY.
 */
public class YteriaRow extends YteriaContainer {

    public enum Alignment { LEFT, CENTER, RIGHT, SPACE_BETWEEN }

    private Alignment alignment = Alignment.LEFT;

    public YteriaRow(int x, int y, int width, int height, String id) {
        super(x, y, width, height, id);
    }

    public YteriaRow setAlignment(Alignment a) { this.alignment = a; updateLayout(); return this; }

    @Override
    protected void updateLayout() {
        if (children.isEmpty()) return;

        int availableWidth = width - padding * 2;
        int totalChildWidth = 0;
        for (AbstractWidget child : children) {
            totalChildWidth += child.getWidth();
        }
        int gaps = Math.max(0, children.size() - 1);

        int startX;
        int gap;

        switch (alignment) {
            case CENTER -> {
                int usedWidth = totalChildWidth + gaps * spacing;
                startX = getX() + padding + (availableWidth - usedWidth) / 2;
                gap = spacing;
            }
            case RIGHT -> {
                int usedWidth = totalChildWidth + gaps * spacing;
                startX = getX() + width - padding - usedWidth;
                gap = spacing;
            }
            case SPACE_BETWEEN -> {
                startX = getX() + padding;
                gap = gaps > 0 ? (availableWidth - totalChildWidth) / gaps : 0;
            }
            default -> { // LEFT
                startX = getX() + padding;
                gap = spacing;
            }
        }

        int currentX = startX;
        for (AbstractWidget child : children) {
            child.setX(currentX);
            child.setY(getY() + padding);
            currentX += child.getWidth() + gap;
        }
    }
}
