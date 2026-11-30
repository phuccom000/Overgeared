package net.stirdrem.overgeared.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import net.stirdrem.overgeared.client.HeatGlintHolder;
import net.stirdrem.overgeared.client.HeatGlintRenderTypes;
import net.stirdrem.overgeared.heateditem.HeatedItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CuboidItemModelWrapper.class)
public abstract class CuboidItemModelWrapperMixin {
    @Inject(method = "update", at = @At("TAIL"))
    private void overgeared$markHeated(CallbackInfo ci,
                                       @Local(argsOnly = true) ItemStackRenderState output,
                                       @Local(argsOnly = true) ItemStack item,
                                       @Local ItemStackRenderState.LayerRenderState layer) {
        if (!HeatedItem.isHeated(item)) return;
        ((HeatGlintHolder) layer).overgeared$setHeated(true);
        // Animated keeps the GUI from caching a still frame; the identity element keeps heated and cooled apart.
        output.setAnimated();
        output.appendModelIdentityElement(HeatGlintRenderTypes.HEATED_GLINT);
    }
}
