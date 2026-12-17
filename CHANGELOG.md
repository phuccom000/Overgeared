## Changes

- Wooden tongs can be used as furnace fuel, burning as long as wooden tools.
- The quality break system no longer applies to items with 1 durability or less; they break as normal.
- New "Quality Attribute Bonuses" server config section, for servers that don't want forging quality to change
  combat stats:
    - `enableQualityAttributes`: turns the armor, damage and attack speed bonuses off entirely
    - `qualityAttributeMultiplier`: scales every bonus (`0` removes them, `1` keeps them as they are)
    - `qualityAttributeBlacklist`: attributes quality never changes, e.g. `minecraft:armor`
  Item tooltips follow the server's settings.

## Fixes

- Blocks that are also weapons or tools (e.g. Farmer's Delight's skillet) no longer reroll their quality every
  time they are placed and broken. Loot no longer changes the quality of items that already have one.
