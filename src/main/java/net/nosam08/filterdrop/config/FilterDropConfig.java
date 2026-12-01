package net.nosam08.filterdrop.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.nosam08.filterdrop.HopliteItems;

public class FilterDropConfig {
    // Retain the original key and its broad matching behavior in saved filter lists.
    public static final String SERVER_CUSTOM_ENTRY = "filterdrop:hoplite_legendary";

    public static final String LIST_SAVE_PREFIX = "Save";

    public static final String DEFAULT_LIST_SAVE = LIST_SAVE_PREFIX + " 1";

    public static final List<String> HOPLITE_BLACKLIST_PRESET = List.of(
        "#minecraft:flowers",
        "#minecraft:saplings",
        "minecraft:wheat_seeds",
        "minecraft:melon_seeds",
        "minecraft:pumpkin_seeds",
        "minecraft:beetroot_seeds",
        "minecraft:rotten_flesh",
        "minecraft:poisonous_potato",
        "minecraft:spider_eye",
        "minecraft:dead_bush",
        "minecraft:kelp",
        "minecraft:seagrass",
        "minecraft:tall_grass",
        "minecraft:short_grass",
        "minecraft:fern",
        "minecraft:dirt",
        "minecraft:gravel",
        "minecraft:sand",
        "minecraft:andesite",
        "minecraft:diorite",
        "minecraft:granite",
        "minecraft:tuff",
        "minecraft:cobbled_deepslate"
    );

    public static final List<String> HOPLITE_WHITELIST_PRESET = List.of(
        HopliteItems.Group.LEGENDARIES.entry(),
        HopliteItems.Group.ITEMS.entry(),
        "minecraft:player_head",
        "#minecraft:swords",
        "#minecraft:axes",
        "#minecraft:pickaxes",
        "#minecraft:shovels",
        "#minecraft:head_armor",
        "#minecraft:chest_armor",
        "#minecraft:leg_armor",
        "#minecraft:foot_armor",
        "#minecraft:arrows",
        "minecraft:bow",
        "minecraft:crossbow",
        "minecraft:trident",
        "minecraft:mace",
        "minecraft:shield",
        "minecraft:totem_of_undying",
        "minecraft:golden_apple",
        "minecraft:enchanted_golden_apple",
        "minecraft:ender_pearl",
        "minecraft:wind_charge",
        "minecraft:water_bucket",
        "minecraft:lava_bucket",
        "minecraft:cobweb",
        "minecraft:obsidian",
        "minecraft:crafting_table",
        "minecraft:anvil",
        "minecraft:enchanting_table",
        "minecraft:experience_bottle",
        "minecraft:diamond",
        "minecraft:iron_ingot",
        "minecraft:gold_ingot",
        "minecraft:netherite_ingot",
        "minecraft:emerald",
        "minecraft:coal",
        "minecraft:cooked_beef",
        "minecraft:golden_carrot",
        "minecraft:bread",
        "minecraft:potion",
        "minecraft:splash_potion",
        "minecraft:lingering_potion",
        "minecraft:elytra",
        "minecraft:firework_rocket"
    );

    /** Master toggle for FilterDrop. */
    public boolean enabled = true;

    public boolean showInventoryButton = true;

    public boolean showDuplicatesButton = true;

    /** When true, only items picked up from the ground are dropped. */
    public boolean onlyDropPickedUp = true;

    /** When true, holding the Hold-to-Bypass key only ignores newly picked up items. */
    public boolean bypassOnlyNewPickups = false;

    public boolean preserveExistingStack = false;

    public boolean dropMergedDuplicates = false;

    /** Names of the saved filter lists, in cycling order. */
    public List<String> listSaves = new ArrayList<>(List.of(DEFAULT_LIST_SAVE));

    /** The list save used for automatic drops, the inventory button, and the Filter Inventory key. */
    public String activeListSave = DEFAULT_LIST_SAVE;

    /** Per-save filter mode: BLACKLIST drops listed items, WHITELIST keeps listed items and drops others. */
    public Map<String, FilterMode> listSaveModes = new HashMap<>();

    /** Per-save item IDs (e.g. minecraft:dirt), item tags (e.g. #minecraft:flowers), and special entries. */
    public Map<String, List<String>> listSaveEntries = new HashMap<>();

    /** Delay in seconds after an item is detected/picked up before it is dropped (0 = instant). */
    public double pickupDelaySeconds = 0.0;

    /** Delay in seconds after dropping an item before the next item can be dropped (0 = instant). */
    public double dropCooldownSeconds = 0.0;

    /** Default duplicate handling for tools and optionally weapons. */
    public DuplicateToolMode duplicateToolMode = DuplicateToolMode.OFF;

    /** When true, swords, bows, crossbows, tridents, and maces also count for duplicate detection. */
    public boolean duplicateIncludeWeapons = false;

    public List<String> duplicateItemEntries = new ArrayList<>();

    public Map<String, DuplicateToolMode> duplicateItemModes = new HashMap<>();

    /** Items, tags, and special groups that override {@link #pickupDelaySeconds}. */
    public List<String> itemDelayEntries = new ArrayList<>();

    /** Per-entry pickup drop delay in seconds, keyed by the entry in {@link #itemDelayEntries}. */
    public Map<String, Double> itemDelaySeconds = new HashMap<>();

    /** Items, tags, and Hoplite groups with amount limits. Rules replace the filter list for matching items. */
    public List<String> amountLimitEntries = new ArrayList<>();

    /** Per-entry minimum: when fewer items than this are carried, drop them (0 = off). */
    public Map<String, Double> amountLimitMinimums = new HashMap<>();

    /** Per-entry maximum in stacks: carried items above this are dropped (0 = no limit). */
    public Map<String, Double> amountLimitMaximums = new HashMap<>();

    /** Returns the active list save, falling back to the first save, or null when none exist. */
    public String activeSave() {
        if (listSaves.contains(activeListSave)) {
            return activeListSave;
        }
        return listSaves.isEmpty() ? null : listSaves.get(0);
    }

    public FilterMode saveMode(String save) {
        return save == null ? FilterMode.BLACKLIST : listSaveModes.getOrDefault(save, FilterMode.BLACKLIST);
    }

    public List<String> saveEntries(String save) {
        return save == null ? new ArrayList<>() : listSaveEntries.computeIfAbsent(save, k -> new ArrayList<>());
    }

    /** Moves the active save forward or backward through {@link #listSaves}, wrapping around. */
    public String cycleSave(int direction) {
        if (listSaves.isEmpty()) {
            return null;
        }
        int size = listSaves.size();
        int index = Math.max(0, listSaves.indexOf(activeSave()));
        activeListSave = listSaves.get(Math.floorMod(index + direction, size));
        return activeListSave;
    }
}
