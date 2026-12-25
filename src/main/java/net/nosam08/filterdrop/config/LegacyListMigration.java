package net.nosam08.filterdrop.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import main.walksy.lib.api.config.Config;
import net.nosam08.filterdrop.FilterDropClient;

/**
 * Converts the pre-1.4 regular and Priority lists into list saves. The regular list becomes Save 1
 * and a configured Priority List becomes Save 2, active when the Priority List was inverted.
 */
final class LegacyListMigration {
    private LegacyListMigration() {
    }

    static void migrate(Config config, FilterDropConfig cfg) {
        JsonObject categories = readCategories(config.path());
        if (categories == null || categories.has("List Saves") || !categories.has("Filter List")) {
            return;
        }

        // WalksyLib requests the config before loading it. Load the other settings now so the save
        // below keeps them instead of writing defaults over them.
        config.load();

        JsonObject general = options(categories, "General", "General");
        JsonObject regular = options(categories, "Filter List", "Filter List");
        JsonObject priority = options(categories, "Priority List", "Priority List");

        String first = FilterDropConfig.DEFAULT_LIST_SAVE;
        cfg.listSaves = new ArrayList<>(List.of(first));
        cfg.listSaveModes.clear();
        cfg.listSaveEntries.clear();
        cfg.listSaveModes.put(first, mode(general, "Filter Mode"));
        cfg.listSaveEntries.put(first, strings(regular, "Filtered Items & Tags"));
        cfg.activeListSave = first;

        boolean priorityEnabled = bool(priority, "Enable Priority List");
        List<String> priorityEntries = strings(priority, "Priority Items & Tags");
        if (priorityEnabled || !priorityEntries.isEmpty()) {
            String second = FilterDropConfig.LIST_SAVE_PREFIX + " 2";
            cfg.listSaves.add(second);
            cfg.listSaveModes.put(second, mode(priority, "Priority Filter Mode"));
            cfg.listSaveEntries.put(second, priorityEntries);
            if (priorityEnabled && bool(priority, "Invert Priority List")) {
                cfg.activeListSave = second;
            }
        }

        config.save();
        FilterDropClient.LOGGER.info("Migrated FilterDrop filter lists to {} list save(s).", cfg.listSaves.size());
    }

    private static JsonObject readCategories(Path path) {
        try {
            if (!Files.exists(path)) {
                return null;
            }
            JsonElement root = JsonParser.parseString(Files.readString(path));
            return root.isJsonObject() ? object(root.getAsJsonObject(), "categories") : null;
        } catch (Exception e) {
            FilterDropClient.LOGGER.warn("Could not read FilterDrop config for list migration", e);
            return null;
        }
    }

    private static JsonObject options(JsonObject categories, String category, String group) {
        JsonObject groups = object(object(categories, category), "groups");
        return object(object(groups, group), "options");
    }

    private static JsonObject object(JsonObject parent, String key) {
        if (parent == null) {
            return null;
        }
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static FilterMode mode(JsonObject options, String key) {
        JsonElement element = options == null ? null : options.get(key);
        if (element != null && element.isJsonPrimitive()) {
            try {
                return FilterMode.valueOf(element.getAsString());
            } catch (IllegalArgumentException ignored) {
                // Fall through to the default mode.
            }
        }
        return FilterMode.BLACKLIST;
    }

    private static boolean bool(JsonObject options, String key) {
        JsonElement element = options == null ? null : options.get(key);
        return element != null && element.isJsonPrimitive() && element.getAsBoolean();
    }

    private static List<String> strings(JsonObject options, String key) {
        List<String> values = new ArrayList<>();
        JsonElement element = options == null ? null : options.get(key);
        if (element != null && element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (JsonElement value : array) {
                if (value.isJsonPrimitive()) {
                    values.add(value.getAsString());
                }
            }
        }
        return values;
    }
}
