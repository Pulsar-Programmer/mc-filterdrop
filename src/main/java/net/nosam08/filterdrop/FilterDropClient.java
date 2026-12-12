package net.nosam08.filterdrop;

import com.mojang.blaze3d.platform.InputConstants;
import main.walksy.lib.api.config.Config;
import main.walksy.lib.api.config.value.WLKeyMapping;
import main.walksy.lib.api.event.WalksyLibEvents;
import main.walksy.lib.core.gui.WalksyLibPanelScreen;
import main.walksy.lib.core.gui.widget.options.types.KeybindOptionWidget;
import main.walksy.lib.core.platform.WLClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.nosam08.filterdrop.config.FilterDropConfig;
import net.nosam08.filterdrop.mixin.AbstractContainerScreenAccessor;
import net.nosam08.filterdrop.mixin.RecipeBookAccessor;
import net.nosam08.filterdrop.mixin.RecipeBookScreenAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FilterDropClient implements ClientModInitializer {
    public static final String MOD_ID = "filterdrop";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final FilterDropConfig CONFIG = new FilterDropConfig();

    public static final WLKeyMapping TOGGLE_KEY = WLKeyMapping.create(
        "key.filterdrop.toggle",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping HOLD_BYPASS_KEY = WLKeyMapping.create(
        "key.filterdrop.hold_bypass",
        InputConstants.KEY_LSHIFT,
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping NEXT_SAVE_KEY = WLKeyMapping.create(
        "key.filterdrop.next_save",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping PREVIOUS_SAVE_KEY = WLKeyMapping.create(
        "key.filterdrop.previous_save",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping OPEN_CONFIG_KEY = WLKeyMapping.create(
        "key.filterdrop.open_config",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping FILTER_INVENTORY_KEY = WLKeyMapping.createLocal(
        "key.filterdrop.filter_inventory",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping DROP_DUPLICATES_KEY = WLKeyMapping.createLocal(
        "key.filterdrop.drop_duplicates",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping ADD_HOVERED_ITEM_KEY = WLKeyMapping.createLocal(
        "key.filterdrop.add_hovered_item",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    private static Config walksyConfig;
    private static final DropController DROP_CONTROLLER = new DropController();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        WalksyLibEvents.KEY_INPUT.register((key, action, scancode, modifiers) -> {
            if (action == InputConstants.PRESS) {
                onInventoryActionKey(InputConstants.getKey(new KeyEvent(key, scancode, modifiers)), true);
            }
        });
        WalksyLibEvents.MOUSE_BUTTON_INPUT.register((button, action, modifiers) -> {
            if (action == InputConstants.PRESS) {
                onInventoryActionKey(InputConstants.Type.MOUSE.getOrCreate(button), false);
            }
        });
        LOGGER.info("FilterDrop initialized.");
    }

    private static void onInventoryActionKey(InputConstants.Key key, boolean keyboard) {
        boolean filter = isBoundTo(FILTER_INVENTORY_KEY, key);
        boolean duplicates = isBoundTo(DROP_DUPLICATES_KEY, key);
        boolean addHoveredItem = isBoundTo(ADD_HOVERED_ITEM_KEY, key);
        if (!filter && !duplicates && !addHoveredItem) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        Screen screen = client.screen;
        if (client.getOverlay() != null) {
            return;
        }
        if (keyboard && screen instanceof InventoryScreen inventory && isRecipeSearchFocused(inventory)) {
            return;
        }
        if (addHoveredItem && screen instanceof AbstractContainerScreen<?> container) {
            double mouseX = client.mouseHandler.getScaledXPos(client.getWindow());
            double mouseY = client.mouseHandler.getScaledYPos(client.getWindow());
            Slot slot = ((AbstractContainerScreenAccessor) container).filterdrop$getHoveredSlot(mouseX, mouseY);
            addHoveredItem(client, slot);
        }
        if (screen != null && !(screen instanceof InventoryScreen)) {
            return;
        }
        if (filter) {
            filterInventory(client);
        }
        if (duplicates) {
            dropDuplicates(client);
        }
    }

    private static void addHoveredItem(Minecraft client, Slot slot) {
        if (client.player == null || slot == null || !slot.hasItem()) {
            return;
        }
        String save = CONFIG.activeSave();
        if (save == null) {
            client.player.displayClientMessage(Component.translatable("message.filterdrop.no_list_saves"), true);
            return;
        }
        ItemStack stack = slot.getItem();
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        var entries = CONFIG.saveEntries(save);
        if (entries.stream().anyMatch(entry -> entry != null && itemId.equals(Identifier.tryParse(entry.trim())))) {
            client.player.displayClientMessage(Component.translatable(
                "message.filterdrop.item_already_listed", stack.getHoverName(), save), true);
            return;
        }
        entries.add(itemId.toString());
        if (walksyConfig != null) {
            walksyConfig.saveAndNotify();
        }
        client.player.displayClientMessage(Component.translatable("message.filterdrop.item_added", stack.getHoverName(), save), true);
    }

    private static boolean isBoundTo(WLKeyMapping mapping, InputConstants.Key key) {
        return !mapping.isUnbound() && mapping.currentKey().equals(key);
    }

    private static boolean isRecipeSearchFocused(InventoryScreen screen) {
        RecipeBookComponent<?> book = ((RecipeBookScreenAccessor) screen).filterdrop$getRecipeBook();
        EditBox searchBox = ((RecipeBookAccessor) book).filterdrop$getSearchBox();
        return book.isVisible() && searchBox != null && searchBox.isFocused();
    }

    private void onClientTick(Minecraft client) {
        while (TOGGLE_KEY.consumeClick()) {
            CONFIG.enabled = !CONFIG.enabled;
            if (walksyConfig != null) {
                walksyConfig.saveAndNotify();
            }
            if (client.player != null) {
                client.player.displayClientMessage(
                    Component.literal("FilterDrop: " + (CONFIG.enabled ? "Enabled" : "Disabled")),
                    true
                );
            }
        }
        if (OPEN_CONFIG_KEY.consumeClick()) {
            while (OPEN_CONFIG_KEY.consumeClick()) {
                // Coalesce presses queued before the config screen opens.
            }
            if (!(WLClient.screen() instanceof ShortcutConfigScreen)) {
                WLClient.setScreen(new ShortcutConfigScreen(WLClient.screen()));
            }
        }
        while (NEXT_SAVE_KEY.consumeClick()) {
            cycleSave(client, 1);
        }
        while (PREVIOUS_SAVE_KEY.consumeClick()) {
            cycleSave(client, -1);
        }
        DROP_CONTROLLER.onClientTick(client, HOLD_BYPASS_KEY.isHeld());
    }

    private static final class ShortcutConfigScreen extends WalksyLibPanelScreen {
        private boolean closingWithShortcut;

        private ShortcutConfigScreen(Screen parent) {
            super(parent, "FilterDrop");
            preselect(MOD_ID);
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            return closeWithShortcut(InputConstants.getKey(event)) || super.keyPressed(event);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            return closeWithShortcut(InputConstants.Type.MOUSE.getOrCreate(event.button()))
                || super.mouseClicked(event, doubleClick);
        }

        private boolean closeWithShortcut(InputConstants.Key key) {
            if (KeybindOptionWidget.capturing() != null || OPEN_CONFIG_KEY.isUnbound()
                || !OPEN_CONFIG_KEY.currentKey().equals(key)) {
                return false;
            }
            if (!closingWithShortcut) {
                closingWithShortcut = true;
                onClose();
            }
            return true;
        }
    }

    private static void cycleSave(Minecraft client, int direction) {
        String save = CONFIG.cycleSave(direction);
        if (save != null && walksyConfig != null) {
            walksyConfig.saveAndNotify();
        }
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(save == null
                ? "FilterDrop: No list saves"
                : "FilterDrop: " + save + " (" + CONFIG.saveMode(save) + ")"), true);
        }
    }

    public static void onItemPickedUp(Minecraft client, ItemStack stack, int amount) {
        DROP_CONTROLLER.onItemPickedUp(client.player, stack, amount, HOLD_BYPASS_KEY.isHeld());
    }

    public static void filterInventory(Minecraft client) {
        DROP_CONTROLLER.filterInventory(client);
    }

    public static void dropDuplicates(Minecraft client) {
        DROP_CONTROLLER.dropDuplicates(client);
    }

    public static Config getConfig() {
        return walksyConfig;
    }

    public static void setConfig(Config config) {
        walksyConfig = config;
    }
}
