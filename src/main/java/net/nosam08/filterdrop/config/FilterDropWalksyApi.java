package net.nosam08.filterdrop.config;

import main.walksy.lib.api.WalksyLibApi;
import main.walksy.lib.api.config.Config;
import net.nosam08.filterdrop.FilterDropClient;

public class FilterDropWalksyApi implements WalksyLibApi {

    @Override
    public Config define() {
        return new FilterDropConfigDefinition().define();
    }

    @Override
    public Config getConfig() {
        Config config = getOrCreateConfig();
        FilterDropClient.setConfig(config);
        return config;
    }
}
