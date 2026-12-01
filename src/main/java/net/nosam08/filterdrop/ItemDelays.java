package net.nosam08.filterdrop;

import java.util.ArrayList;
import java.util.EnumMap;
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
 * Resolves a stack's pickup-to-drop delay. Hoplite groups take precedence over base item IDs,
 * which in turn take precedence over tags. Among tags the first listed match wins.
 */
public final class ItemDelays {
    private record TagDelay(TagKey<Item> tag, double seconds) {
    }

    private List<String> lastEntries = List.of();
    private Map<String, Double> lastDelays = Map.of();
    private Map<HopliteItems.Group, Double> hopliteDelays = Map.of();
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
        Map<HopliteItems.Group, Double> nextHopliteDelays = new EnumMap<>(HopliteItems.Group.class);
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
            HopliteItems.Group group = HopliteItems.Group.fromEntry(trimmed);
            if (group != null) {
                nextHopliteDelays.putIfAbsent(group, seconds);
            } else if (trimmed.startsWith("#")) {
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
        this.hopliteDelays = nextHopliteDelays;
        this.itemDelays = nextItems;
        this.tagDelays = List.copyOf(nextTags);
    }

    public double delaySeconds(ItemStack stack, double fallback) {
        if (!hopliteDelays.isEmpty()) {
            Double hopliteDelay = hopliteDelays.get(HopliteItems.groupOf(stack));
            if (hopliteDelay != null) {
                return hopliteDelay;
            }
        }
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
