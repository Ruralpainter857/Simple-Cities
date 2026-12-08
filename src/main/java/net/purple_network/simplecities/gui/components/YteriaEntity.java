package net.purple_network.simplecities.gui.components;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class YteriaEntity extends YteriaWidget {
    private LivingEntity entity;
    private int size;
    private boolean followsMouse = true;

    public YteriaEntity(int x, int y, int size, LivingEntity entity, String id) {
        super(x, y, size, size * 2, Component.empty(), id);
        this.entity = entity;
        this.size = size;
    }

    public void setFollowsMouse(boolean follows) { this.followsMouse = follows; }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (entity == null) return;
        
        int drawX = getX() + width / 2;
        int drawY = getY() + height - 10;
        
        float mouseXLook = followsMouse ? (float) (drawX - mouseX) : 0;
        float mouseYLook = followsMouse ? (float) (drawY - (height / 1.5) - mouseY) : 0;

        // In 1.21.1, the signature is GuiGraphics, int x1, int y1, int x2, int y2, int scale, float yOffset, float mouseX, float mouseY, LivingEntity entity
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, drawX - 30, drawY - 60, drawX + 30, drawY, size, 0.0625F, mouseXLook, mouseYLook, entity);
        
        if (isHovered() && onHover != null) {
            onHover.accept(this);
        }
    }
}
