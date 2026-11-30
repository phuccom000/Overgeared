package net.stirdrem.overgeared.fabric.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.recipe.DisabledRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Cinematic Interactions previews table crafting on the client from a recipe list the server sends it, but only
 * sends recipes with a {@code minecraft:} serializer so vanilla clients can decode them. Overgeared is required on
 * both sides, so its crafting recipes decode fine; add them so their results show in the table preview.
 */
@Pseudo
@Mixin(targets = "dev.dyslexic.cinematic.net.RecipeSyncPayload", remap = false)
public abstract class CinematicRecipeSyncMixin {
    @ModifyReturnValue(method = "reference", at = @At("RETURN"), require = 0)
    private static List<RecipeHolder<?>> overgeared$addOvergearedRecipes(List<RecipeHolder<?>> recipes, ServerPlayer player) {
        List<RecipeHolder<?>> combined = new ArrayList<>(recipes);
        for (RecipeHolder<?> holder : player.level().recipeAccess().getRecipes()) {
            if (holder.value() instanceof CraftingRecipe recipe && !(recipe instanceof DisabledRecipe)) {
                Identifier key = BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer());
                if (key != null && OvergearedMod.MOD_ID.equals(key.getNamespace())) {
                    combined.add(holder);
                }
            }
        }
        return combined;
    }
}
