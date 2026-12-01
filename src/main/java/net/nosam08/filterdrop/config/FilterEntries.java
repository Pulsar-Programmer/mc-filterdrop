package net.nosam08.filterdrop.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import main.walksy.lib.api.config.value.ListEntries;
import main.walksy.lib.api.config.value.ListIcon;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.nosam08.filterdrop.HopliteItems;

/**
 * Provides vanilla/modded items, meaningful item-category tags ({@code #namespace:tag}), and
 * special filter entries for WalksyLib's selection list picker, while still allowing custom entries.
 */
public final class FilterEntries implements ListEntries {
    public static final FilterEntries INSTANCE = new FilterEntries(true);
    public static final FilterEntries WITHOUT_TAGS = new FilterEntries(false);

    private static final Set<String> EXCLUDED_TAG_PATHS = Set.of(
        "beacon_payment_items",
        "bookshelf_books",
        "breaks_decorated_pots",
        "brewing_fuel",
        "cauldron_can_remove_dye",
        "cluster_max_harvestables",
        "compasses",
        "creeper_drop_music_discs",
        "creeper_igniters",
        "dampens_vibrations",
        "duplicates_allays",
        "dyeable",
        "freeze_immune_wearables",
        "furnace_minecart_fuel",
        "gaze_disguise_equipment",
        "ignored_by_piglin_babies",
        "lectern_books",
        "map_invisibility_equipment",
        "non_flammable_wood",
        "panda_eats_from_ground",
        "smelts_to_glass",
        "soul_fire_base_blocks",
        "trim_materials",
        "trimmable_armor",
        "villager_picks_up",
        "villager_plantable_seeds",
        "wither_skeleton_disliked_weapons"
    );

    private final ListEntries items = ListEntries.items();
    private final boolean includeTags;

    private FilterEntries(boolean includeTags) {
        this.includeTags = includeTags;
    }

    @Override
    public List<String> values() {
        List<String> combined = new ArrayList<>();
        combined.add(HopliteItems.Group.LEGENDARIES.entry());
        combined.add(HopliteItems.Group.ITEMS.entry());
        if (includeTags) {
            BuiltInRegistries.ITEM.getTags()
                .filter(named -> named.size() > 0 && isSensibleItemTag(named.key().location()))
                .map(named -> "#" + named.key().location())
                .sorted()
                .forEach(combined::add);
        }
        combined.addAll(items.values());
        return combined;
    }

    private static boolean isSensibleItemTag(Identifier id) {
        String path = id.getPath();
        if (EXCLUDED_TAG_PATHS.contains(path)) {
            return false;
        }
        return !path.startsWith("enchantable/")
            && !path.startsWith("sulfur_cube_")
            && !path.startsWith("piglin_")
            && !path.endsWith("_food")
            && !path.endsWith("_tempt_items");
    }

    @Override
    public String label(String value) {
        HopliteItems.Group group = HopliteItems.Group.fromEntry(value);
        if (group != null) {
            return group == HopliteItems.Group.LEGENDARIES ? "Hoplite Legendaries" : "Hoplite Items";
        }
        if (Objects.equals(value, FilterDropConfig.SERVER_CUSTOM_ENTRY)) {
            return "Server Custom Items (Legacy)";
        }
        if (value != null && value.startsWith("#")) {
            return "Tag: " + value;
        }
        return items.label(value);
    }

    @Override
    public ListIcon icon(String value) {
        HopliteItems.Group group = HopliteItems.Group.fromEntry(value);
        if (group == HopliteItems.Group.ITEMS) {
            return items.icon("minecraft:iron_pickaxe");
        }
        if (group == HopliteItems.Group.LEGENDARIES || Objects.equals(value, FilterDropConfig.SERVER_CUSTOM_ENTRY)) {
            return items.icon("minecraft:nether_star");
        }
        if (value != null && value.startsWith("#")) {
            Identifier id = Identifier.tryParse(value.substring(1).trim());
            if (id != null) {
                TagKey<Item> tagKey = TagKey.create(Registries.ITEM, id);
                for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tagKey)) {
                    Identifier itemId = BuiltInRegistries.ITEM.getKey(holder.value());
                    return items.icon(itemId.toString());
                }
            }
            return null;
        }
        return items.icon(value);
    }

    @Override
    public boolean allowsCustom() {
        return includeTags;
    }
}
