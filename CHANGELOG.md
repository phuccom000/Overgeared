## Changes

- Quality names now read "Made" instead of "Forged" in every language (e.g. "Perfectly Made", "Well Made").
- Mob equipment (held items and worn armor) now rolls a quality when it drops, following `enableLootQuality` and
  `enableMobDropQuality`.

## Fixes

- Damaged loot and mob drops could show negative durability once their quality lowered max durability. The wear
  is now scaled to the new max durability.
- Repairing two items in the grindstone no longer multiplies their durability bonus again each time, which let
  durability grow without limit.
- NeoForge: fixed a crash when showing the tooltip of an item inside a recipe ingredient with AllTheLeaks installed
  (e.g. in Thaumaturge's Thaumonomicon).
