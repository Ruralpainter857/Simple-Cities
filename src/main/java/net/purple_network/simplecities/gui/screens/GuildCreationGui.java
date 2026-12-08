package net.purple_network.simplecities.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.purple_network.simplecities.gui.YteriaScreen;
import net.purple_network.simplecities.gui.components.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.purple_network.simplecities.cities.GuildConfig;
import net.purple_network.simplecities.gui.utils.RenderUtils;
import net.purple_network.simplecities.network.guild_packet.CreateGuildPacket;

public class GuildCreationGui extends YteriaScreen {
    private final Player player;

    public GuildCreationGui(Player player) {
        super(Component.translatable("gui.simplecities.guild_creation.title"));
        setPanelSize(400, 200);
        setAccentColor(0xFFF5276C);
        this.player = player;
    }
    /* Palette de couleurs
     * 0xFFF5276C -> Rouge bordeaux (un peu)
     * 0xFFF54927 -> plus orange
     * 0xFFF5B027 -> plus jaune
     * 0xFF27F5B0 -> bleu/vert
     * 0xFF276CF5 -> bleu ciel/roi
     * */
    @Override
    public void init() {
        super.init();

        // TITRE
        addYteriaWidget(new YteriaText(panelX + 10, panelY + 10,
                Component.translatable("gui.simplecities.guild_creation.header"), "title")
                .setHoverEffect(false)
                .setFont(YteriaText.FontType.MINECRAFT_TEEN)
                .setScale(1.5F).setColor(0xFF3884D1));

        // SÉPARATEUR
        addYteriaWidget(new YteriaSeparator(panelX, panelY + 28,
                panelWidth, YteriaSeparator.Orientation.HORIZONTAL, "sep_top"));

        // NOM DE LA GUILDE — TextField
        addYteriaWidget(new YteriaText(panelX + 10, panelY + 38,
                Component.translatable("gui.simplecities.guild_creation.city_name"), "label_name")
                .setHoverEffect(false)
                .setColor(0xFFAAAAAA));

        YteriaTextField nameField = new YteriaTextField(
                panelX + 10, panelY + 50,
                panelWidth - 20, 20,
                Component.empty(), "guild_name"
        );
        nameField.setPlaceholder("Entrez le nom de votre ville...");
        nameField.setMaxLength(32);
        nameField.setAccentColor(0xFF3884D1);
        addYteriaWidget(nameField);

        // TAG DE LA GUILDE — TextField court
        addYteriaWidget(new YteriaText(panelX + 10, panelY + 78,
                Component.translatable("gui.simplecities.guild_creation.tag"), "label_tag")
                .setHoverEffect(false)
                .setColor(0xFFAAAAAA));

        YteriaTextField tagField = new YteriaTextField(
                panelX + 10, panelY + 90,
                60, 20,
                Component.empty(), "guild_tag"
        );
        tagField.setPlaceholder("TAG");
        tagField.setMaxLength(4);
        tagField.setAccentColor(0xFF3884D1);
        addYteriaWidget(tagField);

        // SLOT ITEM — affiché à droite
        /*addYteriaWidget(new YteriaText(panelX + panelWidth - 87, panelY + 38,
                Component.translatable("gui.simplecities.guild_creation.cost"), "label_cost")
                .setHoverEffect(false)
                .setColor(0xFFAAAAAA));*/

        // Affichage de l'item requis
        ItemStack requiredItem = new ItemStack(GuildConfig.getRequiredItem(), GuildConfig.getRequiredAmount());
        addYteriaWidget(new YteriaItem(
                panelX + panelWidth - 40, panelY + 51,
                requiredItem, "cost_item"
        ).setTooltipText(Component.literal(GuildConfig.getRequiredAmount() + "x " + requiredItem.getHoverName().getString())));

        /*addYteriaWidget(new YteriaText(
                panelX + panelWidth - 50, panelY + 55,
                Component.literal("x" + GuildConfig.getRequiredAmount()),
                "cost_amount"
        ).setHoverEffect(false).setColor(0xFFFFFFFF));*/

        // AVERTISSEMENT
        addYteriaWidget(new YteriaSeparator(panelX, panelY + 118,
                panelWidth, YteriaSeparator.Orientation.HORIZONTAL, "sep_warn"));

        addYteriaWidget(new YteriaText(
                panelX + 10, panelY + 126,
                Component.translatable("gui.simplecities.guild_creation.warning"),
                "warning"
        ).setHoverEffect(false).setColor(0xFFF5276C).setScale(0.8f));

        // BOUTON CONFIRMATION
        addYteriaWidget(new YteriaButton(
                panelX + panelWidth / 2 - 60, panelY + panelHeight - 30,
                120, 20,
                Component.translatable("gui.simplecities.guild_creation.create"),
                "btn_confirm"
        ).setStyle(YteriaButton.Style.SOLID).setAccentColor(0xFF3884D1).setOnClick(b -> {
            String name = nameField.getValue().trim();
            String tag = tagField.getValue().trim().toUpperCase();

            if (name.isEmpty()) {
                // Bah non le champ est vide enflure
                nameField.setValidator(s -> !s.isEmpty());
                return;
            }
            if (tag.length() != 4) {
                tagField.setValidator(s -> s.length() == 4);
                return;
            }

            // Et pan, t'as ta guilde, fout-moi la paix mtn
            PacketDistributor.sendToServer(new CreateGuildPacket(name, tag));
            this.onClose();
        }));
    }
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        RenderUtils.drawGradientV(graphics, panelX, panelY, panelWidth, panelHeight + 2,
                0x44121212, 0xDE121212);
    }
}

