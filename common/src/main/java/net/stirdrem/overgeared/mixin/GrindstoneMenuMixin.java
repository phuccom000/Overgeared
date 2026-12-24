package net.stirdrem.overgeared.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Repairing two items in the grindstone adds up their remaining durability against one max: the item's base max on
 * Fabric (vanilla), the top item's max on Forge. Overgeared's quality and base multipliers change each stack's max, so
 * the result could lose durability or come out past its max (negative durability). Redo the sum with each stack's own
 * max; the result keeps the top item's data, so it has the top item's max.
 */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {

    @Shadow
    @Final
    Container repairSlots;

    @ModifyArg(
            method = "createResult",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/GrindstoneMenu;removeNonCurses(Lnet/minecraft/world/item/ItemStack;II)Lnet/minecraft/world/item/ItemStack;"
            ),
            index = 1
    )
    private int overgeared$repairWithRealMaxDamage(int damage) {
        ItemStack top = repairSlots.getItem(0);
        ItemStack bottom = repairSlots.getItem(1);
        if (top.isEmpty() || bottom.isEmpty() || !top.is(bottom.getItem()) || !top.isDamageableItem()) return damage;

        // Only replace the two vanilla repair sums; anything else (e.g. Forge's non-repairable items) is left alone
        int itemMax = top.getItem().getMaxDamage();
        int topMax = top.getMaxDamage();
        if (damage != repairDamage(itemMax, itemMax, top.getDamageValue(), itemMax, bottom.getDamageValue())
                && damage != repairDamage(topMax, topMax, top.getDamageValue(), topMax, bottom.getDamageValue())) {
            return damage;
        }
        return repairDamage(topMax, topMax, top.getDamageValue(), bottom.getMaxDamage(), bottom.getDamageValue());
    }

    /** Vanilla's repair: both items' remaining durability plus a 5% bonus of the result's max. */
    private static int repairDamage(int resultMax, int topMax, int topDamage, int bottomMax, int bottomDamage) {
        int remaining = (topMax - topDamage) + (bottomMax - bottomDamage) + resultMax * 5 / 100;
        return Math.max(resultMax - remaining, 0);
    }
}
