package net.nosam08.filterdrop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Resolves the pickup-to-drop delay for a stack from the per-item / per-tag overrides, falling back
 * to the global delay. Exact item IDs win over tags; among tags the first listed match wins.
 */
public final class ItemDelays {
    private record TagDelay(TagKey<Item> tag, double seconds) {
    }

    private List<String> lastEntries = List.of();
    private Map<String, Double> lastDelays = Map.of();
    private Map<Identifier, Double> itemDelays = Map.of();
    private List<TagDelay> tagDelays = List.of();

    public void updateIfNeeded(List<String> entries, Map<String, Double> delays) {
        if (entries == null) {
            entries = List.of();
        }
        if (delays == null) {
            delays = Map.of();
        }
        if (entries.equals(lastEntries) && delays.equals(lastDelays)) {
            return;
        }
        Map<Identifier, Double> nextItems = new HashMap<>();
        List<TagDelay> nextTags = new ArrayList<>();
        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            Double seconds = delays.get(raw);
            if (seconds == null) {
                continue;
            }
            String trimmed = raw.trim();
            if (trimmed.startsWith("#")) {
                Identifier id = Identifier.tryParse(trimmed.substring(1).trim());
                if (id != null) {
                    nextTags.add(new TagDelay(TagKey.create(Registries.ITEM, id), seconds));
                }
            } else {
                Identifier id = Identifier.tryParse(trimmed);
                if (id != null) {
                    nextItems.putIfAbsent(id, seconds);
                }
            }
        }
        this.lastEntries = List.copyOf(entries);
        this.lastDelays = Map.copyOf(delays);
        this.itemDelays = nextItems;
        this.tagDelays = List.copyOf(nextTags);
    }

    public double delaySeconds(ItemStack stack, double fallback) {
        Double exact = itemDelays.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (exact != null) {
            return exact;
        }
        for (TagDelay tagDelay : tagDelays) {
            if (stack.is(tagDelay.tag())) {
                return tagDelay.seconds();
            }
        }
        return fallback;
    }
}
