package net.stirdrem.overgeared.compat.jei;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.stirdrem.overgeared.components.ModComponents;
import net.stirdrem.overgeared.item.ModItems;
import net.stirdrem.overgeared.recipe.FletchingRecipe;

import java.util.ArrayList;
import java.util.List;

/** One JEI entry per arrow and potion kind; the potion and result slots cycle together. */
public class PotionFletchingDisplay extends FletchingRecipe {
    private final List<ItemStack> potions;
    private final List<ItemStack> results;

    private PotionFletchingDisplay(Item arrow, Item potionItem, List<ItemStack> potions, List<ItemStack> results) {
        super(Ingredient.EMPTY, Ingredient.of(arrow), Ingredient.EMPTY, Ingredient.of(potionItem),
                results.getFirst(), ItemStack.EMPTY, ItemStack.EMPTY, "Potion", "LingeringPotion");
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

        List<Holder.Reference<Potion>> potionTypes = BuiltInRegistries.POTION.holders()
                .filter(p -> !p.value().getEffects().isEmpty())
                .toList();

        List<FletchingRecipe> list = new ArrayList<>();
        if (potionTypes.isEmpty()) return list;
        for (Item arrow : arrows) {
            list.add(create(arrow, false, potionTypes));
            list.add(create(arrow, true, potionTypes));
        }
        return list;
    }

    private static PotionFletchingDisplay create(Item arrow, boolean lingering, List<? extends Holder<Potion>> potionTypes) {
        Item potionItem = lingering ? Items.LINGERING_POTION : Items.POTION;
        List<ItemStack> potions = new ArrayList<>(potionTypes.size());
        List<ItemStack> results = new ArrayList<>(potionTypes.size());
        for (Holder<Potion> potion : potionTypes) {
            potions.add(PotionContents.createItemStack(potionItem, potion));
            results.add(tippedArrow(arrow, potion, lingering));
        }
        return new PotionFletchingDisplay(arrow, potionItem, potions, results);
    }

    public static ItemStack tippedArrow(Item arrow, Holder<Potion> potion, boolean lingering) {
        ItemStack result;
        if (arrow == Items.ARROW) {
            result = new ItemStack(lingering ? ModItems.LINGERING_ARROW.get() : Items.TIPPED_ARROW);
        } else {
            result = new ItemStack(arrow);
            if (lingering) result.set(ModComponents.LINGERING_STATUS.get(), true);
        }
        result.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
        return result;
    }
}
