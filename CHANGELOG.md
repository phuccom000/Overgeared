## Changes

- On forging recipes that list blueprint types, `quality_difficulty` is now a minimum minigame difficulty instead of
  a fixed one. A blueprint above that difficulty sets the minigame difficulty; a lower blueprint, or none, uses the
  recipe's value.
- The drafting table now breaks faster with an axe.
- Iron, copper and steel plates can be crafted back into 9 nuggets.
- Forging a steel ingot now gives 1 steel plate instead of 3, the same as iron and copper plates.

## Fixes

- With Vanilla Backport installed, the copper armor, copper tool and diamond spear crafting recipes that Overgeared
  replaces are now removed outright. They were replaced with extra repair recipes, which made EMI list the crafting
  repair recipe many times for every damageable item.
- The Quark stone tool recipe overrides now load only when Quark is installed. Without Quark they showed up as
  duplicate stone tool recipes in EMI.
