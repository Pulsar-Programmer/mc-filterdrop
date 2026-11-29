<img src="assets/icon.svg" width="64" height="64" alt="">

# FilterDrop

A client-side Fabric mod for Minecraft 26.3 that automatically drops filtered items and tags from your inventory, with configurable pickup/drop delays, whitelist/blacklist modes, and a Hoplite-style junk preset.

## Features

- **Enable / Disable Toggle** via WalksyLib & Mod Menu
- **Blacklist / Whitelist Mode**: Drop listed items (Blacklist) or keep only listed items and drop everything else (Whitelist / inverted)
- **Items & Tags Support**: Filter individual item IDs (e.g. `minecraft:rotten_flesh`) or item tags (e.g. `#minecraft:flowers`, `#minecraft:saplings`)
- **Hoplite-Style Preset**: One-click prefill button for common Hoplite/UHC clutter items and tags
- **Configurable Delays**:
  - **Pickup Drop Delay (s)**: How long after picking up/detecting an item before it is dropped (default `0.0s` — instant)
  - **Between Drops Delay (s)**: How long after dropping an item before the next item is dropped (default `0.0s` — instant)

## Dependencies

- Fabric Loader `>=0.20.1`
- Fabric API `>=0.167.0+26.3`
- WalksyLib `>=2.0.7+1.21.11`
- Mod Menu `>=21.0.1` (recommended, for accessing the config screen)
