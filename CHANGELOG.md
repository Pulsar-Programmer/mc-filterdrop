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
