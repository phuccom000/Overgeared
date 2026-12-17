## Changes

- Wooden tongs can be used as furnace fuel, burning as long as wooden tools.
- The quality break system no longer applies to items with 1 durability or less; they break as normal.
- New "Quality Attribute Bonuses" server config section, for servers that don't want forging quality to change
  combat stats:
    - `enableQualityAttributes`: turns the armor, damage and attack speed bonuses off entirely
    - `qualityAttributeMultiplier`: scales every bonus (`0` removes them, `1` keeps them as they are)
    - `qualityAttributeBlacklist`: attributes quality never changes, e.g. `minecraft:generic.armor`

  Item tooltips follow the server's settings.
- Vanilla Backport compatibility: with Vanilla Backport installed, spears work like Overgeared's other tools.
    - Stone, copper, iron, golden and steel spear heads: knapped (stone), forged with a spear blueprint, or cast
      (10 material).
    - Spears are crafted from a spear head and a stick instead of ingots.
    - New Steel Spear, between iron and diamond. The diamond spear is now made by upgrading a steel spear at the
      smithing table, like other diamond tools.
    - Vanilla Backport's copper tools and armor can no longer be crafted from copper ingots; Overgeared's own copper
      tools and armor are made as before.

## Fixes

- Blocks that are also weapons or tools (e.g. Farmer's Delight's skillet) no longer reroll their quality every
  time they are placed and broken. Loot no longer changes the quality of items that already have one.
