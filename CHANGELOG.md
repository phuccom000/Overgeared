# Overgeared 1.7.0

| Minecraft | Loaders |
|-----------|---------|
| 1.20.1 | Forge, Fabric |
| 1.21.1 | NeoForge, Fabric **(new)** |
| 26.3 | NeoForge, Fabric **(new version)** |

Every Minecraft version is now built from one shared codebase for both loaders. The sections below apply to all versions unless they're marked with a Minecraft version.

## Multiloader
- **1.20.1:** Forge and Fabric are now built from one shared codebase. The Fabric build replaces the separate Fabric port (versions 0.1.x) and has the same features as Forge.
  - Polymorph integration is now available on Fabric: when more than one forging recipe matches, you can pick which one to use.
  - The forging recipe book is now available on Fabric. It's toggled with the existing `enableAnvilRecipeBook` client option.
- **1.21.1:** Overgeared now has a **Fabric** build, built from the same code as NeoForge.
- **26.3:** first release for Minecraft 26.3, with every feature from the 1.21.1 version plus the [26.3 changes](#263-only) below.
- **1.21.1, 26.3:** the config is now a TOML config that works on both loaders and replaces NeoForge's config system.

## Configurable anvil tiers
- Smithing anvil tiers are now set in `config/overgeared-anvil-tiers.json`. Each tier has an id, aliases, an enabled toggle, a blueprint toggle, a hammer tag and a base block tag.
- The default tiers are **stone, iron, tier_a and tier_b**. The stone anvil is now a full tier too.
- Each tier can turn blueprints on or off, which controls the blueprint slot, blueprint recipes and blueprint quality. Blueprints are off for stone by default.
- Disabled tiers can no longer be built from their base blocks.
- Recipes match tiers by id or alias, so `above_a` and `above_b` still work.
- **Renamed blocks:** `smithing_anvil` -> `iron_smithing_anvil` and `stone_anvil` -> `stone_smithing_anvil`. Registry aliases keep the anvils in existing worlds.
- `enableTierA` and `enableTierB` are replaced by the per-tier `enabled` setting. On first run, the new setting copies your old values.
- **Fixed:** all anvil blocks shared one tier value, so one anvil could affect the others.

## KubeJS support (1.20.1, 1.21.1)
- Works on every loader of these versions: Forge and Fabric on 1.20.1, NeoForge and Fabric on 1.21.1.
- Recipe schemas for every Overgeared recipe type, used as `event.recipes.overgeared.<type>(...)`: forging, rock knapping, fletching, alloy smelting (shaped and nether), casting, cast smelting and blasting, cooling, grinding, item-to-tooltype, shapeless crafting, NBT cooking and campfire heating.
- Optional fields are written only when you set them, so the mod's defaults apply otherwise.
- New startup event `OvergearedEvents.anvilTiers` to add, edit or remove anvil tiers from a script.

## ModJS support (26.3, NeoForge)
KubeJS has no 26.3 build, so on 26.3 the same features come through [ModJS](https://www.curseforge.com/minecraft/mc-mods/modjs) instead. Scripts go in `modjs/` rather than `kubejs/`, and the calls are named a little differently:
- Server scripts get an `OvergearedRecipes` global for every Overgeared recipe type. Use `OvergearedRecipes.of(event).forging(...)` in place of KubeJS's `event.recipes.overgeared.forging(...)`. Recipe types are named in camelCase, for example `alloySmelting` and `craftingShapeless`.
- Optional fields are set the same way as with KubeJS (`.tier('iron').hammering(4)`) and are written only when you set them. Setting a field the recipe type doesn't have is a script error.
- ModJS's own `event.remove({type: 'overgeared:forging'})`, `replaceInput` and `replaceOutput` work on Overgeared recipes.
- Anvil tiers are edited with `StartupEvents.overgearedAnvilTiers(event => ...)`, which takes the same `add`, `get` and `remove` calls as the KubeJS event.

## Quality and blueprints
- New config `perfectBlueprintUpgradeToMaster` (default **false**) controls whether a Perfect blueprint can level up to Master. `perfectMaxUse` sets how many uses that takes.
- New config `enableMobDropQuality` (default **true**) controls whether mob drops and mob equipment can roll a quality.
- The arrow in the forging minigame now moves smoothly instead of stepping.

## Balance
- Alloying now makes **2** crude steel instead of 4. This applies to the alloy smelter and the nether alloy smelter.

## Other changes
- Heated items show a **"Cools in Xs"** countdown in the tooltip once they start cooling.
- **26.3:** forging recipes now read `minimum_quality`. The old `minimumQuality` still works for older datapacks.
- **1.21.1, 26.3 (casting):**
  - Added the `dynamic_tool_cast` recipe, so casts can be filled in the crafting grid as on 1.20.1.
  - Clay tool casts now work out their tool type the same way as on 1.20.1.

## Fixes
- JEI "move items" now uses each anvil's real slot layout. It used to put items in the wrong slots on the stone anvil.
- Quality bonuses to attack damage, attack speed, armor and armor toughness now show in item tooltips for every player in multiplayer. Only the host of a world saw them before; the bonuses themselves already applied to everyone.
- **1.20.1:** the stone smithing anvil breaks into cobblestone on landing again.
- **26.3:** JEI shows one tipped arrow entry per arrow type, cycling through the potions. Also fixed the duplicate dragon's breath entry and the shapeless crafting and blueprint cloning displays.

## 26.3 only

### Changes for 26.x content
- **Vanilla copper:** Overgeared's own copper tools, armor and nugget were removed because vanilla now has them.
  - Copper forging makes the vanilla items.
  - Old `overgeared:copper_*` items turn into the vanilla ones in existing worlds.
  - Copper tools can mine iron ore again (stone < copper < iron).
- **Spears:**
  - Spear heads can be knapped (stone) or forged (copper, iron, gold, steel), with spear blueprints, casts and nugget recycling.
  - Spears are crafted from a spear head and a stick.
  - There's a new **Steel Spear**, which upgrades to the diamond spear at the smithing table.
- **Guide book:** players get an Overgeared guide book the first time they join. `/overgeared guide` gives another copy, and `giveGuideBookOnFirstJoin` turns the automatic one off.
- **Loot:** steel and the diamond upgrade template can now be found in trial chamber vaults (higher rates in ominous vaults) and in abandoned camp chests.
- Vanilla's copper blast-furnace recipes are disabled because they conflicted with heated copper.
- Villager trades are now data-driven and can roll quality and blueprints.
- Steel gear takes the same enchantments as on 1.20.1, and steel tools again sit between iron and diamond.

### Not yet supported on 26.3
These are disabled until the mods they depend on support 26.3:
- forging recipe book
- EMI
- KubeJS (use ModJS on NeoForge instead)
- Polymorph
- Accessories
- Sable
- ALI

## Updating from 1.6.x
- Existing `overgeared-common.toml` and `overgeared-client.toml` files keep working. New options are added with their defaults, and `enableTierA` / `enableTierB` are carried into `overgeared-anvil-tiers.json`. Comments in the files are regenerated.
- **26.3:** if you changed `availableToolTypes` or the tool durability list in an older config, your values are kept as they are. Add `spear` to both by hand to get spear blueprints and durability.
