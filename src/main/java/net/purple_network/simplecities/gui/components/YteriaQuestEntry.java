package net.purple_network.simplecities.gui.components;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A compact quest row with an ItemStack count, item name, and solid submit button. */
public final class YteriaQuestEntry extends YteriaContainer {
    private final YteriaItem item;
    private final YteriaText itemName;
    private final YteriaText questName;
    private final YteriaButton submit;

    public YteriaQuestEntry(int width, ItemStack stack, String itemLabel, String questLabel,
                            boolean completed, Runnable onSubmit, String id) {
        super(0, 0, width, 36, id);
        setPadding(0).setSpacing(0);
        this.item = new YteriaItem(0, 0, stack, id + "_item");
        this.itemName = new YteriaText(0, 0, Component.literal(itemLabel), id + "_item_name")
                .setColor(0xFFE8ECF1).setHoverEffect(false);
        this.questName = new YteriaText(0, 0, Component.literal(questLabel), id + "_quest_name")
                .setColor(0xFF9DA7B3).setScale(.8F).setHoverEffect(false);
        this.submit = new YteriaButton(0, 0, 52, 20, Component.literal(completed ? "OK" : "Donner"), id + "_submit")
                .setStyle(YteriaButton.Style.SOLID)
                .setAccentColor(completed ? 0xFF25D366 : 0xFFD18538);
        this.submit.setDisabled(completed);
        this.submit.setOnClick(click -> onSubmit.run());
        addChild(item);
        addChild(itemName);
        addChild(questName);
        addChild(submit);
    }

    @Override
    protected void updateLayout() {
        if (item == null) return;
        item.setX(getX() + 4); item.setY(getY() + 10);
        itemName.setX(getX() + 25); itemName.setY(getY() + 5);
        questName.setX(getX() + 25); questName.setY(getY() + 18);
        submit.setX(getX() + getWidth() - 56); submit.setY(getY() + 8);
    }
}
