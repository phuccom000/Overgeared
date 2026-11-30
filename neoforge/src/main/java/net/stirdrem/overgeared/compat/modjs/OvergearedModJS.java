package net.stirdrem.overgeared.compat.modjs;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.script.ExtraBindings;
import com.itmecasey.modjs.script.ScriptType;
import net.stirdrem.overgeared.AnvilTier;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;

import java.util.List;

/**
 * ModJS integration (NeoForge only; ModJS has no Fabric build). Only reached when {@code modjs} is loaded.
 * <p>
 * Server scripts get the {@code OvergearedRecipes} global ({@link OvergearedRecipesBinding}) to add Overgeared recipes:
 * <pre>
 * // modjs/server_scripts/overgeared.js
 * ServerEvents.recipes(event => {
 *   const og = OvergearedRecipes.of(event)
 *   og.forging('minecraft:iron_sword', [' A ', ' A ', ' B '], {
 *     A: {item: 'overgeared:heated_iron_ingot', requires_heated: true},
 *     B: 'minecraft:stick'
 *   }).tier('iron').hammering(4).blueprint('sword')
 * })
 * </pre>
 * Startup scripts can edit the anvil tiers with {@code StartupEvents.overgearedAnvilTiers} ({@link AnvilTiersEventJS}).
 * It lives in ModJS's own {@code StartupEvents} group because ModJS runs startup scripts in its mod constructor,
 * before Overgeared could add a global of its own:
 * <pre>
 * // modjs/startup_scripts/anvil_tiers.js
 * StartupEvents.overgearedAnvilTiers(event => {
 *   event.add('mythril').aliases('above_c').hammerTag('overgeared:mythril_smithing_hammers')
 *   event.get('tier_a').enabled(true)
 *   event.remove('tier_b')
 * })
 * </pre>
 */
public final class OvergearedModJS {
    public static final String MOD_ID = "modjs";
    static final String ANVIL_TIERS_EVENT = "overgearedAnvilTiers";

    private OvergearedModJS() {
    }

    /** Adds the script globals. Called from the mod constructor, which runs after ModJS's (see neoforge.mods.toml). */
    public static void init() {
        ExtraBindings.register((type, cx, scope) -> {
            if (type == ScriptType.SERVER) {
                ScriptableObject.putProperty(scope, "OvergearedRecipes", Context.javaToJS(new OvergearedRecipesBinding(), scope));
            }
        });
    }

    /** Runs the {@code overgearedAnvilTiers} startup handlers on the tiers read from config. */
    public static void modifyAnvilTiers(List<AnvilTier.Definition> tiers) {
        if (EventGroups.STARTUP.hasHandlers(ANVIL_TIERS_EVENT)) {
            EventGroups.STARTUP.post(ANVIL_TIERS_EVENT, new AnvilTiersEventJS(tiers));
        }
    }
}
