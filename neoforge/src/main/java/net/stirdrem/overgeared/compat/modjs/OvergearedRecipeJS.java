package net.stirdrem.overgeared.compat.modjs;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.json.JsonUtil;
import com.itmecasey.modjs.recipe.RecipeBuilderJS;
import com.itmecasey.modjs.recipe.RecipeJson;
import org.mozilla.javascript.Context;

import java.util.Set;

/**
 * An Overgeared recipe added by a script, returned by {@link OvergearedRecipesBinding.Recipes}. Optional fields are
 * set with camelCase methods named after the JSON keys; setting one the recipe type does not have is an error.
 * {@link #id} names the recipe (default namespace {@code modjs}).
 */
public final class OvergearedRecipeJS {
    private final String type;
    private final JsonObject json;
    private final RecipeBuilderJS builder;
    private final Set<String> optional;

    OvergearedRecipeJS(String type, JsonObject json, RecipeBuilderJS builder, Set<String> optional) {
        this.type = type;
        this.json = json;
        this.builder = builder;
        this.optional = optional;
    }

    private OvergearedRecipeJS set(String key, Object value) {
        if (!optional.contains(key)) {
            throw Context.reportRuntimeError("overgeared:" + type + " recipes have no '" + key + "'");
        }
        if (value instanceof Boolean b) json.addProperty(key, b);
        else if (value instanceof Number n) json.addProperty(key, n);
        else if (value instanceof String s) json.addProperty(key, s);
        else if (value instanceof com.google.gson.JsonElement e) json.add(key, e);
        else throw new IllegalArgumentException(String.valueOf(value));
        return this;
    }

    /** The recipe id, e.g. {@code 'mypack:steel_sword'}. */
    public OvergearedRecipeJS id(String id) {
        builder.id(id);
        return this;
    }

    // Shared

    public OvergearedRecipeJS group(String group) {
        return set("group", group);
    }

    public OvergearedRecipeJS category(String category) {
        return set("category", category);
    }

    public OvergearedRecipeJS experience(float experience) {
        return set("experience", experience);
    }

    /** Same as {@link #experience}, matching ModJS's own builders. */
    public OvergearedRecipeJS xp(float experience) {
        return experience(experience);
    }

    public OvergearedRecipeJS cookingTime(int ticks) {
        return set("cookingtime", ticks);
    }

    // Forging

    /** The anvil tier id or alias, e.g. {@code 'stone'}, {@code 'iron'}, {@code 'above_a'}. */
    public OvergearedRecipeJS tier(String tier) {
        return set("tier", tier);
    }

    public OvergearedRecipeJS hammering(int hits) {
        if (hits < 1) throw Context.reportRuntimeError("hammering must be at least 1");
        return set("hammering", hits);
    }

    /** A blueprint tool type, or a list of them. */
    public OvergearedRecipeJS blueprint(Object types) {
        String single = JsonUtil.asString(types);
        if (single != null) return set("blueprint", single);
        JsonArray list = new JsonArray();
        for (Object entry : RecipeJson.asList(types)) {
            String text = JsonUtil.asString(entry);
            if (text == null) throw Context.reportRuntimeError("blueprint types must be strings, got " + entry);
            list.add(text);
        }
        return set("blueprint", list);
    }

    public OvergearedRecipeJS requiresBlueprint(boolean value) {
        return set("requires_blueprint", value);
    }

    public OvergearedRecipeJS hasQuality(boolean value) {
        return set("has_quality", value);
    }

    public OvergearedRecipeJS needsMinigame(boolean value) {
        return set("needs_minigame", value);
    }

    public OvergearedRecipeJS hasPolishing(boolean value) {
        return set("has_polishing", value);
    }

    public OvergearedRecipeJS needQuenching(boolean value) {
        return set("need_quenching", value);
    }

    public OvergearedRecipeJS showNotification(boolean value) {
        return set("show_notification", value);
    }

    public OvergearedRecipeJS minimumQuality(String quality) {
        return set("minimum_quality", quality);
    }

    public OvergearedRecipeJS qualityDifficulty(String quality) {
        return set("quality_difficulty", quality);
    }

    /** The item given when forging fails. */
    public OvergearedRecipeJS resultFailed(Object result) {
        return set("result_failed", OvergearedRecipesBinding.Recipes.result(result));
    }

    // Rock knapping

    public OvergearedRecipeJS mirrored(boolean value) {
        return set("mirrored", value);
    }

    // Casting

    public OvergearedRecipeJS needPolishing(boolean value) {
        return set("need_polishing", value);
    }

    // Fletching

    public OvergearedRecipeJS tip(Object ingredient) {
        return set("tip", OvergearedRecipesBinding.Recipes.ingredient(ingredient));
    }

    public OvergearedRecipeJS shaft(Object ingredient) {
        return set("shaft", OvergearedRecipesBinding.Recipes.ingredient(ingredient));
    }

    public OvergearedRecipeJS feather(Object ingredient) {
        return set("feather", OvergearedRecipesBinding.Recipes.ingredient(ingredient));
    }

    public OvergearedRecipeJS potion(Object ingredient) {
        return set("potion", OvergearedRecipesBinding.Recipes.ingredient(ingredient));
    }

    public OvergearedRecipeJS resultTipped(Object result) {
        return set("result_tipped", OvergearedRecipesBinding.Recipes.result(result));
    }

    public OvergearedRecipeJS resultLingering(Object result) {
        return set("result_lingering", OvergearedRecipesBinding.Recipes.result(result));
    }

    public OvergearedRecipeJS tippedTag(String tag) {
        return set("tipped_tag", tag);
    }

    public OvergearedRecipeJS lingeringTag(String tag) {
        return set("lingering_tag", tag);
    }
}
