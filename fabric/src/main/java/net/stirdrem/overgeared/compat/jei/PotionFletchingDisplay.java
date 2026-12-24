package net.stirdrem.overgeared.compat.jei;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.Ingredient;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.item.ModItems;
import net.stirdrem.overgeared.recipe.FletchingRecipe;

import java.util.ArrayList;
import java.util.List;

/** One JEI entry per arrow and potion kind; the potion and result slots cycle together. */
public class PotionFletchingDisplay extends FletchingRecipe {
    private final List<ItemStack> potions;
    private final List<ItemStack> results;

    private PotionFletchingDisplay(Item arrow, boolean lingering, List<ItemStack> potions, List<ItemStack> results) {
        super(Overgeared.id("fletching/" + (lingering ? "lingering_" : "tipped_")
                        + BuiltInRegistries.ITEM.getKey(arrow).getPath()),
                Ingredient.EMPTY, Ingredient.of(arrow), Ingredient.EMPTY, Ingredient.of(potions.toArray(new ItemStack[0])),
                results.get(0), ItemStack.EMPTY, ItemStack.EMPTY, "Potion", "LingeringPotion");
        this.potions = potions;
        this.results = results;
    }

    public List<ItemStack> getPotions() {
        return potions;
    }

    public List<ItemStack> getResults() {
        return results;
    }

    public static List<FletchingRecipe> createAll(boolean includeUpgradeArrows) {
        List<Item> arrows = new ArrayList<>();
        arrows.add(Items.ARROW);
        if (includeUpgradeArrows) {
            arrows.add(ModItems.IRON_UPGRADE_ARROW.get());
            arrows.add(ModItems.STEEL_UPGRADE_ARROW.get());
            arrows.add(ModItems.DIAMOND_UPGRADE_ARROW.get());
        }

        List<Potion> potionTypes = new ArrayList<>();
        for (Potion potion : BuiltInRegistries.POTION) {
            if (!potion.getEffects().isEmpty()) potionTypes.add(potion);
        }

        List<FletchingRecipe> list = new ArrayList<>();
        for (Item arrow : arrows) {
            list.add(create(arrow, false, potionTypes));
            list.add(create(arrow, true, potionTypes));
        }
        return list;
    }

    // Results mirror FletchingStationMenu's arrow + potion conversion.
    private static PotionFletchingDisplay create(Item arrow, boolean lingering, List<Potion> potionTypes) {
        boolean upgrade = arrow != Items.ARROW;
        Item potionItem = lingering ? Items.LINGERING_POTION : Items.POTION;
        Item plainResult = lingering ? ModItems.LINGERING_ARROW.get() : Items.TIPPED_ARROW;

        List<ItemStack> potions = new ArrayList<>(potionTypes.size());
        List<ItemStack> results = new ArrayList<>(potionTypes.size());
        for (Potion potion : potionTypes) {
            ItemStack potionStack = PotionUtils.setPotion(new ItemStack(potionItem), potion);
            ItemStack result = new ItemStack(upgrade ? arrow : plainResult);
            result.setTag(potionStack.getTag().copy());
            if (upgrade && lingering) result.getOrCreateTag().putBoolean("LingeringPotion", true);
            potions.add(potionStack);
            results.add(result);
        }
        return new PotionFletchingDisplay(arrow, lingering, potions, results);
    }
}
