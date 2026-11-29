package net.nosam08.filterdrop.config;

public enum DuplicateToolMode {
    /** Keep items under the duplicate rule. */
    OFF,
    /** Match item type and components, ignoring durability and anvil repair cost. */
    IDENTICAL,
    /** Match only the base item type. */
    SAME_ITEM
}
