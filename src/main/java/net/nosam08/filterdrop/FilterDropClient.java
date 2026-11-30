package net.nosam08.filterdrop;

import com.mojang.blaze3d.platform.InputConstants;
import main.walksy.lib.api.config.Config;
import main.walksy.lib.api.config.value.WLKeyMapping;
import main.walksy.lib.core.gui.WalksyLibPanelScreen;
import main.walksy.lib.core.gui.widget.options.types.KeybindOptionWidget;
import main.walksy.lib.core.platform.WLClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.nosam08.filterdrop.config.FilterDropConfig;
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

    public static final WLKeyMapping HOLD_PRIORITY_KEY = WLKeyMapping.create(
        "key.filterdrop.hold_priority",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    public static final WLKeyMapping OPEN_CONFIG_KEY = WLKeyMapping.create(
        "key.filterdrop.open_config",
        InputConstants.UNKNOWN.getValue(),
        "key.category.filterdrop.main"
    );

    private static Config walksyConfig;
    private static final DropController DROP_CONTROLLER = new DropController();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        LOGGER.info("FilterDrop initialized.");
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
        boolean priorityHeld = isPriorityHeld();
        DROP_CONTROLLER.onClientTick(client, priorityHeld, !priorityHeld && HOLD_BYPASS_KEY.isHeld());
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

    private static boolean isPriorityHeld() {
        return CONFIG.priorityEnabled && HOLD_PRIORITY_KEY.isHeld();
    }

    public static void onItemPickedUp(Minecraft client, ItemStack stack, int amount) {
        boolean bypassHeld = !isPriorityHeld() && HOLD_BYPASS_KEY.isHeld();
        DROP_CONTROLLER.onItemPickedUp(client.player, stack, amount, bypassHeld);
    }

    public static void filterInventory(Minecraft client) {
        DROP_CONTROLLER.filterInventory(client);
    }

    public static Config getConfig() {
        return walksyConfig;
    }

    public static void setConfig(Config config) {
        walksyConfig = config;
    }
}
