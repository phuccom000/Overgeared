package net.stirdrem.overgeared.item.custom;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ToolAction;
import org.jetbrains.annotations.Nullable;

public class ForgeTongs extends Tongs {

    public ForgeTongs(Tier material, int attackDamageModifier, float attackSpeedModifier, Item.Properties settings) {
        super(material, attackDamageModifier, attackSpeedModifier, settings);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        return false;
    }

    /** Wooden tongs burn like vanilla's wooden tools; -1 keeps the default for the others. */
    @Override
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return getTier() == Tiers.WOOD ? 200 : -1;
    }
}
