package net.stirdrem.overgeared.compat.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.components.ModComponents;
import net.stirdrem.overgeared.item.ModItems;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI entry for tipping an arrow with potions in the fletching table: one entry per arrow type and
 * variant (TIPPED / LINGERING) that cycles through every potion, with the matching arrow as output.
 */
public class PotionFletchingEmiRecipe implements EmiRecipe {

    public enum Variant { TIPPED, LINGERING }

    private static final int SLOT_SIZE = 18;

    private final ResourceLocation id;
    private final EmiStack arrow;
    private final List<EmiStack> potions;
    private final List<EmiStack> outputs;
    private final List<EmiIngredient> inputs;
    // Generated slots sharing this seed draw the same index, keeping potion and output in step
    private final int unique;

    public PotionFletchingEmiRecipe(Item arrowItem, List<? extends Holder<Potion>> potionTypes, Variant variant) {
        String arrowPath = arrowItem.builtInRegistryHolder().key().location().getPath();
        this.id = OvergearedMod.loc("fletching/" + variant.name().toLowerCase() + "_conv/" + arrowPath);
        this.unique = id.hashCode();
        this.arrow = EmiStack.of(arrowItem);

        boolean lingering = variant == Variant.LINGERING;
        Item potionItem = lingering ? Items.LINGERING_POTION : Items.POTION;
        this.potions = new ArrayList<>(potionTypes.size());
        this.outputs = new ArrayList<>(potionTypes.size());
        for (Holder<Potion> potion : potionTypes) {
            potions.add(EmiStack.of(PotionContents.createItemStack(potionItem, potion)));
            outputs.add(EmiStack.of(tippedArrow(arrowItem, potion, lingering)).comparison(Comparison.compareComponents()));
        }
        this.inputs = List.of(arrow, EmiIngredient.of(potions));
    }

    private static ItemStack tippedArrow(Item arrowItem, Holder<Potion> potion, boolean lingering) {
        ItemStack output;
        if (arrowItem == Items.ARROW) {
            output = new ItemStack(lingering ? ModItems.LINGERING_ARROW.get() : Items.TIPPED_ARROW);
        } else {
            output = new ItemStack(arrowItem);
            if (lingering) output.set(ModComponents.LINGERING_STATUS.get(), true);
        }
        output.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
        return output;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return OvergearedEmiPlugin.FLETCHING_CATEGORY;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 120;
    }

    @Override
    public int getDisplayHeight() {
        return 60;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int offsetX = 4;
        int offsetY = 4;

        widgets.addSlot(EmiStack.EMPTY, offsetX + 36, offsetY);
        widgets.addSlot(arrow, offsetX + 18, offsetY + SLOT_SIZE);
        widgets.addSlot(EmiStack.EMPTY, offsetX, offsetY + SLOT_SIZE * 2);

        widgets.addGeneratedSlot(r -> potions.get(r.nextInt(potions.size())), unique,
                offsetX + 36, offsetY + SLOT_SIZE * 2);

        widgets.addTexture(EmiTexture.EMPTY_ARROW, offsetX + 54, offsetY + SLOT_SIZE);

        widgets.addGeneratedSlot(r -> outputs.get(r.nextInt(outputs.size())), unique,
                        offsetX + 82, offsetY + SLOT_SIZE - 4)
                .large(true).recipeContext(this);
    }
}
