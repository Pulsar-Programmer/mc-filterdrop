package net.nosam08.filterdrop.config;

public enum FilterMode {
    /** Drops items that match the filter list. */
    BLACKLIST,
    /** Keeps items that match the filter list and drops everything else (inverted whitelist). */
    WHITELIST
}
