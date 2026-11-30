package net.stirdrem.overgeared.compat.modjs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.itmecasey.modjs.json.JsonUtil;
import com.itmecasey.modjs.recipe.RecipeJson;
import com.itmecasey.modjs.recipe.RecipesEventJS;
import net.stirdrem.overgeared.OvergearedMod;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeArray;
import org.mozilla.javascript.Scriptable;

import java.util.List;
import java.util.Set;

/**
 * The {@code OvergearedRecipes} global in server scripts. {@code OvergearedRecipes.of(event)} adds Overgeared recipes
 * to a {@code ServerEvents.recipes} event. Each method takes the recipe's required fields; the optional ones are set
 * on the returned {@link OvergearedRecipeJS} with camelCase methods ({@code .requiresBlueprint(true)}) and are only
 * written when set, so the mod's defaults apply. ModJS's own {@code event.remove({type: 'overgeared:forging'})} and
 * {@code replaceInput}/{@code replaceOutput} work on Overgeared recipes as on any other.
 * <pre>
 * ServerEvents.recipes(event => {
 *   const og = OvergearedRecipes.of(event)
 *   og.forging('minecraft:iron_sword', [' A ', ' A ', ' B '], {
 *     A: {item: 'overgeared:heated_iron_ingot', requires_heated: true},
 *     B: 'minecraft:stick'
 *   }).tier('iron').hammering(4).blueprint('sword')
 *   og.alloySmelting('2x overgeared:crude_steel', ['minecraft:iron_ingot', 'minecraft:coal'])
 *   og.casting('overgeared:copper_axe_head', {copper: 27}, 'axe').needPolishing(true)
 *   og.craftingShapeless('minecraft:flint', [{item: 'overgeared:smithing_hammer', remainder: true, durability_decrease: 1}, 'minecraft:gravel'])
 * })
 * </pre>
 * Method names are the recipe type ids in camelCase ({@code overgeared:alloy_smelting} is {@code alloySmelting}).
 */
public final class OvergearedRecipesBinding {
    public Recipes of(RecipesEventJS event) {
        return new Recipes(event);
    }

    public static final class Recipes {
        private static final Set<String> COOKING = Set.of("experience", "cookingtime", "category", "group");
        private static final Set<String> CASTING = Set.of("experience", "cookingtime", "category", "group", "need_polishing");
        private static final Set<String> FORGING = Set.of("tier", "hammering", "blueprint", "requires_blueprint",
                "has_quality", "needs_minigame", "has_polishing", "need_quenching", "show_notification",
                "minimum_quality", "quality_difficulty", "result_failed", "category");
        private static final Set<String> FLETCHING = Set.of("tip", "shaft", "feather", "potion",
                "result_tipped", "result_lingering", "tipped_tag", "lingering_tag");

        private final RecipesEventJS event;

        Recipes(RecipesEventJS event) {
            this.event = event;
        }

        private OvergearedRecipeJS add(String type, JsonObject json, Set<String> optional) {
            json.addProperty("type", OvergearedMod.MOD_ID + ":" + type);
            // ModJS keeps this JsonObject and writes it when the event ends, so the builder can still change it.
            return new OvergearedRecipeJS(type, json, event.custom(json), optional);
        }

        /** {@code overgeared:forging}. Key values may set {@code requires_heated} and {@code transfer_nbt}. */
        public OvergearedRecipeJS forging(Object result, Object pattern, Object key) {
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            json.add("pattern", pattern(pattern));
            json.add("key", key(key, Recipes::forgingIngredient));
            return add("forging", json, FORGING);
        }

        /** {@code overgeared:rock_knapping}. Pattern rows use {@code x} for the chipped-away spots. */
        public OvergearedRecipeJS rockKnapping(Object result, Object ingredient, Object pattern) {
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            json.add("ingredient", ingredient(ingredient));
            json.add("pattern", pattern(pattern));
            return add("rock_knapping", json, Set.of("mirrored"));
        }

        /** {@code overgeared:fletching}. Set the materials with {@code .tip()}, {@code .shaft()}, {@code .feather()}, {@code .potion()}. */
        public OvergearedRecipeJS fletching(Object result) {
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            return add("fletching", json, FLETCHING);
        }

        /** {@code overgeared:alloy_smelting}, up to 4 ingredients. */
        public OvergearedRecipeJS alloySmelting(Object result, Object ingredients) {
            JsonObject json = alloy(result, ingredients, 4);
            // The alloy smelting codec requires "group".
            json.addProperty("group", "");
            return add("alloy_smelting", json, COOKING);
        }

        /** {@code overgeared:nether_alloy_smelting}, up to 9 ingredients. */
        public OvergearedRecipeJS netherAlloySmelting(Object result, Object ingredients) {
            return add("nether_alloy_smelting", alloy(result, ingredients, 9), COOKING);
        }

        /** {@code overgeared:shaped_alloy_smelting} (2x2). */
        public OvergearedRecipeJS shapedAlloySmelting(Object result, Object pattern, Object key) {
            return add("shaped_alloy_smelting", shaped(result, pattern, key), COOKING);
        }

        /** {@code overgeared:shaped_nether_alloy_smelting} (3x3). */
        public OvergearedRecipeJS shapedNetherAlloySmelting(Object result, Object pattern, Object key) {
            return add("shaped_nether_alloy_smelting", shaped(result, pattern, key), COOKING);
        }

        /** {@code overgeared:casting}. {@code input} is material amounts by material id, e.g. {@code {copper: 27}}. */
        public OvergearedRecipeJS casting(Object result, Object input, String toolType) {
            return add("casting", cast(result, input, toolType), CASTING);
        }

        public OvergearedRecipeJS castSmelting(Object result, Object input, String toolType) {
            return add("cast_smelting", cast(result, input, toolType), CASTING);
        }

        public OvergearedRecipeJS castBlasting(Object result, Object input, String toolType) {
            return add("cast_blasting", cast(result, input, toolType), CASTING);
        }

        /** {@code overgeared:cooling}: quenching {@code input} gives {@code output}. */
        public OvergearedRecipeJS cooling(Object output, Object input) {
            return add("cooling", inputOutput(output, input), Set.of());
        }

        /** {@code overgeared:grinding}: grinding {@code input} gives {@code output}. */
        public OvergearedRecipeJS grinding(Object output, Object input) {
            return add("grinding", inputOutput(output, input), Set.of());
        }

        /** {@code overgeared:item_to_tooltype}: which tool type an item counts as. */
        public OvergearedRecipeJS itemToTooltype(Object item, String tooltype) {
            JsonObject json = new JsonObject();
            json.add("item", ingredient(item));
            json.addProperty("tooltype", tooltype);
            return add("item_to_tooltype", json, Set.of());
        }

        /** {@code overgeared:crafting_shapeless}. Ingredients may set {@code remainder} and {@code durability_decrease}. */
        public OvergearedRecipeJS craftingShapeless(Object result, Object ingredients) {
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            JsonArray list = new JsonArray();
            for (Object entry : RecipeJson.asList(ingredients)) {
                list.add(remainderIngredient(entry));
            }
            json.add("ingredients", list);
            return add("crafting_shapeless", json, Set.of("category", "group"));
        }

        /** {@code overgeared:nbt_smelting}: smelting that keeps the input's components. */
        public OvergearedRecipeJS nbtSmelting(Object result, Object ingredient) {
            return add("nbt_smelting", cooking(result, ingredient), COOKING);
        }

        /** {@code overgeared:nbt_blasting}: blasting that keeps the input's components. */
        public OvergearedRecipeJS nbtBlasting(Object result, Object ingredient) {
            return add("nbt_blasting", cooking(result, ingredient), COOKING);
        }

        /** {@code overgeared:campfire_heating}. */
        public OvergearedRecipeJS campfireHeating(Object result, Object ingredient) {
            return add("campfire_heating", cooking(result, ingredient), COOKING);
        }

        /** {@code overgeared:crafting_cloning}: copying blueprints. */
        public OvergearedRecipeJS craftingCloning() {
            return special("crafting_cloning");
        }

        /** {@code overgeared:crafting_cast}: filling a tool cast in the crafting grid. */
        public OvergearedRecipeJS craftingCast() {
            return special("crafting_cast");
        }

        /** {@code overgeared:crafting_initial_cast}: making a clay tool cast. */
        public OvergearedRecipeJS craftingInitialCast() {
            return special("crafting_initial_cast");
        }

        private OvergearedRecipeJS special(String type) {
            JsonObject json = new JsonObject();
            json.addProperty("category", "misc");
            return add(type, json, Set.of("category"));
        }

        private static JsonObject alloy(Object result, Object ingredients, int max) {
            List<Object> entries = RecipeJson.asList(ingredients);
            if (entries.isEmpty() || entries.size() > max) {
                throw Context.reportRuntimeError("alloy smelting takes 1 to " + max + " ingredients, got " + entries.size());
            }
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            JsonArray list = new JsonArray();
            for (Object entry : entries) {
                list.add(ingredient(entry));
            }
            json.add("ingredients", list);
            return json;
        }

        private static JsonObject shaped(Object result, Object pattern, Object key) {
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            json.add("pattern", pattern(pattern));
            json.add("key", key(key, Recipes::ingredient));
            return json;
        }

        private static JsonObject cast(Object result, Object input, String toolType) {
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            JsonObject materials = new JsonObject();
            Scriptable map = object(input, "casting input must be an object like {copper: 27}");
            for (Object id : map.getIds()) {
                String material = String.valueOf(id);
                Object amount = JsonUtil.unwrap(map.get(material, map));
                if (!(amount instanceof Number number)) {
                    throw Context.reportRuntimeError("casting input '" + material + "' must be a number, got " + amount);
                }
                materials.addProperty(material, number.intValue());
            }
            json.add("input", materials);
            json.addProperty("tool_type", toolType);
            return json;
        }

        private static JsonObject inputOutput(Object output, Object input) {
            JsonObject json = new JsonObject();
            json.add("output", result(output));
            json.add("input", ingredient(input));
            return json;
        }

        private static JsonObject cooking(Object result, Object ingredient) {
            JsonObject json = new JsonObject();
            json.add("result", result(result));
            json.add("ingredient", ingredient(ingredient));
            return json;
        }

        private static JsonArray pattern(Object pattern) {
            JsonArray rows = new JsonArray();
            for (Object row : RecipeJson.asList(pattern)) {
                String text = JsonUtil.asString(row);
                if (text == null) {
                    throw Context.reportRuntimeError("pattern rows must be strings, got " + row);
                }
                rows.add(text);
            }
            return rows;
        }

        private static JsonObject key(Object key, java.util.function.Function<Object, JsonElement> convert) {
            Scriptable map = object(key, "recipe key must be an object like {A: 'minecraft:iron_ingot'}");
            JsonObject keys = new JsonObject();
            for (Object id : map.getIds()) {
                String name = String.valueOf(id);
                keys.add(name, convert.apply(map.get(name, map)));
            }
            return keys;
        }

        private static Scriptable object(Object raw, String error) {
            Object value = JsonUtil.unwrap(raw);
            if (!(value instanceof Scriptable scriptable) || value instanceof NativeArray) {
                throw Context.reportRuntimeError(error);
            }
            return scriptable;
        }

        static JsonObject result(Object raw) {
            try {
                return RecipeJson.result(raw);
            } catch (RuntimeException e) {
                throw Context.reportRuntimeError("Not an item: " + raw + " (" + e.getMessage() + ")");
            }
        }

        /** An id, {@code #tag}, {@code {item: ...}} / {@code {tag: ...}} object, or a list of item ids. */
        static JsonElement ingredient(Object raw) {
            Object value = JsonUtil.unwrap(raw);
            if (value instanceof Scriptable && !(value instanceof NativeArray)) {
                Object inner = JsonUtil.property(value, "ingredient");
                if (inner != null && !(inner instanceof org.mozilla.javascript.Undefined)) {
                    value = inner;
                }
            }
            try {
                return RecipeJson.ingredient(value);
            } catch (IllegalArgumentException e) {
                throw Context.reportRuntimeError(e.getMessage());
            }
        }

        /** A forging key value; flags need a single item or tag and are written in the {@code {"item": ...}} form the codec merges them into. */
        private static JsonElement forgingIngredient(Object raw) {
            boolean heated = flag(raw, "requires_heated");
            boolean transfer = flag(raw, "transfer_nbt");
            JsonElement ingredient = ingredient(raw);
            if (!heated && !transfer) {
                return ingredient;
            }
            if (!(ingredient instanceof JsonPrimitive primitive) || !primitive.isString()) {
                throw Context.reportRuntimeError("requires_heated/transfer_nbt need a single item or tag, got " + ingredient);
            }
            String token = primitive.getAsString();
            JsonObject json = new JsonObject();
            if (token.startsWith("#")) {
                json.addProperty("tag", token.substring(1));
            } else {
                json.addProperty("item", token);
            }
            if (heated) json.addProperty("requires_heated", true);
            if (transfer) json.addProperty("transfer_nbt", true);
            return json;
        }

        private static JsonElement remainderIngredient(Object raw) {
            boolean remainder = flag(raw, "remainder");
            int decrease = number(raw, "durability_decrease");
            JsonElement ingredient = ingredient(raw);
            if (!remainder && decrease == 0) {
                return ingredient;
            }
            JsonObject json = new JsonObject();
            json.add("ingredient", ingredient);
            if (remainder) json.addProperty("remainder", true);
            if (decrease != 0) json.addProperty("durability_decrease", decrease);
            return json;
        }

        private static Object field(Object raw, String name) {
            Object value = JsonUtil.unwrap(raw);
            if (!(value instanceof Scriptable) || value instanceof NativeArray) {
                return null;
            }
            Object field = JsonUtil.unwrap(JsonUtil.property(value, name));
            return field instanceof org.mozilla.javascript.Undefined ? null : field;
        }

        private static boolean flag(Object raw, String name) {
            Object value = field(raw, name);
            return value instanceof Boolean b ? b : value != null && Boolean.parseBoolean(value.toString());
        }

        private static int number(Object raw, String name) {
            Object value = field(raw, name);
            if (value == null) return 0;
            if (value instanceof Number n) return n.intValue();
            try {
                return Integer.parseInt(value.toString());
            } catch (NumberFormatException e) {
                throw Context.reportRuntimeError(name + " must be a number, got " + value);
            }
        }
    }
}
