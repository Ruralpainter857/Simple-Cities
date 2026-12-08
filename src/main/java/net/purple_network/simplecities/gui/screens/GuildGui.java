package net.purple_network.simplecities.gui.screens;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.purple_network.simplecities.gui.YteriaScreen;
import net.purple_network.simplecities.gui.components.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.purple_network.simplecities.cities.City;
import net.purple_network.simplecities.cities.CityQuest;
import net.purple_network.simplecities.cities.GuildMember;
import net.purple_network.simplecities.cities.GuildPermissions;
import net.purple_network.simplecities.cities.GuildRank;
import net.purple_network.simplecities.cities.permissionStatus;
import net.purple_network.simplecities.network.guild_packet.GuildMemberActionPacket;
import net.purple_network.simplecities.network.guild_packet.GuildRankActionPacket;
import net.purple_network.simplecities.network.guild_packet.NewRankPacket;
import net.purple_network.simplecities.network.guild_packet.SyncGuildDataFromClient;
import net.purple_network.simplecities.network.guild_packet.SyncGuildRankPacket;
import net.purple_network.simplecities.network.guild_packet.SubmitCityQuestPacket;
import net.purple_network.simplecities.network.guild_packet.TeleportGuildWarpPacket;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.text.Normalizer;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Comparator;
import java.util.UUID;

/**
 * Interface de guilde.
 *
 * <p>Toutes les donnees affichees proviennent de l'objet {@link City} recu du serveur.
 * Apres chaque action le serveur renvoie la guilde mise a jour et
 * {@link #updateGuild(City)} reconstruit l'ecran en conservant l'onglet consulte.</p>
 *
 * <p>Point important : les widgets interactifs sont ajoutes directement a l'onglet.
 * Places dans un {@code YteriaContainer}, ils n'auraient jamais recu les clics, car le
 * conteneur ne transmet l'evenement que si la souris est dans ses propres limites.</p>
 */
public class GuildGui extends YteriaScreen {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private static final int LABEL_COLOR = 0xFF9DA7B3;
    private static final int TEXT_COLOR = 0xFFE8ECF1;
    private static final int DANGER_COLOR = 0xFFE74C3C;
    private static final int POSITIVE_COLOR = 0xFF25D366;

    private final UUID viewerUuid;

    private City guild;
    private YteriaTabPanel tabPanel;

    // Etat de navigation, conserve entre deux reconstructions.
    private int selectedTab;
    private int membersPage;
    private int ranksPage;
    private int historyPage;
    private int selectedRank;
    private String selectedRankName = "";

    // Permissions du rang selectionne dans l'onglet Parametres.
    private boolean mayBreakBlocks;
    private boolean mayOpenContainers;
    private boolean mayManagePermissions;
    private boolean mayManageMembers;
    private boolean mayAccessPrivateWarps;
    private boolean mayManageGuild;
    private boolean mayActInTheNameOfTheGuild;

    // Droits du joueur qui consulte l'interface, pour griser ce qu'il ne peut pas faire.
    private boolean viewerMayManageMembers;
    private boolean viewerMayManagePermissions;
    private boolean viewerMayAccessPrivateWarps;
    private boolean viewerMayManageGuild;

    private int mainColor;
    private int complementaryColor;
    private int complementaryColor2;

    // Message court affiche sous le panneau. Les notifications YteriaNotification sont
    // dessinees par le HUD, donc invisibles tant qu'un ecran est ouvert : le retour des
    // validations doit etre rendu par l'ecran lui-meme.
    private String feedback = "";
    private int feedbackTab = -1;
    private int feedbackColor = TEXT_COLOR;
    private long feedbackUntil;

    public GuildGui(Player player, City guild) {
        super(Component.translatable("gui.simplecities.guild.title"));
        this.viewerUuid = player.getUUID();
        this.selectedTab = 0;
        this.selectedRank = 0;
        setPanelSize(460, Minecraft.getInstance().getWindow().getGuiScale() == 0 || Minecraft.getInstance().getWindow().getGuiScale() == 4 ? 220 : 270);
        setBgColor(0xAA000000);
        applyGuild(guild);
    }

    /** Applique une nouvelle version de la guilde recue du serveur et redessine l'ecran. */
    public void updateGuild(City guild) {
        if (this.tabPanel != null) {
            // On relit l'onglet reellement affiche : le joueur a pu en changer entre-temps.
            this.selectedTab = this.tabPanel.getSelectedTab();
        }
        applyGuild(guild);
        this.feedback = "";
        if (this.minecraft != null) {
            rebuildWidgets();
            if (this.tabPanel != null) {
                this.tabPanel.setSelectedTab(this.selectedTab);
            }
        }
    }

    private void applyGuild(City guild) {
        this.guild = guild;
        this.mainColor = withAlpha(0xFFD18538, 0xFF);
        this.complementaryColor = lighten(0xFF3884D1, 0.42F);
        this.complementaryColor2 = lighten(0xFF3884D1, 0.18F);
        setPanelColor(withAlpha(darken(this.mainColor, 0.90F), 0x90));
        setAccentColor(0xFF3884D1);

        this.viewerMayManageMembers = guild.hasPermission(this.viewerUuid, GuildPermissions::MayManageMembers);
        this.viewerMayManagePermissions = guild.hasPermission(this.viewerUuid, GuildPermissions::MayManagePermissions);
        this.viewerMayAccessPrivateWarps = guild.hasPermission(this.viewerUuid, GuildPermissions::MayAccessPrivateWarps);
        this.viewerMayManageGuild = guild.hasPermission(this.viewerUuid, GuildPermissions::MayManageGuild);

        // La selection est retenue par nom : apres un deplacement de rang, le selecteur
        // reste sur le meme rang au lieu de sauter sur son voisin.
        List<GuildRank> ranks = editableRanks();
        if (ranks.isEmpty()) {
            this.selectedRank = 0;
            this.selectedRankName = "";
        } else {
            int index = indexOfRank(ranks, this.selectedRankName);
            this.selectedRank = index >= 0
                    ? index
                    : Math.clamp((long) this.selectedRank, 0, ranks.size() - 1);
            this.selectedRankName = ranks.get(this.selectedRank).getRankName();
        }
        loadRankPermissions();
    }

    /** Recopie les permissions du rang selectionne dans les cases a cocher. */
    private void loadRankPermissions() {
        List<GuildRank> ranks = editableRanks();
        if (ranks.isEmpty()) {
            this.mayBreakBlocks = false;
            this.mayOpenContainers = false;
            this.mayManagePermissions = false;
            this.mayManageMembers = false;
            this.mayAccessPrivateWarps = false;
            this.mayManageGuild = false;
            this.mayActInTheNameOfTheGuild = false;
            return;
        }
        GuildPermissions perms = ranks.get(this.selectedRank).getRankPerms();
        this.mayBreakBlocks = allowed(perms.MayBreakBlocks());
        this.mayOpenContainers = allowed(perms.MayOpenContainers());
        this.mayManagePermissions = allowed(perms.MayManagePermissions());
        this.mayManageMembers = allowed(perms.MayManageMembers());
        this.mayAccessPrivateWarps = allowed(perms.MayAccessPrivateWarps());
        this.mayManageGuild = allowed(perms.MayManageGuild());
        this.mayActInTheNameOfTheGuild = allowed(perms.MayActInTheNameOfTheGuild());
    }

    private static boolean allowed(permissionStatus status) {
        return status == permissionStatus.AUTHORIZED;
    }

    /**
     * Rangs modifiables (tous sauf le rang proprietaire), **du plus eleve au plus bas** :
     * la hierarchie se lit de haut en bas dans la liste et dans le selecteur.
     *
     * <p>{@code Guild#getOrderedRanks()} range du plus bas au plus haut, ordre attendu par
     * la logique serveur (promotion, renumerotation) : l'inversion reste donc locale a
     * l'affichage.</p>
     */
    private List<GuildRank> editableRanks() {
        return this.guild.getOrderedRanks().reversed();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderOverlays(graphics, mouseX, mouseY, partialTick);
        if (this.feedback.isEmpty() || this.tabPanel == null) {
            return;
        }
        if (System.currentTimeMillis() > this.feedbackUntil) {
            this.feedback = "";
            return;
        }
        if (this.tabPanel.getSelectedTab() != this.feedbackTab) {
            return;
        }
        int width = this.font.width(this.feedback);
        graphics.drawString(this.font, this.feedback,
                this.panelX + this.panelWidth - width - 4, this.panelY + this.panelHeight + 5,
                this.feedbackColor, true);
    }

    /** Affiche un message temporaire sous le panneau, pour l'onglet donne. */
    private void setFeedback(int tab, String message, int color) {
        this.feedback = message;
        this.feedbackTab = tab;
        this.feedbackColor = color;
        this.feedbackUntil = System.currentTimeMillis() + 4000L;
    }

    @Override
    public void init() {
        super.init();

        this.tabPanel = new YteriaTabPanel(this.panelX, this.panelY - 20,
                this.panelWidth, this.panelHeight + 20, "tabs");
        this.tabPanel.setAccentColor(this.accentColor);

        int overviewTab = this.tabPanel.addTab(Component.translatable("gui.simplecities.guild.tab.overview"));
        int questTab = this.tabPanel.addTab(Component.translatable("gui.simplecities.guild.tab.quests"));
        int descriptionTab = this.tabPanel.addTab(Component.translatable("gui.simplecities.guild.tab.description"));
        int appearanceTab = this.tabPanel.addTab(Component.translatable("gui.simplecities.guild.tab.appearance"));
        int settingsTab = this.tabPanel.addTab(Component.translatable("gui.simplecities.guild.tab.settings"));

        buildOverviewTab(overviewTab);
        buildDescriptionTab(descriptionTab);

        assert Minecraft.getInstance().player != null;
        if (guild.isMember(Minecraft.getInstance().player.getUUID())){
            buildQuestTab(questTab);
        }
        if (guild.hasPermission(Minecraft.getInstance().player.getUUID(), GuildPermissions::MayManageGuild)){
            buildAppearanceTab(appearanceTab);
            buildSettingsTab(settingsTab);
        }

        addYteriaWidget(this.tabPanel);
        this.tabPanel.setSelectedTab(this.selectedTab);
    }

    // ================================================================= onglet Général

    private void buildOverviewTab(int tab) {
        int margin = 12;
        int contentX = panelX + margin;
        int contentY = panelY + margin;
        int contentWidth = panelWidth - margin * 2;
        int headerHeight = 66;

        addPanel(tab, contentX, contentY, contentWidth, headerHeight, "header_panel",
                0xEE111318, this.complementaryColor2);
        addLabel(tab, contentX + 10, contentY + 8, Component.translatable("gui.simplecities.guild.your_city").getString(), this.complementaryColor,
                1.35F, YteriaText.FontType.MINECRAFT_TEEN, "title");
        addSeparator(tab, contentX + 8, contentY + 29, contentWidth - 16, "sep_head");
        addLabel(tab, contentX + 12, contentY + 39, trimTo(this.guild.getName(), 30),
                this.complementaryColor2, 1.65F, null, "guild_name");

        addPanel(tab, contentX + contentWidth - 88, contentY + 35, 74, 22, "tag_panel",
                0xDD101216, this.mainColor);
        addLabel(tab, contentX + contentWidth - 68, contentY + 42,
                "[" + normalizeTag(this.guild.getTag()) + "]", this.mainColor, 1.0F, null, "guild_tag");

        int summaryY = contentY + headerHeight + 10;
        addPanel(tab, contentX, summaryY, 126, 42, "members_count_panel",
                0xBB0D1015, darken(this.mainColor, 0.48F));
        addLabel(tab, contentX + 10, summaryY + 8, Component.translatable("gui.simplecities.guild.members").getString(), LABEL_COLOR, 1.0F, null, "members_label");
        addLabel(tab, contentX + 10, summaryY + 22, String.valueOf(this.guild.getMembers().size()),
                0xFFFFFFFF, 1.25F, null, "members_count");

        addPanel(tab, contentX + 138, summaryY, contentWidth - 138, 42, "recruitment_panel",
                0xBB0D1015, darken(this.mainColor, 0.48F));
        addLabel(tab, contentX + 150, summaryY + 9, Component.translatable("gui.simplecities.guild.recruitment").getString(), LABEL_COLOR, 1.0F, null, "desc_label");
        buildRecruitmentSummary(tab, contentX, contentWidth, summaryY);

        int listY = summaryY + 54;
        int listHeight = panelY + panelHeight - listY - 12;

        YteriaSeparator membersSeparator = new YteriaSeparator(contentX, listY - 10,
                contentWidth, YteriaSeparator.Orientation.HORIZONTAL, "sep_members");
        membersSeparator.setColor(this.complementaryColor2);
        membersSeparator.setLabel("Membres et rangs");
        membersSeparator.setLabelColor(this.mainColor);
        membersSeparator.setDisabled(true);
        this.tabPanel.addToTab(tab, membersSeparator);

        addPanel(tab, contentX, listY, contentWidth, listHeight, "members_panel",
                0xAA090B0F, darken(this.mainColor, 0.55F));

        List<GuildMember> members = this.guild.getMembers();
        if (members.isEmpty()) {
            addLabel(tab, contentX + 12, listY + 14, Component.translatable("gui.simplecities.guild.no_members").getString(), LABEL_COLOR,
                    1.0F, null, "empty_members");
            return;
        }

        int rowHeight = 20;
        int visibleRows = Math.max(1, (listHeight - 36) / rowHeight);
        int pageCount = Math.max(1, ceilDiv(members.size(), visibleRows));
        this.membersPage = Math.clamp((long) this.membersPage, 0, pageCount - 1);
        int firstRow = this.membersPage * visibleRows;
        int shownRows = Math.min(members.size() - firstRow, visibleRows);

        addLabel(tab, contentX + 15, listY + 6, Component.translatable("gui.simplecities.guild.player").getString(), LABEL_COLOR, 1.0F, null, "header_member");
        addLabel(tab, contentX + 168, listY + 6, Component.translatable("gui.simplecities.guild.rank").getString(), LABEL_COLOR, 1.0F, null, "header_rank");

        for (int i = 0; i < shownRows; i++) {
            int index = firstRow + i;
            int rowY = listY + 22 + i * rowHeight;
            GuildMember member = members.get(index);
            GuildRank rank = member.rank();
            boolean self = member.playerId().equals(this.viewerUuid);
            int rowColor = index % 2 == 0
                    ? withAlpha(darken(this.mainColor, 0.70F), 0x55)
                    : withAlpha(darken(this.mainColor, 0.82F), 0x33);

            addPanel(tab, contentX + 7, rowY - 2, contentWidth - 14, rowHeight - 2,
                    "member_row_" + i, rowColor, 0x00000000);
            addLabel(tab, contentX + 15, rowY + 2, trimTo(member.playerName(), 22),
                    self ? this.mainColor : TEXT_COLOR, 1.0F, null, "member_name_" + i);
            addLabel(tab, contentX + 168, rowY + 2, rank == null ? "-" : trimTo(rank.getRankName(), 14),
                    rankColor(rank), 1.0F, null, "member_rank_" + i);

            // Le serveur revalide tout : ce grisage n'est qu'un confort d'affichage.
            boolean canAct = this.viewerMayManageMembers && !self
                    && this.guild.canModifyRank(this.viewerUuid, rank);
            String memberId = member.playerIdAsString();
            addMemberButton(tab, contentX + contentWidth - 90, rowY - 1, "+", "promote_" + i,
                    memberId, GuildMemberActionPacket.PROMOTE, !canAct, "Promouvoir");
            addMemberButton(tab, contentX + contentWidth - 63, rowY - 1, "-", "demote_" + i,
                    memberId, GuildMemberActionPacket.DEMOTE, !canAct, "Retrograder");
            addMemberButton(tab, contentX + contentWidth - 36, rowY - 1, "x", "kick_" + i,
                    memberId, GuildMemberActionPacket.KICK, !canAct, "Exclure");
        }

        addPager(tab, contentX + contentWidth - 148, listY + listHeight - 22, pageCount,
                this.membersPage, "members", value -> {
                    this.membersPage = value;
                    rebuildAtTab(tab);
                });
    }

    private void buildRecruitmentSummary(int tab, int contentX, int contentWidth, int summaryY) {
        String discord = this.guild.getDiscord();
        String forms = this.guild.getForms();
        boolean recruiting = this.guild.isRecruiting() && !(discord.isEmpty() && forms.isEmpty());

        if (!recruiting) {
            addLabel(tab, contentX + 150, summaryY + 24, Component.translatable("gui.simplecities.guild.not_recruiting").getString(),
                    0xFFFFFFFF, 1.0F, null, "identity_value");
            return;
        }

        addLabel(tab, contentX + 150, summaryY + 24, Component.translatable("gui.simplecities.guild.recruiting_open").getString(),
                0xFFFFFFFF, 1.0F, null, "identity_value");
        if (!discord.isEmpty()) {
            this.tabPanel.addToTab(tab, new YteriaButton(contentX + contentWidth - 55, summaryY + 15,
                    40, 20, Component.literal("Discord"), "discord_btn")
                    .setColors(0xFF7289da, 0xFF8ca1ed, 0xFF424549, 0xFFFFFFFF)
                    .setCornerRadius(5)
                    .setTooltipText("Copier le lien")
                    .setOnClick(click -> copyToClipboard(tab, discord, "Lien Discord copié")));
        }
        if (!forms.isEmpty()) {
            this.tabPanel.addToTab(tab, new YteriaButton(contentX + contentWidth - 105, summaryY + 15,
                    40, 20, Component.literal("Forms"), "forms_btn")
                    .setColors(0xFFac5cd1, 0xFFbe7fdb, 0xFFFFFFFF, 0xFFFFFFFF)
                    .setCornerRadius(5)
                    .setTooltipText("Copier le lien")
                    .setOnClick(click -> copyToClipboard(tab, forms, "Lien du formulaire copié")));
        }
    }

    // ================================================================= onglet Banque

    private void buildQuestTab(int tab) {
        int margin = 12;
        int contentX = panelX + margin;
        int contentY = panelY + margin + 6;
        int contentWidth = panelWidth - margin * 2;
        int columnWidth = 210;
        int historyX = contentX + columnWidth + 10;
        int historyWidth = contentWidth - columnWidth - 10;
        int columnHeight = 218 + margin * 2;
        int contentHeight = panelHeight - margin * 2 - 6;
        int rightX = contentX + columnWidth + 16;
        int rightWidth = contentWidth - columnWidth - 16;
        int creationHeight = 74;
        int listY = contentY + creationHeight + 8;
        int listHeight = contentHeight - creationHeight - 8;

        //------|TABS|-------------------------------------------------------------------------------------------------/

        addPanel(tab, contentX, contentY, columnWidth, columnHeight, "quests_panel",
                0xCC171B22, this.complementaryColor2);
        addPanel(tab, rightX, contentY, rightWidth, creationHeight, "progress_panel",
                0xCC171B22, this.mainColor);
        addPanel(tab, rightX, listY, rightWidth, listHeight, "idfk_what_panel",
                0xAA090B0F, darken(this.mainColor, 0.55F));
        //--------|PROGRESS|-------------------------------------------------------------------------------------------/

        addLabel(tab,rightX + margin / 2, contentY + margin / 2,
                "Progression", this.mainColor, 1.4F, YteriaText.FontType.MINECRAFT_TEEN,
                "prog_id");

        int completed = this.guild.getCompletedQuestIds().size();
        int total = CityQuest.ALL.size();
        String madeQuestsInfo = completed + "/" + total + " Quetes terminees";
        addLabel(tab,rightX + margin * 3, contentY + 30,
                madeQuestsInfo, 0xFFEEEEEE, 1.0F, YteriaText.FontType.MINECRAFT,
                "prog_quests_amt");

        YteriaProgressBar progressBar = new YteriaProgressBar(rightX + margin / 2, contentY + creationHeight - margin * 2,
                columnWidth - margin, 15, "progress");
        progressBar.setProgress(total == 0 ? 0F : (float) completed / total);
        progressBar.setFillColor(this.accentColor);
        this.tabPanel.addToTab(tab, progressBar);

        //---------|CLAIMS|--------------------------------------------------------------------------------------------/
        int usedClaims = this.guild.getClaims().size();
        addLabel(tab, rightX + 8, listY + 10, Component.translatable("gui.simplecities.guild.claims").getString(), this.mainColor, 1.15F, YteriaText.FontType.MINECRAFT_TEEN, "claims_title");
        addLabel(tab, rightX + 8, listY + 34, Component.translatable("gui.simplecities.guild.claims_available", this.guild.getAvailableClaims()).getString(), TEXT_COLOR, 1.0F, null, "claims_available");
        addLabel(tab, rightX + 8, listY + 52, Component.translatable("gui.simplecities.guild.claims_used", usedClaims).getString(), TEXT_COLOR, 1.0F, null, "claims_used");
        addLabel(tab, rightX + 8, listY + 70, Component.translatable("gui.simplecities.guild.claims_total", (usedClaims + this.guild.getAvailableClaims())).getString(), LABEL_COLOR, .9F, null, "claims_total");

        //---------|QUESTS|--------------------------------------------------------------------------------------------/
        addLabel(tab, contentX + columnWidth / 2 - margin * 2, contentY + margin / 2, Component.translatable("gui.simplecities.guild.quests_header").getString(),
                this.mainColor, 1.2F, YteriaText.FontType.MINECRAFT_TEEN, "quests_label");
        YteriaList questList = new YteriaList(contentX + 6, contentY + 24, columnWidth - 12, columnHeight - 30, "quest_list");
        questList.setPadding(3).setSpacing(3).setBackground(0x00000000).setBorder(0x00000000, 0);
        Map<String, List<CityQuest>> questsByCategory = new LinkedHashMap<>();
        CityQuest.ALL.stream().sorted(Comparator.comparingInt(CityQuest::order)).forEach(quest ->
                questsByCategory.computeIfAbsent(quest.category(), ignored -> new java.util.ArrayList<>()).add(quest));
        for (Map.Entry<String, List<CityQuest>> entry : questsByCategory.entrySet()) {
            YteriaButton category = new YteriaButton(0, 0, columnWidth - 20, 13, Component.literal(entry.getKey()),
                    "quest_category_" + entry.getKey()).setStyle(YteriaButton.Style.GHOST).setAccentColor(this.complementaryColor);
            category.setDisabled(true);
            questList.addChild(category);
            CityQuest quest = entry.getValue().stream()
                    .filter(candidate -> !this.guild.isQuestCompleted(candidate.id())).findFirst().orElse(null);
            if (quest == null) {
                YteriaButton complete = new YteriaButton(0, 0, columnWidth - 20, 20, Component.translatable("gui.simplecities.guild.category_completed"),
                        "quest_category_done_" + entry.getKey()).setStyle(YteriaButton.Style.SOLID).setAccentColor(POSITIVE_COLOR);
                complete.setDisabled(true);
                questList.addChild(complete);
                continue;
            }
            ItemStack stack = new ItemStack(quest.item(), quest.amount());
            questList.addChild(new YteriaQuestEntry(columnWidth - 20, stack,
                    quest.item().getDescription().getString(), quest.title(), false,
                    () -> PacketDistributor.sendToServer(new SubmitCityQuestPacket(quest.id())), "quest_" + quest.id()));
        }
        this.tabPanel.addToTab(tab, questList);

    }

    private void buildQuest(int tab, int x, int y, int width, int height, String id,  boolean accent){
        int color = accent ? this.mainColor : darken(this.mainColor, 0.3F);
        addPanel(tab, x, y, width ,height, id, color, color);
        Item display = Items.BEDROCK;
        YteriaItem item = new YteriaItem(x, y, display.getDefaultInstance(), "display");
    }

    // ================================================================= onglet Description

    private void buildDescriptionTab(int tab) {
        int margin = 12;
        int x = panelX + margin;
        int y = panelY + margin + 6;
        int width = panelWidth - margin * 2;
        int height = panelHeight - margin * 2 - 6;
        boolean member = this.guild.isMember(this.viewerUuid);

        addPanel(tab, x, y, width, height, "description_panel", 0xCC171B22, this.complementaryColor);
        addLabel(tab, x + 10, y + 9, Component.translatable("gui.simplecities.guild.city_description").getString(), this.complementaryColor, 1.35F,
                YteriaText.FontType.MINECRAFT_TEEN, "description_title");
        YteriaTextField descriptionInput = new YteriaTextField(x + 10, y + 28, width - 20, 20,
                Component.empty(), "guild_description_input");
        descriptionInput.setPlaceholder(this.guild.getDescription().isEmpty() ? "Aucune description" : this.guild.getDescription());
        descriptionInput.setMaxLength(256);
        descriptionInput.setAccentColor(this.mainColor);
        descriptionInput.setDisabled(!this.viewerMayManageGuild);
        this.tabPanel.addToTab(tab, descriptionInput);
        YteriaButton save = new YteriaButton(x + width - 66, y + 52, 56, 18, Component.translatable("gui.simplecities.guild.save"), "save_description")
                .setAccentColor(this.mainColor);
        save.setDisabled(!this.viewerMayManageGuild);
        save.setOnClick(click -> PacketDistributor.sendToServer(new SyncGuildDataFromClient(
                this.guild.getName(), "", "", "", "", this.guild.isRecruiting(), "", descriptionInput.getValue())));
        this.tabPanel.addToTab(tab, save);

        int warpY = y + 78;
        addSeparator(tab, x + 8, warpY, width - 16, "public_warps_separator");
        addLabel(tab, x + 10, warpY + 8, Component.translatable("gui.simplecities.guild.public_warps").getString(), this.mainColor, 1.1F, null, "public_warps_title");
        warpY = addWarpNames(tab, x, warpY + 24, width, this.guild.getPublicWarpNames(), "Aucun warp public", "public");
        if (member && this.viewerMayAccessPrivateWarps) {
            addSeparator(tab, x + 8, warpY + 4, width - 16, "private_warps_separator");
            addLabel(tab, x + 10, warpY + 12, Component.translatable("gui.simplecities.guild.private_warps").getString(), this.mainColor, 1.1F, null, "private_warps_title");
            addWarpNames(tab, x, warpY + 28, width, this.guild.getPrivateWarpNames(), "Aucun warp prive", "private");
        }
    }

    private int addWarpNames(int tab, int x, int y, int width, List<String> warps, String empty, String prefix) {
        if (warps.isEmpty()) {
            addLabel(tab, x + 14, y + 3, empty, LABEL_COLOR, 0.9F, null, prefix + "_warps_empty");
            return y + 22;
        }
        int shown = Math.min(5, warps.size());
        for (int i = 0; i < shown; i++) {
            String warpName = warps.get(i);
            String label = TeleportGuildWarpPacket.CITY_WARP.equals(warpName) ? "Warp de ville" : trimTo(warpName, 30);
            YteriaButton warpButton = new YteriaButton(x + 8, y + i * 20, width - 16, 18,
                    Component.literal("TP  " + label), prefix + "_warp_" + i)
                    .setStyle(YteriaButton.Style.OUTLINE).setAccentColor(this.mainColor);
            warpButton.setOnClick(click -> PacketDistributor.sendToServer(new TeleportGuildWarpPacket(warpName)));
            this.tabPanel.addToTab(tab, warpButton);
        }
        return y + shown * 20;
    }

    // ================================================================= onglet Apparence

    private void buildAppearanceTab(int tab) {
        int margin = 12;
        int contentX = panelX + margin;
        int contentY = panelY + margin + 6;
        int contentWidth = panelWidth - margin * 2;
        int contentHeight = panelHeight - margin * 2;

        addPanel(tab, contentX, contentY, contentWidth, contentHeight, "appearance_panel",
                0xCC171B22, this.complementaryColor);
        addLabel(tab, contentX + 10, contentY + 10, Component.translatable("gui.simplecities.guild.tab.appearance").getString(), this.complementaryColor,
                1.85F, YteriaText.FontType.MINECRAFT_TEEN, "appearance_title");

        addLabel(tab, contentX + 15, contentY + 35, Component.translatable("gui.simplecities.guild_creation.city_name").getString(), this.mainColor,
                1.35F, YteriaText.FontType.MINECRAFT_TEEN, "name_title");
        YteriaTextField nameInput = new YteriaTextField(contentX + 15, contentY + 50,
                contentWidth - margin * 2, 20, Component.empty(), "name_input");
        nameInput.setAccentColor(this.mainColor);
        nameInput.setPlaceholder(this.guild.getName());
        nameInput.setMaxLength(32);
        this.tabPanel.addToTab(tab, nameInput);

        addLabel(tab, contentX + 15, contentY + 80, Component.translatable("gui.simplecities.guild.city_tag").getString(), this.mainColor,
                1.35F, YteriaText.FontType.MINECRAFT_TEEN, "tag_title");
        YteriaTextField tagInput = new YteriaTextField(contentX + 15, contentY + 95,
                contentWidth - margin * 2, 20, Component.empty(), "tag_input");
        tagInput.setAccentColor(this.mainColor);
        tagInput.setMaxLength(4);
        tagInput.setPlaceholder(this.guild.getTag());
        this.tabPanel.addToTab(tab, tagInput);

        addLabel(tab, contentX + 15, contentY + 130, Component.translatable("gui.simplecities.guild.city_discord").getString(), this.complementaryColor,
                1.35F, YteriaText.FontType.MINECRAFT_TEEN, "discord_title");
        YteriaTextField discordInput = new YteriaTextField(contentX + 15, contentY + 145,
                contentWidth - margin * 2, 20, Component.empty(), "discord_input");
        discordInput.setAccentColor(this.complementaryColor);
        discordInput.setPlaceholder(this.guild.getDiscord().isEmpty()
                ? "https://discord.gg/" : this.guild.getDiscord());
        discordInput.setValidator(value -> value.isEmpty() || value.contains("discord.gg/"));
        this.tabPanel.addToTab(tab, discordInput);

        addLabel(tab, contentX + 15, contentY + 180, Component.translatable("gui.simplecities.guild.recruitment_form").getString(), this.complementaryColor2,
                1.35F, YteriaText.FontType.MINECRAFT_TEEN, "rec_title");
        YteriaTextField formsInput = new YteriaTextField(contentX + 15, contentY + 195,
                contentWidth - margin * 2, 20, Component.empty(), "forms_input");
        formsInput.setAccentColor(this.complementaryColor2);
        formsInput.setPlaceholder(this.guild.getForms().isEmpty()
                ? "https://forms.gle/" : this.guild.getForms());
        formsInput.setValidator(value -> value.isEmpty()
                || value.contains("https://forms.gle/") || value.contains("https://docs.google.com/forms/"));
        this.tabPanel.addToTab(tab, formsInput);

        YteriaCheckBox recruitmentBox = new YteriaCheckBox(contentX + 40, contentY + 220, 15,
                Component.translatable("gui.simplecities.guild.recruitments"), this.guild.isRecruiting(), "toggle_recruitments",
                checked -> {
                    // L'etat est relu au moment de valider.
                });
        recruitmentBox.setAccentColor(this.complementaryColor2);
        recruitmentBox.setStyle(YteriaCheckBox.Style.TOGGLE);
        this.tabPanel.addToTab(tab, recruitmentBox);

        /*addLabel(tab, contentX + contentWidth - 250, contentY + 225, "Couleur:", this.mainColor,
                1.0F, YteriaText.FontType.MINECRAFT_TEEN, "color_title");
        YteriaTextField colorField = new YteriaTextField(contentX + contentWidth - 200, contentY + 220,
                70, 20, Component.translatable("gui.simplecities.guild.hex_color"), "color");
        colorField.setAccentColor(this.complementaryColor2);
        colorField.setMaxLength(8);
        colorField.setValidator(value -> value.isEmpty()
                || value.replace("#", "").replace("0x", "").matches("(?i)[0-9a-f]{0,6}"));*/
        //this.tabPanel.addToTab(tab, colorField);

        this.tabPanel.addToTab(tab, new YteriaButton(contentX + contentWidth - 90, contentY + 220,
                50, 20, Component.translatable("gui.simplecities.guild.validate"), "valider")
                .setAccentColor(this.complementaryColor2)
                .setDisabled(!this.viewerMayManageGuild)
                .setOnClick(click -> {
                    PacketDistributor.sendToServer(new SyncGuildDataFromClient(
                            this.guild.getName(),
                            nameInput.getValue(),
                            tagInput.getValue(),
                            discordInput.getValue(),
                            formsInput.getValue(),
                            recruitmentBox.isChecked(),
                            "0xFFFFFFFF",
                            this.guild.getDescription()));
                }));
    }

    // ================================================================= onglet Paramètres

    private void buildSettingsTab(int tab) {
        int margin = 12;
        int contentX = panelX + margin;
        int contentY = panelY + margin + 6;
        int contentWidth = panelWidth - margin * 2;
        int contentHeight = panelHeight - margin * 2 - 6;
        int columnWidth = 210;
        int rightX = contentX + columnWidth + 16;
        int rightWidth = contentWidth - columnWidth - 16;

        List<GuildRank> ranks = editableRanks();

        // --- permissions du rang selectionne
        addPanel(tab, contentX, contentY, columnWidth, contentHeight, "perms_panel",
                0xCC171B22, this.complementaryColor2);
        addLabel(tab, contentX + 8, contentY + 6, Component.translatable("gui.simplecities.guild.permissions").getString(), this.complementaryColor,
                1.35F, YteriaText.FontType.MINECRAFT_TEEN, "perms_title");

        if (ranks.isEmpty()) {
            addLabel(tab, contentX + 8, contentY + 30, Component.translatable("gui.simplecities.guild.no_editable_rank").getString(), LABEL_COLOR,
                    1.0F, null, "no_rank");
        } else {
            YteriaComboBox rankSelector = new YteriaComboBox(contentX + 8, contentY + 24,
                    columnWidth - 16, 20, ranks.stream().map(GuildRank::getRankName).toList(),
                    this.selectedRank, "rank_selector", index -> {
                        List<GuildRank> current = editableRanks();
                        if (index < 0 || index >= current.size()) {
                            return;
                        }
                        this.selectedRank = index;
                        this.selectedRankName = current.get(index).getRankName();
                        // On recharge les permissions reelles du rang choisi.
                        loadRankPermissions();
                        rebuildAtTab(tab);
                    });
            rankSelector.setAccentColor(this.mainColor);
            this.tabPanel.addToTab(tab, rankSelector);

            int toggleY = contentY + 52;
            addPermissionToggle(tab, contentX + 8, toggleY, "Casser/Poser des blocs",
                    this.mayBreakBlocks, "may_break_blocks", value -> this.mayBreakBlocks = value);
            addPermissionToggle(tab, contentX + 8, toggleY + 20, "Ouvrir les conteneurs",
                    this.mayOpenContainers, "may_open_containers", value -> this.mayOpenContainers = value);
            addPermissionToggle(tab, contentX + 8, toggleY + 40, "Agir au nom de la ville",
                    this.mayActInTheNameOfTheGuild, "may_act_guild", value -> this.mayActInTheNameOfTheGuild = value);
            addPermissionToggle(tab, contentX + 8, toggleY + 60, "Gérer les membres",
                    this.mayManageMembers, "may_members", value -> this.mayManageMembers = value);
            addPermissionToggle(tab, contentX + 8, toggleY + 80, "Gérer les permissions",
                    this.mayManagePermissions, "may_perms", value -> this.mayManagePermissions = value);
            addPermissionToggle(tab, contentX + 8, toggleY + 100, "Acceder aux warps prives",
                    this.mayAccessPrivateWarps, "may_private_warps", value -> this.mayAccessPrivateWarps = value);
            addPermissionToggle(tab, contentX + 8, toggleY + 120, "Gérer la ville",
                    this.mayManageGuild, "may_guild", value -> this.mayManageGuild = value);

            GuildRank selected = ranks.get(this.selectedRank);
            boolean canEditSelected = this.viewerMayManagePermissions
                    && this.guild.canModifyRank(this.viewerUuid, selected);
            this.tabPanel.addToTab(tab, new YteriaButton(contentX + columnWidth / 2 - 40,
                    contentY + contentHeight - 26, 80, 20, Component.translatable("gui.simplecities.guild.validate"), "save_rank")
                    .setStyle(YteriaButton.Style.OUTLINE)
                    .setAccentColor(this.mainColor)
                    .setDisabled(!canEditSelected)
                    .setOnClick(click -> PacketDistributor.sendToServer(new SyncGuildRankPacket(
                            List.of(this.mayBreakBlocks,
                                    this.mayManageGuild,
                                    this.mayManagePermissions,
                                    this.mayAccessPrivateWarps,
                                    this.mayOpenContainers,
                                    this.mayManageMembers,
                                    this.mayActInTheNameOfTheGuild),
                            selected.getRankName()))));
        }

        // --- creation de rang
        int creationHeight = 74;
        addPanel(tab, rightX, contentY, rightWidth, creationHeight, "creation_panel",
                0xCC171B22, this.mainColor);
        addLabel(tab, rightX + 8, contentY + 6, Component.translatable("gui.simplecities.guild.new_rank").getString(), this.mainColor,
                1.35F, YteriaText.FontType.MINECRAFT_TEEN, "new_rank_title");

        YteriaTextField rankNameInput = new YteriaTextField(rightX + 8, contentY + 24,
                rightWidth - 16, 20, Component.empty(), "rank_name");
        rankNameInput.setAccentColor(this.complementaryColor2);
        rankNameInput.setPlaceholder("Nom du grade...");
        rankNameInput.setMaxLength(24);
        this.tabPanel.addToTab(tab, rankNameInput);

        this.tabPanel.addToTab(tab, new YteriaButton(rightX + rightWidth - 78, contentY + 48,
                70, 20, Component.translatable("gui.simplecities.guild.add"), "add_rank")
                .setStyle(YteriaButton.Style.OUTLINE)
                .setAccentColor(this.complementaryColor2)
                .setDisabled(!this.viewerMayManagePermissions)
                .setOnClick(click -> {
                    String name = rankNameInput.getValue().trim();
                    if (name.isEmpty()) {
                        setFeedback(tab, "Saisis un nom de grade avant de valider.", DANGER_COLOR);
                        return;
                    }
                    PacketDistributor.sendToServer(new NewRankPacket(name));
                }));

        // --- liste des rangs
        int listY = contentY + creationHeight + 8;
        int listHeight = contentHeight - creationHeight - 8;
        addPanel(tab, rightX, listY, rightWidth, listHeight, "ranks_panel",
                0xAA090B0F, darken(this.mainColor, 0.55F));
        addLabel(tab, rightX + 8, listY + 6, Component.translatable("gui.simplecities.guild.ranks").getString(), LABEL_COLOR, 1.0F,
                YteriaText.FontType.MINECRAFT_TEEN, "ranks_header");

        if (ranks.isEmpty()) {
            addLabel(tab, rightX + 8, listY + 24, Component.translatable("gui.simplecities.guild.no_ranks").getString(), LABEL_COLOR,
                    1.0F, null, "empty_ranks");
            return;
        }

        int rowHeight = 20;
        int listTop = listY + 22;
        int visibleRows = Math.max(1, (listHeight - 22 - 22) / rowHeight);
        int pageCount = Math.max(1, ceilDiv(ranks.size(), visibleRows));
        this.ranksPage = Math.clamp((long) this.ranksPage, 0, pageCount - 1);
        int firstRow = this.ranksPage * visibleRows;
        int shownRows = Math.min(ranks.size() - firstRow, visibleRows);

        // Le rang par defaut ne peut pas etre supprime : il accueille les nouveaux membres.
        String defaultRankName = this.guild.getDefaultGuildRank().getRankName();

        for (int i = 0; i < shownRows; i++) {
            int index = firstRow + i;
            GuildRank rank = ranks.get(index);
            int rowY = listTop + i * rowHeight;
            int rowColor = index % 2 == 0
                    ? withAlpha(darken(this.mainColor, 0.70F), 0x55)
                    : withAlpha(darken(this.mainColor, 0.82F), 0x33);

            addPanel(tab, rightX + 4, rowY - 2, rightWidth - 8, rowHeight - 2,
                    "rank_row_" + i, rowColor, 0x00000000);
            addLabel(tab, rightX + 8, rowY + 2, trimTo(rank.getRankName(), 14),
                    rankColor(rank), 1.0F, null, "rank_name_" + i);

            boolean canEdit = this.viewerMayManagePermissions
                    && this.guild.canModifyRank(this.viewerUuid, rank);
            boolean isDefault = rank.getRankName().equals(defaultRankName);
            addRankButton(tab, rightX + rightWidth - 75, rowY - 1, "↑", "rank_up_" + i,
                    rank.getRankName(), GuildRankActionPacket.MOVE_UP,
                    !canEdit || index == 0, "Monter dans la hiérarchie");
            addRankButton(tab, rightX + rightWidth - 52, rowY - 1, "↓", "rank_down_" + i,
                    rank.getRankName(), GuildRankActionPacket.MOVE_DOWN,
                    !canEdit || index >= ranks.size() - 1, "Descendre dans la hiérarchie");
            addRankButton(tab, rightX + rightWidth - 29, rowY - 1, "x", "rank_delete_" + i,
                    rank.getRankName(), GuildRankActionPacket.DELETE,
                    !canEdit || isDefault, isDefault ? "Rang par défaut" : "Supprimer le rang");
        }

        addPager(tab, rightX + rightWidth - 108, listY + listHeight - 20, pageCount,
                this.ranksPage, "ranks", value -> {
                    this.ranksPage = value;
                    rebuildAtTab(tab);
                });
    }

    // ================================================================= helpers de construction

    private void addPermissionToggle(int tab, int x, int y, String label, boolean checked,
                                     String id, java.util.function.Consumer<Boolean> setter) {
        YteriaCheckBox box = new YteriaCheckBox(x, y, 15, Component.literal(label), checked, id,
                value -> setter.accept(value));
        box.setStyle(YteriaCheckBox.Style.TOGGLE);
        box.setAccentColor(this.mainColor);
        this.tabPanel.addToTab(tab, box);
    }

    private void addMemberButton(int tab, int x, int y, String label, String id, String memberId,
                                 int action, boolean disabled, String tooltip) {
        YteriaButton button = new YteriaButton(x, y, 22, 16, Component.literal(label), id);
        button.setStyle(YteriaButton.Style.SOLID);
        button.setAccentColor(switch (action){
            case GuildMemberActionPacket.KICK -> DANGER_COLOR;
            case GuildMemberActionPacket.DEMOTE -> this.mainColor;
            default -> 0xFF54D138;
        });
        button.setTooltipText(tooltip);
        button.setDisabled(disabled || memberId.isBlank());
        button.setOnClick(click -> PacketDistributor.sendToServer(
                new GuildMemberActionPacket(memberId, action)));
        this.tabPanel.addToTab(tab, button);
    }

    private void addRankButton(int tab, int x, int y, String label, String id, String rankName,
                               int action, boolean disabled, String tooltip) {
        YteriaButton button = new YteriaButton(x, y, 20, 16, Component.literal(label), id);
        button.setStyle(YteriaButton.Style.GHOST);
        button.setAccentColor(action == GuildRankActionPacket.DELETE ? DANGER_COLOR : this.mainColor);
        button.setTooltipText(tooltip);
        button.setDisabled(disabled || rankName.isBlank());
        button.setOnClick(click -> PacketDistributor.sendToServer(
                new GuildRankActionPacket(rankName, action)));
        this.tabPanel.addToTab(tab, button);
    }

    private void addPager(int tab, int x, int y, int pageCount, int currentPage, String id,
                          java.util.function.IntConsumer onChange) {
        if (pageCount <= 1) {
            return;
        }
        this.tabPanel.addToTab(tab, new YteriaButton(x, y, 30, 16, Component.literal("<"), id + "_prev")
                .setStyle(YteriaButton.Style.SOLID)
                .setAccentColor(this.mainColor)
                .setDisabled(currentPage == 0)
                .setOnClick(click -> onChange.accept(currentPage - 1)));
        addLabel(tab, x + 38, y + 4, (currentPage + 1) + " / " + pageCount, LABEL_COLOR,
                1.0F, null, id + "_page_count");
        this.tabPanel.addToTab(tab, new YteriaButton(x + 78, y, 30, 16, Component.literal(">"), id + "_next")
                .setStyle(YteriaButton.Style.SOLID)
                .setAccentColor(this.mainColor)
                .setDisabled(currentPage >= pageCount - 1)
                .setOnClick(click -> onChange.accept(currentPage + 1)));
    }

    /** Un panneau decoratif : desactive, il laisse passer les clics vers les widgets dessous. */
    private void addPanel(int tab, int x, int y, int width, int height, String id,
                          int fillColor, int borderColor) {
        YteriaShape shape = new YteriaShape(x, y, width, height, YteriaShape.ShapeType.RECTANGLE, id);
        shape.setFill(fillColor);
        if (borderColor != 0x00000000) {
            shape.setBorder(borderColor, 1);
        }
        shape.setDisabled(true);
        this.tabPanel.addToTab(tab, shape);
    }

    private void addLabel(int tab, int x, int y, String text, int color, float scale,
                          YteriaText.FontType font, String id) {
        // The bundled pixel font has no UTF-8 glyph table. Keep its labels ASCII while
        // leaving chat messages and user input untouched.
        String asciiText = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^\\x20-\\x7E]", "");
        YteriaText label = new YteriaText(x, y, Component.literal(asciiText), id);
        label.setHoverEffect(false);
        label.setColor(color);
        label.setScale(scale);
        if (font != null) {
            label.setFont(font);
        }
        label.setDisabled(true);
        this.tabPanel.addToTab(tab, label);
    }

    private void addSeparator(int tab, int x, int y, int width, String id) {
        YteriaSeparator separator = new YteriaSeparator(x, y, width,
                YteriaSeparator.Orientation.HORIZONTAL, id);
        separator.setColor(this.complementaryColor2);
        separator.setDisabled(true);
        this.tabPanel.addToTab(tab, separator);
    }

    public void rebuildAtTab(int tab) {
        this.selectedTab = tab;
        rebuildWidgets();
        this.tabPanel.setSelectedTab(tab);
    }

    // ================================================================= utilitaires

    private void copyToClipboard(int tab, String value, String message) {
        Minecraft.getInstance().keyboardHandler.setClipboard(value);
        setFeedback(tab, message, POSITIVE_COLOR);
    }

    /** Lecture defensive du champ de montant : un champ vide ne doit pas lever d'exception. */
    private static int parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static int indexOfRank(List<GuildRank> ranks, String rankName) {
        if (rankName == null || rankName.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < ranks.size(); i++) {
            if (rankName.equals(ranks.get(i).getRankName())) {
                return i;
            }
        }
        return -1;
    }

    private static int ceilDiv(int value, int divisor) {
        return (value + divisor - 1) / divisor;
    }

    private static String formatMoney(double money) {
        return String.valueOf(Math.round(money));
    }

    private static String formatDate(long timestamp) {
        if (timestamp <= 0L) {
            return "-";
        }
        return DATE_FORMAT.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
    }

    private int rankColor(GuildRank rank) {
        if (rank == null) {
            return LABEL_COLOR;
        }
        if (rank.isOwner()) {
            return this.mainColor;
        }
        List<GuildRank> ranks = editableRanks();
        if (!ranks.isEmpty() && ranks.getFirst().getRankName().equals(rank.getRankName())) {
            return this.complementaryColor2;
        }
        return TEXT_COLOR;
    }

    static int lighten(int color, float amount) {
        return blend(color, 0xFFFFFFFF, amount);
    }

    private static int darken(int color, float amount) {
        return blend(color, 0xFF000000, amount);
    }

    private static int blend(int first, int second, float amount) {
        float ratio = Math.max(0.0F, Math.min(1.0F, amount));
        int red = Math.round(((first >>> 16) & 0xFF) * (1.0F - ratio) + ((second >>> 16) & 0xFF) * ratio);
        int green = Math.round(((first >>> 8) & 0xFF) * (1.0F - ratio) + ((second >>> 8) & 0xFF) * ratio);
        int blue = Math.round((first & 0xFF) * (1.0F - ratio) + (second & 0xFF) * ratio);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int withAlpha(int color, int alpha) {
        return ((alpha & 0xFF) << 24) | (color & 0x00FFFFFF);
    }

    private static String normalizeTag(String tag) {
        String normalized = tag == null ? "" : tag.trim().toUpperCase();
        return normalized.isEmpty() ? "----" : normalized.substring(0, Math.min(6, normalized.length()));
    }

    private static String trimTo(String value, int maxLength) {
        String text = value == null || value.isBlank() ? "Inconnue" : value.trim();
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, Math.max(0, maxLength - 3)) + "...";
    }
}
