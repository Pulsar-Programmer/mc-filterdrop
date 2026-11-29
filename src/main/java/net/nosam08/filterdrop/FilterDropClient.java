package net.nosam08.filterdrop;

import com.mojang.blaze3d.platform.InputConstants;
import main.walksy.lib.api.config.Config;
import main.walksy.lib.api.config.value.WLKeyMapping;
import main.walksy.lib.core.gui.WalksyLibPanelScreen;
import main.walksy.lib.core.platform.WLClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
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
        while (OPEN_CONFIG_KEY.consumeClick()) {
            WLClient.setScreen(new WalksyLibPanelScreen(WLClient.screen(), "FilterDrop").preselect(MOD_ID));
        }
        boolean priorityHeld = isPriorityHeld();
        DROP_CONTROLLER.onClientTick(client, priorityHeld, !priorityHeld && HOLD_BYPASS_KEY.isHeld());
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
