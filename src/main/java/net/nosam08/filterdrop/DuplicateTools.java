package net.nosam08.filterdrop;

import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.nosam08.filterdrop.config.DuplicateToolMode;
import net.nosam08.filterdrop.config.FilterDropConfig;

/**
 * Decides whether an item counts as a "tool" for duplicate detection and whether two stacks are
 * duplicates of each other under a given {@link DuplicateToolMode}.
 */
public final class DuplicateTools {
    private static final Set<TagKey<Item>> TOOL_TAGS = Set.of(
        ItemTags.PICKAXES,
        ItemTags.AXES,
        ItemTags.SHOVELS,
        ItemTags.HOES
    );

    private static final Set<Item> TOOL_ITEMS = Set.of(
        Items.SHEARS,
        Items.FLINT_AND_STEEL,
        Items.FISHING_ROD,
        Items.BRUSH
    );

    private static final Set<TagKey<Item>> WEAPON_TAGS = Set.of(
        ItemTags.SWORDS
    );

    private static final Set<Item> WEAPON_ITEMS = Set.of(
        Items.BOW,
        Items.CROSSBOW,
        Items.TRIDENT,
        Items.MACE
    );

    private DuplicateTools() {
    }

    public static DuplicateToolMode modeFor(ItemStack stack, FilterDropConfig cfg) {
        HopliteItems.Group group = configuredHopliteGroup(stack, cfg);
        if (group != null) {
            return cfg.duplicateItemModes.getOrDefault(group.entry(), DuplicateToolMode.OFF);
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String entry = itemId.toString();
        if (cfg.duplicateItemEntries.contains(entry)) {
            return cfg.duplicateItemModes.getOrDefault(entry, DuplicateToolMode.OFF);
        }
        if (itemId.getNamespace().equals("minecraft") && cfg.duplicateItemEntries.contains(itemId.getPath())) {
            return cfg.duplicateItemModes.getOrDefault(itemId.getPath(), DuplicateToolMode.OFF);
        }
        return isTool(stack, cfg.duplicateIncludeWeapons) ? cfg.duplicateToolMode : DuplicateToolMode.OFF;
    }

    private static boolean isTool(ItemStack stack, boolean includeWeapons) {
        if (stack.isEmpty()) {
            return false;
        }
        if (TOOL_ITEMS.contains(stack.getItem()) || hasAnyTag(stack, TOOL_TAGS)) {
            return true;
        }
        return includeWeapons && (WEAPON_ITEMS.contains(stack.getItem()) || hasAnyTag(stack, WEAPON_TAGS));
    }

    private static HopliteItems.Group configuredHopliteGroup(ItemStack stack, FilterDropConfig cfg) {
        if (!cfg.duplicateItemEntries.contains(HopliteItems.Group.LEGENDARIES.entry())
            && !cfg.duplicateItemEntries.contains(HopliteItems.Group.ITEMS.entry())) {
            return null;
        }
        HopliteItems.Group group = HopliteItems.groupOf(stack);
        return group != null && cfg.duplicateItemEntries.contains(group.entry()) ? group : null;
    }

    public static boolean isDuplicate(ItemStack a, ItemStack b, DuplicateToolMode mode, FilterDropConfig cfg) {
        if (a.isEmpty() || b.isEmpty() || a.getItem() != b.getItem()) {
            return false;
        }
        return switch (mode) {
            case OFF -> false;
            case SAME_ITEM -> configuredHopliteGroup(a, cfg) == null
                || HopliteItems.itemName(a).equals(HopliteItems.itemName(b));
            case IDENTICAL -> ItemStack.isSameItemSameComponents(normalize(a), normalize(b));
        };
    }

    /** Strips wear-related components so a used copy still matches a fresh one. */
    private static ItemStack normalize(ItemStack stack) {
        ItemStack copy = stack.copyWithCount(1);
        copy.remove(DataComponents.DAMAGE);
        copy.remove(DataComponents.REPAIR_COST);
        return copy;
    }

    private static boolean hasAnyTag(ItemStack stack, Set<TagKey<Item>> tags) {
        for (TagKey<Item> tag : tags) {
            if (stack.is(tag)) {
                return true;
            }
        }
        return false;
    }
}
