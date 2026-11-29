package net.nosam08.filterdrop.config;

public enum DuplicateToolMode {
    /** Never drop tools just because they are duplicates. */
    OFF,
    /**
     * Drop a newly picked up tool when you already carry an identical one: same item, enchantments,
     * name, and custom data (e.g. a second Smelter Pick). Durability and anvil cost are ignored.
     */
    IDENTICAL,
    /** Drop a newly picked up tool when you already carry any tool of the same item type. */
    SAME_ITEM
}
