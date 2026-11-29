package net.nosam08.filterdrop;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.nosam08.filterdrop.config.FilterDropConfig;
import net.nosam08.filterdrop.config.FilterMode;

/**
 * Matches {@link ItemStack}s against configured item IDs, {@code #namespace:tag} entries, and
 * special component-based entries such as {@code filterdrop:hoplite_legendary}.
 */
public final class FilterMatcher {
    private List<String> lastEntries = List.of();
    private Set<Identifier> itemIds = Set.of();
    private Set<TagKey<Item>> tagKeys = Set.of();
    private boolean matchHopliteLegendary = false;

    public void updateIfNeeded(List<String> entries) {
        if (entries == null) {
            entries = List.of();
        }
        if (entries.equals(lastEntries)) {
            return;
        }
        Set<Identifier> nextItems = new HashSet<>();
        Set<TagKey<Item>> nextTags = new HashSet<>();
        boolean nextLegendary = false;
        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.equalsIgnoreCase(FilterDropConfig.HOPLITE_LEGENDARY_ENTRY)) {
                nextLegendary = true;
            } else if (trimmed.startsWith("#")) {
                Identifier id = Identifier.tryParse(trimmed.substring(1).trim());
                if (id != null) {
                    nextTags.add(TagKey.create(Registries.ITEM, id));
                }
            } else {
                Identifier id = Identifier.tryParse(trimmed);
                if (id != null) {
                    nextItems.add(id);
                }
            }
        }
        this.lastEntries = List.copyOf(entries);
        this.itemIds = nextItems;
        this.tagKeys = nextTags;
        this.matchHopliteLegendary = nextLegendary;
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (matchHopliteLegendary && isCustomOrLegendaryItem(stack)) {
            return true;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemIds.contains(itemId)) {
            return true;
        }
        for (TagKey<Item> tag : tagKeys) {
            if (stack.typeHolder().is(tag)) {
                return true;
            }
        }
        return false;
    }

    public boolean shouldDrop(ItemStack stack, FilterMode mode) {
        if (stack.isEmpty()) {
            return false;
        }
        boolean matched = matches(stack);
        return mode == FilterMode.WHITELIST ? !matched : matched;
    }

    /**
     * Detects server-custom / Hoplite legendary items via custom data, custom model data, custom
     * item model overrides, lore, or custom attribute modifiers without matching plain player heads.
     */
    private static boolean isCustomOrLegendaryItem(ItemStack stack) {
        if (stack.has(DataComponents.CUSTOM_DATA) || stack.has(DataComponents.CUSTOM_MODEL_DATA)) {
            return true;
        }
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null && !lore.lines().isEmpty()) {
            return true;
        }
        Identifier itemModel = stack.get(DataComponents.ITEM_MODEL);
        Identifier defaultModel = stack.getItem().components().get(DataComponents.ITEM_MODEL);
        if (itemModel != null && !Objects.equals(itemModel, defaultModel)) {
            return true;
        }
        ItemAttributeModifiers attrs = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        ItemAttributeModifiers defaultAttrs = stack.getItem().components().get(DataComponents.ATTRIBUTE_MODIFIERS);
        return attrs != null && !attrs.modifiers().isEmpty() && !Objects.equals(attrs, defaultAttrs);
    }
}
