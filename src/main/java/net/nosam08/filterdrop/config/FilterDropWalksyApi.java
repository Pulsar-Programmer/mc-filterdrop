package net.nosam08.filterdrop.config;

import main.walksy.lib.api.WalksyLibApi;
import main.walksy.lib.core.config.impl.LocalConfig;
import net.nosam08.filterdrop.FilterDropClient;

public class FilterDropWalksyApi implements WalksyLibApi {
    private static final FilterDropConfigDefinition DEFINITION = new FilterDropConfigDefinition();

    @Override
    public LocalConfig getConfig() {
        LocalConfig config = DEFINITION.getOrCreateConfig();
        FilterDropClient.setConfig(config);
        return config;
    }
}
