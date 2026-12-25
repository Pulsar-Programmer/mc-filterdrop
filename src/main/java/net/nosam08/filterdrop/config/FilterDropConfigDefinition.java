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

        final OptionGroup inventoryButton = OptionGroup.builder("Inventory Button")
            .option(Options.ofBoolean("Show Inventory Button",
                () -> cfg.showInventoryButton, def.showInventoryButton, v -> cfg.showInventoryButton = v)
                .description("Show the Filter Inventory button in the player inventory.")
                .build())
            .option(Options.ofBoolean("Show Drop Duplicates Button",
                () -> cfg.showDuplicatesButton, def.showDuplicatesButton, v -> cfg.showDuplicatesButton = v)
                .description("Show the Drop Duplicates button next to the Filter Inventory button.")
                .build())
            .build();

        final OptionGroup advanced = OptionGroup.builder("Advanced")
            .option(Options.ofBoolean("Hold Bypass Only New Pickups",
                () -> cfg.bypassOnlyNewPickups, def.bypassOnlyNewPickups, v -> cfg.bypassOnlyNewPickups = v)
                .description("Only affects the Hold to Bypass keybind (not the Toggle keybind). When enabled, holding the bypass key only ignores newly picked up items while already-queued items still drop.")
                .build())
            .option(Options.ofBoolean("Only Drop the Picked-Up Amount",
                () -> cfg.preserveExistingStack, def.preserveExistingStack, v -> cfg.preserveExistingStack = v)
                .description("When a filtered pickup joins an existing stack, drop just the newly picked up amount.")
                .build())
            .option(Options.ofBoolean("Drop Duplicates That Join a Stack",
                () -> cfg.dropMergedDuplicates, def.dropMergedDuplicates, v -> cfg.dropMergedDuplicates = v)
                .description("Apply duplicate rules when a pickup joins a stack you already carry. Drop only the newly picked up amount.")
                .build())
            .build();

        final OptionGroup duplicatesGroup = OptionGroup.builder("Duplicate Tools")
            .option(Options.ofEnum("Duplicate Tool Handling",
                () -> cfg.duplicateToolMode, def.duplicateToolMode, v -> cfg.duplicateToolMode = v, DuplicateToolMode.class)
                .description("Sets the default duplicate rule for tools and included weapons. IDENTICAL compares enchantments, name, and custom data while ignoring durability and anvil cost. SAME_ITEM compares item type alone. Existing duplicates are eligible when Only Drop Picked Up Items is off.")
                .build())
            .option(Options.ofBoolean("Include Weapons",
                () -> cfg.duplicateIncludeWeapons, def.duplicateIncludeWeapons, v -> cfg.duplicateIncludeWeapons = v)
                .description("Apply the default duplicate tool rule to swords, bows, crossbows, tridents, and maces too. Per-item duplicate rules override this setting.")
                .build())
            .option(Options.ofPageList("Per-Item Duplicate Rules",
                () -> cfg.duplicateItemEntries, new ArrayList<>(def.duplicateItemEntries),
                v -> cfg.duplicateItemEntries = new ArrayList<>(v))
                .entries(FilterEntries.WITHOUT_TAGS)
                .noSpaces()
                .options(entry -> List.of(
                    Options.ofEnum("Duplicate Handling",
                        () -> cfg.duplicateItemModes.getOrDefault(entry, DuplicateToolMode.OFF),
                        DuplicateToolMode.OFF, v -> cfg.duplicateItemModes.put(entry, v), DuplicateToolMode.class)
                        .description("OFF keeps duplicates under this rule. IDENTICAL compares item data. SAME_ITEM compares the base item type, plus the craft name for Hoplite group rules.")
                        .build()
                ))
                .onRemoved(entry -> cfg.duplicateItemModes.remove(entry))
                .onRenamed((from, to) -> {
                    DuplicateToolMode mode = cfg.duplicateItemModes.remove(from);
                    if (mode != null) {
                        cfg.duplicateItemModes.put(to, mode);
                    }
                })
                .description("Set a duplicate rule for an item or Hoplite group. Hoplite group rules take priority over base item rules.")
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
                .description("Set a pickup drop delay for an item, tag, or Hoplite group. Hoplite groups take priority over base items, then tags. Other items use Pickup Drop Delay.")
                .build())
            .build();

        final OptionGroup limitsGroup = OptionGroup.builder("Amount Limits")
            .option(Options.ofPageList("Per-Item Amount Limits",
                () -> cfg.amountLimitEntries, new ArrayList<>(def.amountLimitEntries),
                v -> cfg.amountLimitEntries = new ArrayList<>(v))
                .entries(FilterEntries.INSTANCE)
                .noSpaces()
                .options(entry -> List.of(
                    Options.ofNumber("Drop If Fewer Than (items)",
                        () -> cfg.amountLimitMinimums.getOrDefault(entry, 0.0), 0.0,
                        v -> cfg.amountLimitMinimums.put(entry, v))
                        .range(0.0, 256.0, 1.0)
                        .description("If you carry fewer than this many in total, they are dropped. Once you carry at least this many, they are kept. 0 = off. Use Pickup Drop Delay so a few quick pickups can add up before the check drops them.")
                        .build(),
                    Options.ofNumber("Keep At Most (stacks)",
                        () -> cfg.amountLimitMaximums.getOrDefault(entry, 0.0), 0.0,
                        v -> cfg.amountLimitMaximums.put(entry, v))
                        .range(0.0, 36.0, 0.5)
                        .description("Items beyond this many stacks are dropped, newly picked up items and storage slots first. A stack is the item's own stack size (64, or 16 for ender pearls). 0 = no limit.")
                        .build()
                ))
                .onRemoved(entry -> {
                    cfg.amountLimitMinimums.remove(entry);
                    cfg.amountLimitMaximums.remove(entry);
                })
                .onRenamed((from, to) -> {
                    Double min = cfg.amountLimitMinimums.remove(from);
                    if (min != null) {
                        cfg.amountLimitMinimums.put(to, min);
                    }
                    Double max = cfg.amountLimitMaximums.remove(from);
                    if (max != null) {
                        cfg.amountLimitMaximums.put(to, max);
                    }
                })
                .description("Keep an item only within an amount range, e.g. drop cobblestone below 30 and keep at most 2 stacks. Totals count the whole inventory. A rule replaces the list save and duplicate rules for its items. Hoplite groups take priority over items, then tags. Only Drop Picked Up Items still applies.")
                .build())
            .build();

        final OptionGroup listGroup = OptionGroup.builder("List Saves")
            .option(Options.ofString("Active Save",
                () -> cfg.activeListSave, def.activeListSave, v -> cfg.activeListSave = v)
                .visibility(() -> false)
                .build())
            .option(Options.ofPageList("Saves",
                () -> cfg.listSaves, new ArrayList<>(def.listSaves), v -> cfg.listSaves = new ArrayList<>(v))
                .newEntryName(FilterDropConfig.LIST_SAVE_PREFIX)
                .options(save -> List.of(
                    Options.ofBoolean("Active",
                        () -> save.equals(cfg.activeSave()), false, v -> {
                            if (v) {
                                cfg.activeListSave = save;
                            }
                        })
                        .description("Use this save for automatic drops, the inventory button, and the Filter Inventory key. Turn on another save to switch, or use the Next and Previous List Save keybinds.")
                        .build(),
                    Options.ofEnum("Filter Mode",
                        () -> cfg.saveMode(save), FilterMode.BLACKLIST,
                        v -> cfg.listSaveModes.put(save, v), FilterMode.class)
                        .description("BLACKLIST drops items matching the list. WHITELIST (inverted) keeps items matching the list and drops everything else.")
                        .build(),
                    Options.ofSelectionList("Filtered Items & Tags",
                        () -> cfg.saveEntries(save), new ArrayList<>(),
                        v -> cfg.listSaveEntries.put(save, new ArrayList<>(v)), FilterEntries.INSTANCE)
                        .description("Choose items, tags, Hoplite Legendaries, or Hoplite Items. Use minecraft:player_head for all player heads.")
                        .noSpaces()
                        .build(),
                    Options.ofButton("Prefill Hoplite-Style Items", () -> applyHoplitePreset(cfg, save))
                        .description("Fills this save for its Filter Mode: junk items to drop in Blacklist mode, or gear, healing, player heads, and both Hoplite groups to keep in Whitelist mode.")
                        .build(),
                    Options.ofButton("Clear Filter List", () -> applyPreset(cfg, save, List.of()))
                        .description("Clears all items and tags from this save.")
                        .build()
                ))
                .onRemoved(save -> {
                    cfg.listSaveModes.remove(save);
                    cfg.listSaveEntries.remove(save);
                })
                .onRenamed((from, to) -> {
                    FilterMode mode = cfg.listSaveModes.remove(from);
                    if (mode != null) {
                        cfg.listSaveModes.put(to, mode);
                    }
                    List<String> entries = cfg.listSaveEntries.remove(from);
                    if (entries != null) {
                        cfg.listSaveEntries.put(to, entries);
                    }
                    if (from.equals(cfg.activeListSave)) {
                        cfg.activeListSave = to;
                    }
                })
                .description("Each save has its own filter mode and item list. Add saves (Save 1, Save 2, ...), open one to edit it, and mark one Active. Bind Next List Save or Previous List Save in the Keybinds tab to switch saves in game.")
                .build())
            .build();

        final OptionGroup keybindsGroup = OptionGroup.builder("Keybinds")
            .option(Options.ofKeybind("Toggle Hovered Item in Active List", FilterDropClient.ADD_HOVERED_ITEM_KEY)
                .description("Add or remove the item under the cursor in an inventory or container in the active list save. Unbound by default.")
                .build())
            .option(Options.ofKeybind("Filter Inventory", FilterDropClient.FILTER_INVENTORY_KEY)
                .description("Queue matching inventory and hotbar stacks using the active list save and configured delays. Unbound by default.")
                .build())
            .option(Options.ofKeybind("Drop Duplicates", FilterDropClient.DROP_DUPLICATES_KEY)
                .description("Queue inventory and hotbar stacks that duplicate an item you carry, using the duplicate rules and configured delays. Offhand, armor, and hotbar copies are kept first. Unbound by default.")
                .build())
            .option(Options.ofKeybind("Next List Save", FilterDropClient.NEXT_SAVE_KEY)
                .description("Switch to the next list save. Unbound by default.")
                .build())
            .option(Options.ofKeybind("Previous List Save", FilterDropClient.PREVIOUS_SAVE_KEY)
                .description("Switch to the previous list save. Unbound by default.")
                .build())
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
            .category(Category.builder("General").group(general).group(inventoryButton).group(duplicatesGroup).build())
            .category(Category.builder("List Saves").group(listGroup).build())
            .category(Category.builder("Advanced").group(advanced).build())
            .category(Category.builder("Delays").group(delaysGroup).build())
            .category(Category.builder("Amount Limits").group(limitsGroup).build())
            .category(Category.builder("Keybinds").group(keybindsGroup).build())
            .build();
    }

    private static void applyHoplitePreset(FilterDropConfig cfg, String save) {
        List<String> preset = cfg.saveMode(save) == FilterMode.WHITELIST
            ? FilterDropConfig.HOPLITE_WHITELIST_PRESET
            : FilterDropConfig.HOPLITE_BLACKLIST_PRESET;
        applyPreset(cfg, save, preset);
    }

    private static void applyPreset(FilterDropConfig cfg, String save, List<String> preset) {
        cfg.listSaveEntries.put(save, new ArrayList<>(preset));
        Config walkConfig = FilterDropClient.getConfig();
        if (walkConfig != null) {
            walkConfig.saveAndNotify();
        }
    }
}
