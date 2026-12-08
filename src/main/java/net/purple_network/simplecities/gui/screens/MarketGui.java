package net.purple_network.simplecities.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import net.purple_network.simplecities.gui.YteriaScreen;
import net.purple_network.simplecities.gui.components.*;
import net.purple_network.simplecities.market.Trade;
import net.purple_network.simplecities.network.market_packet.CreateTradePacket;
import net.purple_network.simplecities.network.market_packet.ExecuteTradePacket;
import net.purple_network.simplecities.network.market_packet.RemoveTradePacket;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static net.purple_network.simplecities.gui.screens.GuildGui.lighten;
import static net.purple_network.simplecities.gui.utils.RenderUtils.withAlpha;

public class MarketGui extends YteriaScreen {

    private Trade selectedTrade;

    private static final int LABEL_COLOR = 0xFF9DA7B3;

    private YteriaTabPanel tabPanel;
    private final int mainColor;
    private final int complementaryColor;
    private final int complementaryColor2;
    private final String ownerName;
    private final BlockPos marketPos;
    private int selectedTab;
    private boolean manage = false;
    Map<Trade, Integer> trades;
    private final List<Trade> createdTrades = new ArrayList<>();
    private ItemStack giveStack = ItemStack.EMPTY;
    private ItemStack receiveStack = ItemStack.EMPTY;
    private String selectingSlot = null;

    public MarketGui(BlockPos marketPos, Map<Trade, Integer> trades, boolean manage, String ownerName) {
        super(Component.translatable("gui.simplecities.market.title"));
        setPanelSize(460, 270);
        setBgColor(0xAA000000);

        this.marketPos = marketPos;
        this.mainColor = withAlpha(0xFFD18538, 0xFF);
        this.complementaryColor = lighten(0xFF3884D1, 0.42F);
        this.complementaryColor2 = lighten(0xFF3884D1, 0.18F);
        this.trades = trades;
        this.manage = manage;
        this.ownerName = ownerName;


    }
    @Override
    public void init(){
        super.init();

        this.tabPanel = new YteriaTabPanel(this.panelX, this.panelY - 20,
                this.panelWidth, this.panelHeight + 20, "tabs");
        this.tabPanel.setAccentColor(this.accentColor);

        int tradesTab = this.tabPanel.addTab(Component.translatable("gui.simplecities.market.tab.market"));
        this.selectedTab = tradesTab;
        buildTradesTab(tradesTab);

        if (this.manage){
            int managementTab = this.tabPanel.addTab(Component.translatable("gui.simplecities.market.tab.manage"));
            buildGestionTab(managementTab);
        }

        addYteriaWidget(this.tabPanel);
    }

    private void buildTradesTab(int tab){
        int margin = 12;
        int contenX = this.panelX + margin;
        int contentY = this.panelY  + margin;
        int contentWidth = this.panelWidth - margin;
        int contentHeight = this.panelHeight - margin;


        //---------|PANELS|--------------------------------------------------------------------------------------------/
        addPanel(tab, contenX + contentWidth / 2 - margin / 2, contentY, contentWidth / 2, contentHeight, "tradelist_panel",
                0xEE111318, this.complementaryColor2);

        addPanel(tab, contenX + margin / 2, contentY, contentWidth / 2 - 3 * margin, contentHeight / 4, "trader_info",
                0xEE111318, this.complementaryColor2);

        addPanel(tab, contenX + margin / 2, contentY + contentHeight / 3,
                contentWidth / 2 - 3 * margin, contentHeight / 2 + margin * 3, "trade_panel",
                0xEE111318, this.complementaryColor2);
        //---------|TRADER INFO|---------------------------------------------------------------------------------------/
        addLabel(tab, contenX + contentWidth / 8, contentY + margin / 2,
                Component.translatable("gui.simplecities.market.header").getString(), this.mainColor, 2.5F,
                YteriaText.FontType.MINECRAFT_TEEN, "title");

        addLabel(tab, contenX + contentWidth / 9, (int) (contentY + margin * 3.3), this.ownerName,
                this.complementaryColor, 1.5F, YteriaText.FontType.MINECRAFT_TEEN, "player");
        //---------|TRADE LIST|----------------------------------------------------------------------------------------/
        YteriaList tradeList = new YteriaList(contenX + contentWidth / 2 - margin / 2, contentY,
                contentWidth / 2, contentHeight, "tradelist_scroll");
        tradeList.setPadding(6);
        tradeList.setSpacing(6);

        for (Trade trade : this.trades.keySet()) {
            tradeList.addChild(createTradeRow(tab, trade, this.trades.get(trade),
                    contentWidth / 2 - margin - 8, false, false));
        }
        this.tabPanel.addToTab(tab, tradeList);
        //---------|SELECTED TRADE|------------------------------------------------------------------------------------/
        if (this.selectedTrade == null){

            this.tabPanel.addToTab(tab, new YteriaText(contenX + margin * 3, (int) (contentY + (double) contentHeight / 2 + margin * 2.5),
                    Component.translatable("gui.simplecities.market.no_trade_selected"), "nt_text"));
            return;
        }
        this.tabPanel.addToTab(tab, new YteriaText(contenX + margin, contentY + contentHeight / 3 + margin,
                Component.translatable("gui.simplecities.market.trade_header"), "nt_text").setColor(this.mainColor).setScale(2.7F)
                .setFont(YteriaText.FontType.MINECRAFT_TEEN));

        this.tabPanel.addToTab(tab, new YteriaText(contenX + margin * 2, contentY + contentHeight / 3 + margin * 4,
                Component.translatable("gui.simplecities.market.receive"), "nt_text").setColor(0xFFAAAAAA).setScale(1F)
                .setFont(YteriaText.FontType.MINECRAFT));
        addItemStack(tab, contenX + margin * 7, contentY + contentHeight / 3 + margin * 4 - 6, this.selectedTrade.give());

        this.tabPanel.addToTab(tab, new YteriaText(contenX + margin * 2, contentY + contentHeight / 2 + margin * 3,
                Component.translatable("gui.simplecities.market.give"), "nt_text").setColor(0xFFAAAAAA).setScale(1F)
                .setFont(YteriaText.FontType.MINECRAFT));
        addItemStack(tab, contenX + margin * 5, contentY + contentHeight / 2 + margin * 3 - 6, this.selectedTrade.receive());

        int maxTradeCount = this.trades.getOrDefault(this.selectedTrade, 0);
        YteriaTextField amtField = new YteriaTextField(contenX + margin * 2, contentY + contentHeight - margin * 4,
                margin * 3, 23, Component.literal(String.valueOf(maxTradeCount)), "amt_tf")
                .setValue("1")
                .setValidator(s -> s.isEmpty() || (s.matches("\\d+") && fromValue(s, maxTradeCount)));
        this.tabPanel.addToTab(tab, amtField);

        this.tabPanel.addToTab(tab, new YteriaButton(contenX + margin * 6, contentY + contentHeight - margin * 4,
                90, 23, Component.translatable("gui.simplecities.market.trade_btn"), "trade_btn")
                .setOnClick(click -> {
                    String raw = amtField.getValue();
                    if (raw == null || !raw.matches("\\d+")) return;
                    int count = Integer.parseInt(raw);
                    if (count <= 0) return;
                    if (this.marketPos != null) {
                        PacketDistributor.sendToServer(new ExecuteTradePacket(this.marketPos, this.selectedTrade, count));
                    }
                }));


    }

    private boolean fromValue(String s, int max){
        if (s.matches("\\d+")){
            return Integer.parseInt(s) <= max;
        }
        return false;
    }


    private void buildGestionTab(int tab){
        int margin = 12;
        int contenX = this.panelX + margin;
        int contentY = this.panelY  + margin;
        int contentWidth = this.panelWidth - margin;
        int contentHeight = this.panelHeight - margin;


        //---------|PANELS|--------------------------------------------------------------------------------------------/
        int panelWidth = contentWidth / 2;
        addPanel(tab, contenX + contentWidth / 2 - margin / 2, contentY,panelWidth, contentHeight , "tradelist_panel",
                0xEE111318, this.complementaryColor2);

        //---------|TRADE LIST|----------------------------------------------------------------------------------------/
        YteriaList gestionTradeList = new YteriaList(contenX + contentWidth / 2 - margin / 2, contentY,
                panelWidth, contentHeight, "gestion_tradelist_scroll");
        gestionTradeList.setPadding(6);
        gestionTradeList.setSpacing(6);

        for (Trade trade : this.trades.keySet()) {
            int amount = this.trades.get(trade);
            gestionTradeList.addChild(createTradeRow(tab, trade, amount,
                    contentWidth / 2 - margin - 8, amount == 0, true));
        }
        this.tabPanel.addToTab(tab, gestionTradeList);

        //---------|TRADE CREATION|------------------------------------------------------------------------------------/
        addPanel(tab, contenX, contentY, contentWidth / 2 - 3 * margin, contentHeight, "trade_creation",
                0xEE111318, this.complementaryColor2);
        addLabel(tab, contenX + 2 * margin, contentY + margin,
                Component.translatable("gui.simplecities.market.new_trade").getString(), this.mainColor, 2.2F,
                YteriaText.FontType.MINECRAFT_TEEN, "nt_title");




        //--------------BUTTONS-----------------------------------------------------------------------------------------
        int giveBtnX = contenX + margin * 2;
        int slotBtnY = contentY + contentHeight / 5 + margin;
        int receiveBtnX = contenX + contentWidth / 5 + margin * 3;

        this.tabPanel.addToTab(tab, new YteriaButton(giveBtnX, slotBtnY,
                35, 35, Component.literal(""), "select_give").setStyle(YteriaButton.Style.OUTLINE)
                .setAccentColor("give".equals(this.selectingSlot) ? 0xFFFFAA00 : 0xFFB02B0C)
                .setOnClick(click -> {
                    this.selectingSlot = "give";
                    rebuildAtTab(tab);
                }));
        if (!this.giveStack.isEmpty()) {
            addItemStack(tab, giveBtnX + 9, slotBtnY + 9, this.giveStack);
        }

        this.tabPanel.addToTab(tab, new YteriaButton(receiveBtnX, slotBtnY,
                35, 35, Component.literal(""), "select_receive").setStyle(YteriaButton.Style.OUTLINE)
                .setAccentColor("receive".equals(this.selectingSlot) ? 0xFFFFAA00 : 0xFF2ECC71)
                .setOnClick(click -> {
                    this.selectingSlot = "receive";
                    rebuildAtTab(tab);
                }));
        if (!this.receiveStack.isEmpty()) {
            addItemStack(tab, receiveBtnX + 9, slotBtnY + 9, this.receiveStack);
        }
        //--------------------------------------------------------------------------------------------------------------

        //----------------------------QUANTITY SELECTOR GIVE------------------------------------------------------------
        this.tabPanel.addToTab(tab, new YteriaButton(contenX + margin, contentY + contentHeight / 5 + margin + 5,
                10, 10, Component.literal("▲"), "give_increase").setStyle(YteriaButton.Style.GHOST)
                .setAccentColor(0xFF2ECC71)
                .setOnClick(click -> {
                    if (!this.giveStack.isEmpty()) {
                        this.giveStack.setCount(Math.min(this.giveStack.getMaxStackSize(), this.giveStack.getCount() + 1));
                        rebuildAtTab(tab);
                    }
                }));

        this.tabPanel.addToTab(tab, new YteriaButton(contenX + margin, contentY + contentHeight / 5 + margin * 2 + 5,
                10, 10, Component.literal("▼"), "give_decrease").setStyle(YteriaButton.Style.GHOST)
                .setAccentColor(0xFFB02B0C)
                .setOnClick(click -> {
                    if (!this.giveStack.isEmpty()) {
                        this.giveStack.setCount(Math.max(1, this.giveStack.getCount() - 1));
                        rebuildAtTab(tab);
                    }
                }));

        //----------------------------QUANTITY SELECTOR RECEIVE---------------------------------------------------------
        this.tabPanel.addToTab(tab, new YteriaButton(contenX + contentWidth / 3 + margin,
                contentY + contentHeight / 5 + margin + 5,
                10, 10, Component.literal("▲"), "receive_increase").setStyle(YteriaButton.Style.GHOST)
                .setAccentColor(0xFF2ECC71)
                .setOnClick(click -> {
                    if (!this.receiveStack.isEmpty()) {
                        this.receiveStack.setCount(Math.min(this.receiveStack.getMaxStackSize(), this.receiveStack.getCount() + 1));
                        rebuildAtTab(tab);
                    }
                }));

        this.tabPanel.addToTab(tab, new YteriaButton(contenX + contentWidth / 3 + margin,
                contentY + contentHeight / 5 + margin * 2 + 5,
                10, 10, Component.literal("▼"), "receive_decrease").setStyle(YteriaButton.Style.GHOST)
                .setAccentColor(0xFFB02B0C)
                .setOnClick(click -> {
                    if (!this.receiveStack.isEmpty()) {
                        this.receiveStack.setCount(Math.max(1, this.receiveStack.getCount() - 1));
                        rebuildAtTab(tab);
                    }
                }));

        //--------------LABELS------------------------------------------------------------------------------------------
        this.tabPanel.addToTab(tab, new YteriaText(contenX + contentWidth / 8 + margin * 2,
                contentY + contentHeight / 5 + 18, Component.literal("⇄"), "trade_arrows").setScale(3.0F)
                .setColor(this.complementaryColor).setDisabled(true));

        this.tabPanel.addToTab(tab, new YteriaText(contenX + margin * 2 + 6, contentY + contentHeight / 5 + 55,
                Component.translatable("gui.simplecities.market.give"), "give_label").setColor(0xFFB02B0C));

        this.tabPanel.addToTab(tab, new YteriaText(contenX + contentWidth / 5 + margin * 3,
                contentY + contentHeight / 5 + 55,
                Component.translatable("gui.simplecities.market.receive"), "receive_label").setColor(0xFF2ECC71));

        //--------------CREATE BUTTON-----------------------------------------------------------------------------------
        this.tabPanel.addToTab(tab, new YteriaButton(contenX + margin * 2, contentY + contentHeight / 5 + 72,
                contentWidth / 2 - 7 * margin, 20, Component.translatable("gui.simplecities.market.create"), "create_trade_btn")
                .setStyle(YteriaButton.Style.SOLID)
                .setAccentColor(0xFF2ECC71)
                .setDisabled(this.giveStack.isEmpty() || this.receiveStack.isEmpty())
                .setOnClick(click -> {
                    if (this.giveStack.isEmpty() || this.receiveStack.isEmpty()) return;
                    UUID ownerUuid = Minecraft.getInstance().player != null
                            ? Minecraft.getInstance().player.getUUID()
                            : new UUID(0, 0);
                    Trade newTrade = new Trade(ownerUuid, this.receiveStack.copy(), this.giveStack.copy());
                    this.createdTrades.add(newTrade);
                    this.trades.put(newTrade, 0);
                    if (this.marketPos != null) {
                        PacketDistributor.sendToServer(new CreateTradePacket(this.marketPos, newTrade));
                    }
                    rebuildAtTab(tab);
                }));
        //--------------------------------------------------------------------------------------------------------------

        //-------------------------------INVENTORY----------------------------------------------------------------------
        assert Minecraft.getInstance().player != null;
        List<Item> itemsInInventory = Minecraft.getInstance().player.getInventory().items.stream()
                .filter(stack -> !stack.isEmpty())
                .map(ItemStack::getItem)
                .distinct()
                .toList();

        int invWidth = contentWidth / 2 - 4 * margin;
        int invHeight = contentHeight / 2 - 14;
        YteriaList inventoryScroll = new YteriaList(contenX + margin / 2, contentY + contentHeight / 2 + 8,
                invWidth, invHeight, "inventory_scroll");
        inventoryScroll.setPadding(4);
        inventoryScroll.setSpacing(4);

        int slotSize = 22;
        int itemsPerRow = Math.max(1, (invWidth - 12) / (slotSize + 4));
        YteriaRow currentRow = null;
        for (int i = 0; i < itemsInInventory.size(); i++) {
            if (i % itemsPerRow == 0) {
                currentRow = new YteriaRow(0, 0, invWidth - 12, slotSize, "inv_row_" + (i / itemsPerRow));
                currentRow.setSpacing(4);
                inventoryScroll.addChild(currentRow);
            }
            Item item = itemsInInventory.get(i);
            YteriaContainer slotContainer = new YteriaContainer(0, 0, slotSize, slotSize, "inv_slot_" + i) {
                private int lastX = 0;
                private int lastY = 0;

                @Override
                protected void updateLayout() {
                    int dx = getX() - this.lastX;
                    int dy = getY() - this.lastY;
                    if (dx != 0 || dy != 0) {
                        for (net.minecraft.client.gui.components.AbstractWidget child : this.children) {
                            child.setX(child.getX() + dx);
                            child.setY(child.getY() + dy);
                        }
                        this.lastX = getX();
                        this.lastY = getY();
                    }
                }
            };
            slotContainer.addChild(new YteriaButton(0, 0, slotSize, slotSize, Component.literal(""), "inv_btn_" + i)
                    .setStyle(YteriaButton.Style.OUTLINE)
                    .setAccentColor(this.complementaryColor2)
                    .setOnClick(click -> {
                        if ("give".equals(this.selectingSlot)) {
                            int count = this.giveStack.isEmpty() ? 1 : this.giveStack.getCount();
                            this.giveStack = new ItemStack(item, Math.min(count, item.getDefaultMaxStackSize()));
                            rebuildAtTab(tab);
                        } else if ("receive".equals(this.selectingSlot)) {
                            int count = this.receiveStack.isEmpty() ? 1 : this.receiveStack.getCount();
                            this.receiveStack = new ItemStack(item, Math.min(count, item.getDefaultMaxStackSize()));
                            rebuildAtTab(tab);
                        }
                    }));
            slotContainer.addChild(new YteriaItem(3, 3, new ItemStack(item), "inv_item_" + i).setDisabled(true));
            currentRow.addChild(slotContainer);
        }
        this.tabPanel.addToTab(tab, inventoryScroll);




    }


    private YteriaContainer createTradeRow(int tab, Trade trade, int amount, int width, boolean disabled, boolean isManagement) {
        int contentWidth = this.panelWidth - 12;
        YteriaContainer row = new YteriaContainer(0, 0, width, 32, "trade_row") {
            private int lastX = 0;
            private int lastY = 0;

            @Override
            protected void updateLayout() {
                int dx = getX() - this.lastX;
                int dy = getY() - this.lastY;
                if (dx != 0 || dy != 0) {
                    for (net.minecraft.client.gui.components.AbstractWidget child : this.children) {
                        child.setX(child.getX() + dx);
                        child.setY(child.getY() + dy);
                    }
                    this.lastX = getX();
                    this.lastY = getY();
                }
            }
        };

        YteriaShape bg = new YteriaShape(0, 0, width, 32, YteriaShape.ShapeType.RECTANGLE, "panel");
        bg.setFill(disabled ? 0xFFB02B0C : 0x77353535);
        bg.setBorder(0x77353535, 1);
        bg.setDisabled(true);
        row.addChild(bg);

        row.addChild(new YteriaItem(12, 6, trade.receive(), "item_receive").setDisabled(true));
        row.addChild(new YteriaItem(contentWidth / 6, 6, trade.give(), "item_give").setDisabled(true));

        row.addChild(new YteriaText(contentWidth / 10 - 4, 7, Component.literal("⇄"), "trade_arrows")
                .setScale(3.0F).setColor(this.complementaryColor).setDisabled(true));

        row.addChild(new YteriaText(contentWidth / 4 - 4, 11,
                Component.literal(String.valueOf(amount)), "ta")
                .setScale(1.5F).setColor(0xFF656565).setDisabled(true));

        if (isManagement) {
            row.addChild(new YteriaButton(contentWidth / 3, 6, 50, 20,
                    Component.translatable("gui.simplecities.market.remove"), "trade_rmv").setAccentColor(0xFFB02B0C)
                    .setOnClick(click -> {
                        this.trades.remove(trade);
                        this.createdTrades.remove(trade);
                        if (this.selectedTrade == trade) {
                            this.selectedTrade = null;
                        }
                        if (this.marketPos != null) {
                            PacketDistributor.sendToServer(new RemoveTradePacket(this.marketPos, trade));
                        }
                        rebuildAtTab(tab);
                    }));
        } else {
            row.addChild(new YteriaButton(contentWidth / 3, 6, 50, 20,
                    Component.translatable("gui.simplecities.market.trade_btn"), "trade_btn")
                    .setOnClick(click -> {
                        this.selectedTrade = trade;
                        rebuildAtTab(tab);
                    }));
        }

        return row;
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

    private void addItemStack(int tab, int x, int y, ItemStack stack) {
        YteriaWidget itemStack = new YteriaItem(x, y, stack, "item").setDisabled(true);

        this.tabPanel.addToTab(tab, itemStack);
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
        YteriaText label = new YteriaText(x, y, Component.literal(text), id);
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

    public void buildSelectorInventory(int tab){}

}

