<img src="https://raw.githubusercontent.com/Pulsar-Programmer/mc-filterdrop/main/src/main/resources/assets/filterdrop/icon.png" width="64" height="64" alt="">

# FilterDrop

A client-side Fabric mod for Minecraft 1.21.11 that automatically drops filtered items and tags from your inventory, with configurable pickup/drop delays, whitelist/blacklist modes, and a Hoplite-style junk preset.

## Features

- **Enable / Disable Toggle** via WalksyLib & Mod Menu
- **Blacklist / Whitelist Mode** (per list save): Drop listed items (Blacklist) or keep only listed items and drop everything else (Whitelist / inverted)
- **Items & Tags Support**: Filter individual item IDs (e.g. `minecraft:rotten_flesh`) or item tags (e.g. `#minecraft:flowers`, `#minecraft:saplings`)
- **Hoplite-Style Preset**: One-click prefill button for common Hoplite/UHC clutter items and tags
- **Configurable Delays**:
  - **Pickup Drop Delay (s)**: How long after picking up/detecting an item before it is dropped (default `0.0s` — instant)
  - **Between Drops Delay (s)**: How long after dropping an item before the next item is dropped (default `0.0s` — instant)
  - **Per-Item Drop Delays**: Override the pickup drop delay for specific items or tags (exact items take priority over tags)
- **Duplicate Handling** drops extra copies of tools and optionally weapons. With Only Drop Picked Up Items off, it also checks items already in your inventory.
  - Set any item to `OFF`, `IDENTICAL` (matches item data and ignores durability and anvil cost), or `SAME_ITEM` (matches the base item type).
- **List Saves**: Keep as many filter lists as you like (Save 1, Save 2, Save 3, ...), each with its own blacklist or whitelist mode and items. Mark one **Active** in the List Saves tab, or bind **Next List Save** / **Previous List Save** in the Keybinds tab (unbound by default) to switch in game. Existing regular and Priority lists are migrated to Save 1 and Save 2.
- **Amount Limits**: Keep an item only within a range. For example, cobblestone with **Drop If Fewer Than** `30` and **Keep At Most** `2` stacks drops it while you carry under 30, keeps 30 to 128, and drops anything past 2 stacks. Totals count your whole inventory, a stack is the item's own stack size, and `0` turns either side off. Rules accept items, tags, and Hoplite groups, and replace the list save and duplicate rules for their items.
- **Filter Inventory** queues matching inventory and hotbar stacks using the active list save and the configured delays. Set the optional shortcut in FilterDrop's **Keybinds** tab to use it from gameplay or the player inventory.
- **Toggle Hovered Item in Active List** adds or removes the item type under your cursor in an inventory or container in the active whitelist or blacklist. Bind it in FilterDrop's **Keybinds** tab.
- **Drop Duplicates** has its own inventory button beside Filter Inventory and an optional shortcut in the **Keybinds** tab. It queues inventory and hotbar stacks that duplicate an item you carry, using the duplicate rules and configured delays. Offhand, armor, and hotbar copies are kept before storage copies.
- **Advanced** has optional settings to drop only the newly picked up amount when it joins an existing stack. Automatic drops also work while the player inventory is open.

## Dependencies

- Fabric Loader `>=0.20.1`
- Fabric API `>=0.141.6+1.21.11`
- WalksyLib `>=2.0.7+1.21.11`
- Mod Menu `>=17.0.1` (recommended, for accessing the config screen)
