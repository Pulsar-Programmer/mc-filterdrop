1.4.1+1.21.11
- Change the hovered item hotkey to toggle the hovered item in or out of the active list save instead of only adding it.

1.4.0+1.21.11
- Add an optional hotkey to add the hovered item type from an inventory or container to the active whitelist or blacklist.
- Replace the regular and Priority lists with list saves. Add as many saves as you need (Save 1, Save 2, ...), each with its own filter mode and items, and pick the active one in the List Saves tab.
- Add optional Next List Save and Previous List Save keybinds, unbound by default.
- Existing configs move the regular list to Save 1 and the Priority List to Save 2.
- Add per-item Amount Limits. Drop an item while you carry fewer than a minimum count, and drop anything above a maximum number of stacks. Rules accept items, tags, and Hoplite groups, and replace the list save and duplicate rules for their items.
- Add a Drop Duplicates inventory button beside Filter Inventory and an optional Drop Duplicates keybind, unbound by default. It queues duplicate inventory and hotbar stacks under the duplicate rules and keeps offhand, armor, and hotbar copies first.

1.3.0+1.21.11
- Add a Filter Inventory button and an optional keybind that queue matching inventory and hotbar stacks using the selected list. Both honor the pickup delay, per-item overrides, and between-drops cooldown.
- Add an option to use the Priority List by default and switch to the regular list while holding its key.
- Press the config shortcut again to close the FilterDrop config screen.

1.2.0+1.21.11
- Drop pickups while the player inventory is open.
- Add an Advanced section with Hold Bypass Only New Pickups and optional stack protection for filtered pickups and merged duplicates.
- Apply duplicate rules to existing inventory items when Only Drop Picked Up Items is off.
- Add per-item duplicate rules with Off, Identical, and Same Item modes.
- Add a hold-to-use Priority List with its own toggle and blacklist or whitelist mode.

1.1.0+1.21.11
- Duplicate tool handling: automatically drop a newly picked up tool you already carry
  - `IDENTICAL` drops exact copies (same item, enchantments, name, custom data — e.g. a second Smelter Pick; durability ignored)
  - `SAME_ITEM` drops any second tool of the same item type
  - Optional "Include Weapons" toggle for swords, bows, crossbows, tridents, and maces
- Per-item drop delays: give individual items or tags their own pickup drop delay (new "Delays" config tab)

1.0.0+26.3
- Initial release of FilterDrop for Minecraft 26.3 (Fabric)
- WalksyLib configuration screen with Mod Menu integration
- Whitelist / Blacklist mode (invert whitelist)
- Item and tag (`#namespace:tag`) filtering with Hoplite-style preset prefill
- Configurable pickup-to-drop delay and between-drops cooldown (default 0.0s instant)
