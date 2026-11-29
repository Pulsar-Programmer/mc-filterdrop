package net.nosam08.filterdrop.config;

import java.util.ArrayList;
import java.util.List;
import main.walksy.lib.api.WalksyLibConfig;
import main.walksy.lib.core.config.impl.LocalConfig;
import main.walksy.lib.core.config.local.Category;
import main.walksy.lib.core.config.local.OptionDescription;
import main.walksy.lib.core.config.local.options.BooleanOption;
import main.walksy.lib.core.config.local.options.ButtonOption;
import main.walksy.lib.core.config.local.options.EnumOption;
import main.walksy.lib.core.config.local.options.NumericalOption;
import main.walksy.lib.core.config.local.options.StringListOption;
import main.walksy.lib.core.config.local.options.groups.OptionGroup;
import main.walksy.lib.core.utils.PathUtils;
import net.nosam08.filterdrop.FilterDropClient;

public class FilterDropConfigDefinition implements WalksyLibConfig {

    @Override
    public LocalConfig define() {
        final FilterDropConfig def = new FilterDropConfig();
        final FilterDropConfig cfg = FilterDropClient.CONFIG;

        final OptionGroup general = OptionGroup.createBuilder("General")
            .addOption(BooleanOption.createBuilder("Enable FilterDrop",
                () -> cfg.enabled, def.enabled, v -> cfg.enabled = v)
                .description(OptionDescription.ofOrderedString(
                    () -> "Master toggle for automatic item dropping."))
                .build())
            .addOption(BooleanOption.createBuilder("Only Drop Picked Up Items",
                () -> cfg.onlyDropPickedUp, def.onlyDropPickedUp, v -> cfg.onlyDropPickedUp = v)
                .description(OptionDescription.ofOrderedString(
                    () -> "When enabled, only items picked up from the ground are dropped. Existing inventory items, crafted items, and items taken from containers are ignored."))
                .build())
            .addOption(BooleanOption.createBuilder("Hold Bypass Only New Pickups",
                () -> cfg.bypassOnlyNewPickups, def.bypassOnlyNewPickups, v -> cfg.bypassOnlyNewPickups = v)
                .description(OptionDescription.ofOrderedString(
                    () -> "Only affects the Hold to Bypass keybind (not the Toggle keybind). When enabled, holding the bypass key only ignores newly picked up items while already-queued items still drop."))
                .build())
            .addOption(EnumOption.createBuilder("Filter Mode",
                () -> cfg.filterMode, def.filterMode, v -> cfg.filterMode = v, FilterMode.class)
                .description(OptionDescription.ofOrderedString(
                    () -> "BLACKLIST drops items matching the list. WHITELIST (inverted) keeps items matching the list and drops everything else."))
                .build())
            .addOption(NumericalOption.createBuilder("Pickup Drop Delay (s)",
                () -> cfg.pickupDelaySeconds, def.pickupDelaySeconds, v -> cfg.pickupDelaySeconds = v)
                .values(0.0, 30.0, 0.1)
                .description(OptionDescription.ofOrderedString(
                    () -> "How long (in seconds) after picking up/detecting an item before it is dropped. 0 = instant."))
                .build())
            .addOption(NumericalOption.createBuilder("Between Drops Delay (s)",
                () -> cfg.dropCooldownSeconds, def.dropCooldownSeconds, v -> cfg.dropCooldownSeconds = v)
                .values(0.0, 10.0, 0.05)
                .description(OptionDescription.ofOrderedString(
                    () -> "How long (in seconds) to wait after dropping an item before dropping the next one. 0 = instant."))
                .build())
            .build();

        final OptionGroup listGroup = OptionGroup.createBuilder("Filter List")
            .addOption(StringListOption.createBuilder("Filtered Items & Tags",
                () -> cfg.filterList, new ArrayList<>(def.filterList), v -> cfg.filterList = new ArrayList<>(v))
                .description(OptionDescription.ofOrderedString(
                    () -> "Items (e.g. minecraft:dirt), item tags (e.g. #minecraft:flowers), and special entries (filterdrop:hoplite_legendary). Use minecraft:player_head for all player heads."))
                .build())
            .addOption(ButtonOption.createBuilder("Prefill Hoplite-Style Items", () -> applyHoplitePreset(cfg))
                .description(OptionDescription.ofOrderedString(
                    () -> "Populates the list for your current Filter Mode: junk items to drop in Blacklist mode, or gear, healing, player heads, and legendaries to keep in Whitelist mode."))
                .build())
            .addOption(ButtonOption.createBuilder("Clear Filter List", () -> applyPreset(cfg, List.of()))
                .description(OptionDescription.ofOrderedString(
                    () -> "Clears all items and tags from the filter list."))
                .build())
            .build();

        return LocalConfig.createBuilder("FilterDrop")
            .path(PathUtils.ofConfigDir("filterdrop"))
            .category(Category.createBuilder("General").group(general).build())
            .category(Category.createBuilder("Filter List").group(listGroup).build())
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
        LocalConfig walkConfig = FilterDropClient.getConfig();
        if (walkConfig != null) {
            walkConfig.save();
        }
    }
}
