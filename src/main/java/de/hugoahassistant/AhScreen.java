package de.hugoahassistant;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.ClickType;

public class AhScreen extends Screen {
    private EditBox amountBox;
    private EditBox priceBox;
    private Button startButton;
    private String status = "Bereit";
    private static boolean running = false;
    private static int wantedAmount = 64;
    private static int wantedPrice = 10000;
    private static int waitTicks = 0;
    private static int scanIndex = 0;
    private static int activeHotbar = -1;
    private static boolean needsSplit = false;
    private static int splitSourceMenuSlot = -1;
    private static int splitTargetMenuSlot = -1;
    private static int splitCount = 0;
    private static int actionDelay = 0;
    private static boolean splitInProgress = false;

    public AhScreen() { super(Component.literal("Hugo AH Assistant")); }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 88;
        amountBox = new EditBox(this.font, cx - 100, y + 24, 200, 20, Component.literal("Anzahl"));
        amountBox.setValue(Integer.toString(wantedAmount));
        addRenderableWidget(amountBox);
        priceBox = new EditBox(this.font, cx - 100, y + 68, 200, 20, Component.literal("Preis"));
        priceBox.setValue(Integer.toString(wantedPrice));
        addRenderableWidget(priceBox);
        startButton = Button.builder(Component.literal(running ? "LÄUFT" : "START"), b -> start())
                .bounds(cx - 100, y + 108, 96, 22).build();
        addRenderableWidget(startButton);
        addRenderableWidget(Button.builder(Component.literal("STOP"), b -> {
            running = false; splitInProgress = false; status = "Gestoppt"; refreshButton();
        }).bounds(cx + 4, y + 108, 96, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Schließen"), b -> onClose())
                .bounds(cx - 100, y + 138, 200, 20).build());
    }

    private void start() {
        try {
            int amount = Integer.parseInt(amountBox.getValue().trim());
            int price = Integer.parseInt(priceBox.getValue().trim());
            if (amount < 1 || price < 1) { status = "Anzahl und Preis müssen > 0 sein"; return; }
            wantedAmount = amount; wantedPrice = price;
            scanIndex = 0; waitTicks = 0; activeHotbar = -1; splitInProgress = false;
            running = true; status = "Suche im gesamten Inventar ..."; refreshButton();
        } catch (NumberFormatException ex) { status = "Bitte ganze Zahlen eingeben."; }
    }

    private void refreshButton() {
        if (startButton != null) startButton.setMessage(Component.literal(running ? "LÄUFT" : "START"));
    }

    static void tickAutomation(Minecraft mc) {
        if (!running || mc.player == null || mc.getConnection() == null || mc.gameMode == null) return;
        if (waitTicks > 0) { waitTicks--; return; }
        if (actionDelay > 0) { actionDelay--; return; }
        var player = mc.player;
        var menu = player.inventoryMenu;

        // Finish a split: the chosen quantity is in an empty hotbar slot; the remainder is returned.
        if (splitInProgress) {
            mc.gameMode.handleInventoryMouseClick(menu.containerId, splitSourceMenuSlot, 0, ClickType.PICKUP, player);
            splitInProgress = false;
            activeHotbar = splitTargetMenuSlot - 36;
            player.getInventory().setSelectedSlot(activeHotbar);
            HugoAHAssistant.sendAhCommand(wantedPrice);
            status = "Angebot gesendet: " + wantedAmount;
            waitTicks = 60;
            scanIndex = 0; // rescan after server has had time to update inventory
            return;
        }

        // After selecting a full stack, sell it.
        if (activeHotbar >= 0) {
            player.getInventory().setSelectedSlot(activeHotbar);
            HugoAHAssistant.sendAhCommand(wantedPrice);
            status = "Angebot gesendet";
            activeHotbar = -1;
            waitTicks = 60;
            scanIndex = 0;
            return;
        }

        // Search all 36 player inventory slots. Inventory indices 0-8 are hotbar,
        // 9-35 are the main inventory; menu slots are 36-44 and 9-35 respectively.
        while (scanIndex < 36) {
            int invIndex = scanIndex++;
            ItemStack stack = player.getInventory().getItem(invIndex);
            if (stack.isEmpty()) continue;
            int sourceMenuSlot = invIndex < 9 ? 36 + invIndex : invIndex;
            if (stack.getCount() < wantedAmount) continue;

            if (stack.getCount() == wantedAmount) {
                if (invIndex < 9) {
                    activeHotbar = invIndex;
                    return;
                }
                int emptyHotbar = findEmptyHotbar(player.getInventory());
                if (emptyHotbar < 0) { status = "Kein freier Hotbar-Slot zum Verkaufen"; running = false; refreshButton(); return; }
                mc.gameMode.handleInventoryMouseClick(menu.containerId, sourceMenuSlot, emptyHotbar, ClickType.SWAP, player);
                activeHotbar = emptyHotbar;
                return;
            }

            // Split wantedAmount items into a free hotbar slot using normal inventory clicks.
            int target = findEmptyHotbar(player.getInventory());
            if (target < 0) { status = "Bitte einen Hotbar-Slot freimachen"; running = false; refreshButton(); return; }
            splitSourceMenuSlot = sourceMenuSlot;
            splitTargetMenuSlot = 36 + target;
            splitCount = wantedAmount;
            mc.gameMode.handleInventoryMouseClick(menu.containerId, sourceMenuSlot, 0, ClickType.PICKUP, player);
            for (int i = 0; i < splitCount; i++) {
                mc.gameMode.handleInventoryMouseClick(menu.containerId, splitTargetMenuSlot, 1, ClickType.PICKUP, player);
            }
            // Return the cursor remainder to the original source slot on the next tick.
            splitInProgress = true;
            actionDelay = 1;
            return;
        }
        running = false;
        status = "Fertig – keine passenden Items mehr gefunden";
        refreshButton();
    }

    private static int findEmptyHotbar(Inventory inventory) {
        for (int i = 0; i < 9; i++) if (inventory.getItem(i).isEmpty()) return i;
        return -1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int cx = this.width / 2; int y = this.height / 2 - 88;
        graphics.fill(cx - 118, y - 18, cx + 118, y + 168, 0xEE171923);
        graphics.fill(cx - 118, y - 18, cx + 118, y + 7, 0xFF252A3A);
        graphics.centeredText(this.font, Component.literal("HUGO AH ASSISTANT"), cx, y - 10, 0xFFB7A2FF);
        graphics.text(this.font, "Anzahl pro Angebot (z. B. 1 = Einzelangebote)", cx - 100, y + 10, 0xFFE6E6F0);
        graphics.text(this.font, "Preis pro Angebot", cx - 100, y + 54, 0xFFE6E6F0);
        graphics.text(this.font, "Inventar: alle 36 Slots", cx - 100, y + 94, 0xFFB7A2FF);
        graphics.text(this.font, "Status: " + status, cx - 100, y + 158, 0xFFFFFFFF);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override public void onClose() { Minecraft.getInstance().gui.setScreen(null); }
}
