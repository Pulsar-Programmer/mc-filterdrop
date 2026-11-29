package net.nosam08.filterdrop;

import com.mojang.blaze3d.platform.InputConstants;
import main.walksy.lib.core.config.impl.LocalConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.nosam08.filterdrop.config.FilterDropConfig;
import net.nosam08.filterdrop.config.FilterDropWalksyApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FilterDropClient implements ClientModInitializer {
    public static final String MOD_ID = "filterdrop";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final FilterDropConfig CONFIG = new FilterDropConfig();

    private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath(MOD_ID, "main")
    );

    public static final KeyMapping TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
        "key.filterdrop.toggle",
        InputConstants.Type.KEYSYM,
        InputConstants.UNKNOWN.getValue(),
        KEY_CATEGORY
    ));

    public static final KeyMapping HOLD_BYPASS_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
        "key.filterdrop.hold_bypass",
        InputConstants.Type.KEYSYM,
        InputConstants.KEY_LSHIFT,
        KEY_CATEGORY
    ));

    private static LocalConfig walksyConfig;
    private static final DropController DROP_CONTROLLER = new DropController();

    @Override
    public void onInitializeClient() {
        LocalConfig config = new FilterDropWalksyApi().getConfig();
        config.load();
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        LOGGER.info("FilterDrop initialized.");
    }

    private void onClientTick(Minecraft client) {
        while (TOGGLE_KEY.consumeClick()) {
            CONFIG.enabled = !CONFIG.enabled;
            if (walksyConfig != null) {
                walksyConfig.save();
            }
            if (client.player != null) {
                client.player.displayClientMessage(
                    Component.literal("FilterDrop: " + (CONFIG.enabled ? "Enabled" : "Disabled")),
                    true
                );
            }
        }
        DROP_CONTROLLER.onClientTick(client, HOLD_BYPASS_KEY.isDown());
    }

    public static void onItemPickedUp(Item item) {
        DROP_CONTROLLER.onItemPickedUp(item);
    }

    public static LocalConfig getConfig() {
        return walksyConfig;
    }

    public static void setConfig(LocalConfig config) {
        walksyConfig = config;
    }
}
