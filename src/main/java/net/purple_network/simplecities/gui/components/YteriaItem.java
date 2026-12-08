package net.purple_network.simplecities.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class YteriaItem extends YteriaWidget {
    private ItemStack itemStack;
    private boolean showTooltip = true;

    public YteriaItem(int x, int y, ItemStack itemStack, String id) {
        super(x, y, 16, 16, Component.empty(), id);
        this.itemStack = itemStack;
    }

    public void setShowTooltip(boolean show) { this.showTooltip = show; }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        graphics.renderItem(itemStack, getX(), getY());
        graphics.renderItemDecorations(Minecraft.getInstance().font, itemStack, getX(), getY());
        
        if (isHovered()) {
            if (showTooltip) {
                graphics.renderTooltip(Minecraft.getInstance().font, itemStack, mouseX, mouseY);
            }
            if (onHover != null) onHover.accept(this);
        }
    }
}
