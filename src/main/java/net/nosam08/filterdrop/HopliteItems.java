package net.nosam08.filterdrop;

import java.util.Locale;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class HopliteItems {
    public enum Group {
        LEGENDARIES("filterdrop:hoplite_legendaries"),
        ITEMS("filterdrop:hoplite_items");

        private final String entry;

        Group(String entry) {
            this.entry = entry;
        }

        public String entry() {
            return entry;
        }

        public static Group fromEntry(String entry) {
            for (Group group : values()) {
                if (group.entry.equalsIgnoreCase(entry)) {
                    return group;
                }
            }
            return null;
        }
    }

    // Hoplite's Battle Royale recipes and patch notes provide the names for these crafts.
    private static final Set<String> LEGENDARIES = Set.of(
        "aiglos", "armadillo detonator", "artemis bow", "beehive blaster", "ceramic greataxe",
        "chrono sword", "cloud sword", "corrupted crossbow", "creaking staff", "crimson chainsword",
        "dragon katana", "dragonflame catalyst", "eagle eye bow", "elder eye of possession",
        "emerald blade", "emerald sword", "enderbow", "excalibur", "freezing chakram",
        "golem hammer", "grimoire", "gruntilda", "guardian cannon", "harpoon launcher",
        "headhunter's chestpiece", "hellfire halberd", "jim the sorcerer", "kim the transmuter",
        "lich staff", "magma cannon", "magma club", "midas sword", "mjolnir", "poseidon's trident",
        "pufferfish cannon", "reaper scythe", "reinforced elytra", "ribbit reel", "sakura tessen",
        "sceptre of arachne", "sculkweaver's lantern", "shadow blade", "shrink ray",
        "sonic crossbow", "soul gauntlet", "super magma cannon", "tim the enchanter",
        "vampire sabre", "void staff", "war pick"
    );

    private static final Set<String> ITEMS = Set.of(
        "ares blessing", "ares' blessing", "barbed rod", "explosive pickaxe", "fountain of fate",
        "golden head", "light anvil", "light apple", "light netherite sword", "lucky rod",
        "lumberjack's axe", "nether reactor core", "revival star", "shortbow", "shortsword",
        "smelter pick", "smelter pickaxe", "smelter's pickaxe", "super smelter's pickaxe",
        "tracker pack", "trader's compass"
    );

    private HopliteItems() {
    }

    public static Group groupOf(ItemStack stack) {
        return groupOfName(itemName(stack));
    }

    static String itemName(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        String name = normalize(stack.get(DataComponents.ITEM_NAME));
        if (groupOfName(name) != null) {
            return name;
        }
        // An anvil can set CUSTOM_NAME on a plain item. Require other custom item data for this fallback.
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        return customName != null && FilterMatcher.isServerCustomItem(stack) ? normalize(customName) : "";
    }

    private static Group groupOfName(String name) {
        if (LEGENDARIES.contains(name)) {
            return Group.LEGENDARIES;
        }
        return ITEMS.contains(name) ? Group.ITEMS : null;
    }

    private static String normalize(Component name) {
        return name == null ? "" : name.getString().strip().toLowerCase(Locale.ROOT)
            .replace('’', '\'').replace('ö', 'o');
    }
}
