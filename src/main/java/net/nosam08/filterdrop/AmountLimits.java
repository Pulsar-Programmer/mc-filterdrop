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
 * Resolves a stack to its amount limit rule. Hoplite groups take precedence over base item IDs,
 * which in turn take precedence over tags. Among tags the first listed match wins.
 */
public final class AmountLimits {
    /** A rule's thresholds. {@code minItems} 0 and {@code maxStacks} 0 each mean "no limit". */
    public record Limit(String entry, int minItems, double maxStacks) {
        public boolean isActive() {
            return minItems > 0 || maxStacks > 0;
        }
    }

    private record TagLimit(TagKey<Item> tag, Limit limit) {
    }

    private List<String> lastEntries = List.of();
    private Map<String, Double> lastMins = Map.of();
    private Map<String, Double> lastMaxes = Map.of();
    private Map<HopliteItems.Group, Limit> hopliteLimits = Map.of();
    private Map<Identifier, Limit> itemLimits = Map.of();
    private List<TagLimit> tagLimits = List.of();

    public void updateIfNeeded(List<String> entries, Map<String, Double> mins, Map<String, Double> maxes) {
        entries = entries == null ? List.of() : entries;
        mins = mins == null ? Map.of() : mins;
        maxes = maxes == null ? Map.of() : maxes;
        if (entries.equals(lastEntries) && mins.equals(lastMins) && maxes.equals(lastMaxes)) {
            return;
        }
        Map<HopliteItems.Group, Limit> nextHoplite = new EnumMap<>(HopliteItems.Group.class);
        Map<Identifier, Limit> nextItems = new HashMap<>();
        List<TagLimit> nextTags = new ArrayList<>();
        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            Limit limit = new Limit(raw,
                (int) Math.max(0, Math.round(mins.getOrDefault(raw, 0.0))),
                Math.max(0.0, maxes.getOrDefault(raw, 0.0)));
            if (!limit.isActive()) {
                continue;
            }
            String trimmed = raw.trim();
            HopliteItems.Group group = HopliteItems.Group.fromEntry(trimmed);
            if (group != null) {
                nextHoplite.putIfAbsent(group, limit);
            } else if (trimmed.startsWith("#")) {
                Identifier id = Identifier.tryParse(trimmed.substring(1).trim());
                if (id != null) {
                    nextTags.add(new TagLimit(TagKey.create(Registries.ITEM, id), limit));
                }
            } else {
                Identifier id = Identifier.tryParse(trimmed);
                if (id != null) {
                    nextItems.putIfAbsent(id, limit);
                }
            }
        }
        this.lastEntries = List.copyOf(entries);
        this.lastMins = Map.copyOf(mins);
        this.lastMaxes = Map.copyOf(maxes);
        this.hopliteLimits = nextHoplite;
        this.itemLimits = nextItems;
        this.tagLimits = List.copyOf(nextTags);
    }

    /** Returns the rule covering this stack, or null when it has none. */
    public Limit limitFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (!hopliteLimits.isEmpty()) {
            Limit hoplite = hopliteLimits.get(HopliteItems.groupOf(stack));
            if (hoplite != null) {
                return hoplite;
            }
        }
        Limit exact = itemLimits.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (exact != null) {
            return exact;
        }
        for (TagLimit tagLimit : tagLimits) {
            if (stack.is(tagLimit.tag())) {
                return tagLimit.limit();
            }
        }
        return null;
    }
}
