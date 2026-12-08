package net.purple_network.simplecities.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.purple_network.simplecities.gui.Draw;

public class YteriaIconButton extends YteriaWidget {
    private ResourceLocation iconTexture;
    private ItemStack iconItem;
    private int backgroundColor = 0xFF252525;
    private int hoverColor = 0xFF353535;
    private int accentColor = 0xFF2ECC71;

    public YteriaIconButton(int x, int y, int size, ResourceLocation icon, String id) {
        super(x, y, size, size, Component.empty(), id);
        this.iconTexture = icon;
    }

    public YteriaIconButton(int x, int y, int size, ItemStack icon, String id) {
        super(x, y, size, size, Component.empty(), id);
        this.iconItem = icon;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        boolean hovered = isHovered();
        int currentBg = hovered ? hoverColor : backgroundColor;
        
        // Background
        Draw.roundedRectWithBorder(graphics, getX(), getY(), width, height,10,10,
                hovered ? accentColor : 0xFF505050, currentBg);
        
        // Outline
        //RenderUtils.drawOutline(graphics, getX(), getY(), width, height, 1, hovered ? accentColor : 0xFF505050);

        if (iconItem != null) {
            int offset = (width - 16) / 2;
            graphics.renderItem(iconItem, getX() + offset, getY() + offset);
        } else if (iconTexture != null) {
            int padding = 4;
            RenderSystem.setShaderTexture(0, iconTexture);
            graphics.blit(iconTexture, getX() + padding, getY() + padding, 0, 0, width - padding * 2, height - padding * 2, width - padding * 2, height - padding * 2);
        }

        if (hovered && onHover != null) {
            onHover.accept(this);
        }
    }
}
