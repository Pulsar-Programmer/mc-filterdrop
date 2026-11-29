package net.nosam08.filterdrop.config;

import java.util.ArrayList;
import java.util.List;
import main.walksy.lib.api.WalksyLibConfig;
import main.walksy.lib.api.config.Config;
import main.walksy.lib.api.config.PathUtils;
import main.walksy.lib.api.config.option.Category;
import main.walksy.lib.api.config.option.OptionGroup;
import main.walksy.lib.api.config.option.Options;
import net.nosam08.filterdrop.FilterDropClient;

public class FilterDropConfigDefinition implements WalksyLibConfig {

    @Override
    public Config define() {
        final FilterDropConfig def = new FilterDropConfig();
        final FilterDropConfig cfg = FilterDropClient.CONFIG;

        final OptionGroup general = OptionGroup.builder("General")
            .option(Options.ofBoolean("Enable FilterDrop",
                () -> cfg.enabled, def.enabled, v -> cfg.enabled = v)
                .description("Master toggle for automatic item dropping.")
                .build())
            .option(Options.ofBoolean("Only Drop Picked Up Items",
                () -> cfg.onlyDropPickedUp, def.onlyDropPickedUp, v -> cfg.onlyDropPickedUp = v)
                .description("When enabled, only items picked up from the ground are dropped. Existing inventory items, crafted items, and items taken from containers are ignored.")
                .build())
            .option(Options.ofBoolean("Hold Bypass Only New Pickups",
                () -> cfg.bypassOnlyNewPickups, def.bypassOnlyNewPickups, v -> cfg.bypassOnlyNewPickups = v)
                .description("Only affects the Hold to Bypass keybind (not the Toggle keybind). When enabled, holding the bypass key only ignores newly picked up items while already-queued items still drop.")
                .build())
            .option(Options.ofEnum("Filter Mode",
                () -> cfg.filterMode, def.filterMode, v -> cfg.filterMode = v, FilterMode.class)
                .description("BLACKLIST drops items matching the list. WHITELIST (inverted) keeps items matching the list and drops everything else.")
                .build())
            .option(Options.ofNumber("Pickup Drop Delay (s)",
                () -> cfg.pickupDelaySeconds, def.pickupDelaySeconds, v -> cfg.pickupDelaySeconds = v)
                .range(0.0, 30.0, 0.1)
                .description("How long (in seconds) after picking up/detecting an item before it is dropped. 0 = instant.")
                .build())
            .option(Options.ofNumber("Between Drops Delay (s)",
                () -> cfg.dropCooldownSeconds, def.dropCooldownSeconds, v -> cfg.dropCooldownSeconds = v)
                .range(0.0, 10.0, 0.05)
                .description("How long (in seconds) to wait after dropping an item before dropping the next one. 0 = instant.")
                .build())
            .build();

        final OptionGroup duplicatesGroup = OptionGroup.builder("Duplicate Tools")
            .option(Options.ofEnum("Duplicate Tool Handling",
                () -> cfg.duplicateToolMode, def.duplicateToolMode, v -> cfg.duplicateToolMode = v, DuplicateToolMode.class)
                .description("Drops a newly picked up tool you already carry. OFF never does. IDENTICAL drops exact copies (same item, enchantments, name, and custom data, e.g. a second Smelter Pick; durability is ignored). SAME_ITEM drops any second tool of the same item type, e.g. a second iron pickaxe even if enchanted differently. Applies in both filter modes.")
                .build())
            .option(Options.ofBoolean("Include Weapons",
                () -> cfg.duplicateIncludeWeapons, def.duplicateIncludeWeapons, v -> cfg.duplicateIncludeWeapons = v)
                .description("Also treat swords, bows, crossbows, tridents, and maces as tools for duplicate detection. Pickaxes, axes, shovels, hoes, shears, flint and steel, fishing rods, and brushes always count.")
                .build())
            .build();

        final OptionGroup delaysGroup = OptionGroup.builder("Per-Item Delays")
            .option(Options.ofPageList("Per-Item Drop Delays",
                () -> cfg.itemDelayEntries, new ArrayList<>(def.itemDelayEntries), v -> cfg.itemDelayEntries = new ArrayList<>(v))
                .entries(FilterEntries.INSTANCE)
                .noSpaces()
                .options(entry -> List.of(
                    Options.ofNumber("Drop Delay (s)",
                        () -> cfg.itemDelaySeconds.getOrDefault(entry, cfg.pickupDelaySeconds),
                        def.pickupDelaySeconds,
                        v -> cfg.itemDelaySeconds.put(entry, v))
                        .range(0.0, 30.0, 0.1)
                        .description("How long (in seconds) after picking up/detecting this item before it is dropped. Overrides Pickup Drop Delay for this entry. 0 = instant.")
                        .build()
                ))
                .onRemoved(entry -> cfg.itemDelaySeconds.remove(entry))
                .onRenamed((from, to) -> {
                    Double seconds = cfg.itemDelaySeconds.remove(from);
                    if (seconds != null) {
                        cfg.itemDelaySeconds.put(to, seconds);
                    }
                })
                .description("Give specific items or tags their own pickup drop delay. Add an item (e.g. minecraft:cobblestone) or tag (e.g. #minecraft:flowers), then open its page to set the delay. Exact items take priority over tags; anything not listed uses Pickup Drop Delay.")
                .build())
            .build();

        final OptionGroup listGroup = OptionGroup.builder("Filter List")
            .option(Options.ofSelectionList("Filtered Items & Tags",
                () -> cfg.filterList, new ArrayList<>(def.filterList), v -> cfg.filterList = new ArrayList<>(v),
                FilterEntries.INSTANCE)
                .description("Items (e.g. minecraft:dirt), item tags (e.g. #minecraft:flowers), and special entries (filterdrop:hoplite_legendary). Use minecraft:player_head for all player heads.")
                .noSpaces()
                .build())
            .option(Options.ofButton("Prefill Hoplite-Style Items", () -> applyHoplitePreset(cfg))
                .description("Populates the list for your current Filter Mode: junk items to drop in Blacklist mode, or gear, healing, player heads, and legendaries to keep in Whitelist mode.")
                .build())
            .option(Options.ofButton("Clear Filter List", () -> applyPreset(cfg, List.of()))
                .description("Clears all items and tags from the filter list.")
                .build())
            .build();

        final OptionGroup keybindsGroup = OptionGroup.builder("Keybinds")
            .option(Options.ofKeybind("Toggle FilterDrop", FilterDropClient.TOGGLE_KEY)
                .description("Keybind to toggle FilterDrop on or off. Unbound by default.")
                .build())
            .option(Options.ofKeybind("Hold to Bypass FilterDrop", FilterDropClient.HOLD_BYPASS_KEY)
                .description("Hold this key to bypass FilterDrop (Left Shift by default so sneaking bypasses pickups).")
                .build())
            .option(Options.ofKeybind("Open FilterDrop Config", FilterDropClient.OPEN_CONFIG_KEY)
                .description("Keybind to open the FilterDrop config menu. Unbound by default.")
                .build())
            .build();

        return Config.builder()
            .path(PathUtils.ofConfigDir("filterdrop"))
            .category(Category.builder("General").group(general).group(duplicatesGroup).build())
            .category(Category.builder("Filter List").group(listGroup).build())
            .category(Category.builder("Delays").group(delaysGroup).build())
            .category(Category.builder("Keybinds").group(keybindsGroup).build())
            .build();
    }

    private static void applyHoplitePreset(FilterDropConfig cfg) {
        List<String> preset = cfg.filterMode == FilterMode.WHITELIST
            ? FilterDropConfig.HOPLITE_WHITELIST_PRESET
            : FilterDropConfig.HOPLITE_BLACKLIST_PRESET;
        applyPreset(cfg, preset);
    }

    private static void applyPreset(FilterDropConfig cfg, List<String> preset) {
        cfg.filterList.clear();
        cfg.filterList.addAll(preset);
        Config walkConfig = FilterDropClient.getConfig();
        if (walkConfig != null) {
            walkConfig.saveAndNotify();
        }
    }
}
