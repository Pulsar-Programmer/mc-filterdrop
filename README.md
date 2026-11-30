<img src="https://raw.githubusercontent.com/Pulsar-Programmer/mc-filterdrop/main/src/main/resources/assets/filterdrop/icon.png" width="64" height="64" alt="">

# FilterDrop

A client-side Fabric mod for Minecraft 1.21.11 that automatically drops filtered items and tags from your inventory, with configurable pickup/drop delays, whitelist/blacklist modes, and a Hoplite-style junk preset.

## Features

- **Enable / Disable Toggle** via WalksyLib & Mod Menu
- **Blacklist / Whitelist Mode**: Drop listed items (Blacklist) or keep only listed items and drop everything else (Whitelist / inverted)
- **Items & Tags Support**: Filter individual item IDs (e.g. `minecraft:rotten_flesh`) or item tags (e.g. `#minecraft:flowers`, `#minecraft:saplings`)
- **Hoplite-Style Preset**: One-click prefill button for common Hoplite/UHC clutter items and tags
- **Configurable Delays**:
  - **Pickup Drop Delay (s)**: How long after picking up/detecting an item before it is dropped (default `0.0s` — instant)
  - **Between Drops Delay (s)**: How long after dropping an item before the next item is dropped (default `0.0s` — instant)
  - **Per-Item Drop Delays**: Override the pickup drop delay for specific items or tags (exact items take priority over tags)
- **Duplicate Handling** drops extra copies of tools and optionally weapons. With Only Drop Picked Up Items off, it also checks items already in your inventory.
  - Set any item to `OFF`, `IDENTICAL` (matches item data and ignores durability and anvil cost), or `SAME_ITEM` (matches the base item type).
- **Priority List** has its own blacklist or whitelist and takes over while its assigned key is held. Enable it and bind a key in the Priority List tab. Turn on **Invert Priority List** to use the Priority List by default and switch to the regular list while holding the key.
- **Filter Inventory** queues matching inventory and hotbar stacks using the Inventory Button List and the configured delays. Set the optional shortcut in FilterDrop's **Keybinds** tab to use it from gameplay or the player inventory.
- **Advanced** has optional settings to drop only the newly picked up amount when it joins an existing stack. Automatic drops also work while the player inventory is open.

## Dependencies

- Fabric Loader `>=0.20.1`
- Fabric API `>=0.141.6+1.21.11`
- WalksyLib `>=2.0.7+1.21.11`
- Mod Menu `>=17.0.1` (recommended, for accessing the config screen)
