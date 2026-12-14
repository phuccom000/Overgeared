## Changes

- Added Jade support: the harvest tool tooltip now shows the copper pickaxe for blocks that need the copper tier (like
  iron ore) and the steel pickaxe for blocks that need steel (obsidian), instead of the next vanilla pickaxe.
- The default `breakChanceExpert` is now `0.25` (was `0.75`).
- New anvil tier file fields, usable on any tier:
    - `max_uses`: crafts before the anvil breaks (`0` means never; stone defaults to `64`)
    - `fall_block`: the block the anvil turns into after falling (stone defaults to `minecraft:cobblestone`)
- The `max_uses` and `enableAnvilToStone` config options moved into the anvil tier file. Your old values are copied over
  the first time the game starts, on both Forge and Fabric.
- KubeJS: anvil tiers gained `.maxUses(int)` and `.fallBlock(id)`.
- Blasting copper ore, deepslate copper ore or raw copper no longer yields copper ingot but instead the heated variant,
  the same as iron.
- Anvils without a blueprint slot (like the stone anvil) now take their quality from the minigame alone, so they can
  forge up to Perfect quality (they used to give Poor or Well at most).
- Wooden tongs can be used as furnace fuel, burning as long as wooden tools.
- The quality break system no longer applies to items with 1 durability or less; they break as normal.
- New "Quality Attribute Bonuses" server config section, for servers that don't want forging quality to change
  combat stats:
    - `enableQualityAttributes`: turns the armor, damage and attack speed bonuses off entirely
    - `qualityAttributeMultiplier`: scales every bonus (`0` removes them, `1` keeps them as they are)
    - `qualityAttributeBlacklist`: attributes quality never changes, e.g. `minecraft:generic.armor`
  Item tooltips follow the server's settings.

## Fixes

- Items on the quality break blacklist no longer lose a quality level and get stuck at 0 durability when they run out
  of durability.
- With a blueprint slot enabled on the stone anvil, results were always capped at Well quality, whatever the blueprint
  or minigame result.
- The stone anvil's craft count reset when the world was reloaded.
