# WTMI Example Datapacks (Minecraft 1.21.1 / Cobblemon 1.8.4)

Each subdirectory here is a complete, valid Minecraft 1.21.1 datapack (`pack_format: 48`) that you can drop into `<world>/datapacks/` and activate with `/reload`.

## Included Examples

1. **`wtmi_custom_recipe_example/`**
   - Adds a new fixed sandwich recipe (`example_pack:dragon_feast`).
   - Disables the default recipe `#1 Jambon-Beurre` by overriding `data/wtmi/sandwich_recipes/recipe_001_jambon_beurre.json` with `"enabled": false`.
2. **`wtmi_custom_trades_example/`**
   - Disables the default `wtmi:lvl1_ham` trade (`"enabled": false`).
   - Replaces `wtmi:lvl1_yogurt` with a cheaper emerald trade.
   - Adds a new Level 5 trade `example_pack:lvl5_sweet_herba`.
3. **`wtmi_custom_power_settings_example/`**
   - Overrides `data/wtmi/power_settings/default.json` to adjust default meal duration (20 minutes = `24000` ticks), Encounter Power force chances, and Humungo/Teensy size ranges.

## Reload & Override Behavior

- **Fail-closed atomic reload**: On server start and `/reload`, WTMI validates every ingredient, condiment, recipe, power setting, and trade before swapping the active snapshot. If any file has invalid JSON, unknown IDs, or out-of-range values, WTMI logs the exact file path and reason and keeps the previous valid snapshot.
- **Villager trades**: Reloading replaces WTMI's registered `TradeOffers.PROFESSION_TO_LEVELED_TRADE` map cleanly without duplicating trades. Existing villagers keep offers they already unlocked; new villagers and villagers leveling up use the reloaded trade table.
- **Active meals & crafted sandwiches**: Existing sandwich items keep their stored powers; active player meals continue until expiry or replacement. Picnic table previews and new crafts immediately use the reloaded snapshot.
- **Server-authoritative sync**: The server syncs the active snapshot to clients on login and after `/reload`.
