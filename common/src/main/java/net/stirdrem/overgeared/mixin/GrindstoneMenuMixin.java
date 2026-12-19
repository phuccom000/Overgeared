package net.stirdrem.overgeared.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Repairing two items in the grindstone stores {@code max(top.getMaxDamage(), bottom.getMaxDamage())} as the result's
 * {@code MAX_DAMAGE}. Overgeared's {@code getMaxDamage()} already includes the base and quality multipliers, so that
 * multiplied value became the new base and got multiplied again on every repair. Put the real base back and keep the
 * durability the merge gave.
 */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {

    @Inject(method = "mergeItems", at = @At("RETURN"))
    private void overgeared$keepBaseMaxDamage(ItemStack top, ItemStack bottom, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = cir.getReturnValue();
        if (result.isEmpty() || !result.isDamageableItem()) return;

        // What vanilla stored, and the durability left out of it
        int mergedMax = Math.max(top.getMaxDamage(), bottom.getMaxDamage());
        int remaining = Math.max(0, mergedMax - result.getDamageValue());

        int baseMax = Math.max(top.getOrDefault(DataComponents.MAX_DAMAGE, 0),
                bottom.getOrDefault(DataComponents.MAX_DAMAGE, 0));
        if (baseMax <= 0) return;
        result.set(DataComponents.MAX_DAMAGE, baseMax);

        int realMax = result.getMaxDamage();
        result.setDamageValue(Math.max(0, realMax - remaining));
    }
}
