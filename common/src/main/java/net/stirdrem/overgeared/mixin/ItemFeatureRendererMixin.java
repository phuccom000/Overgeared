package net.stirdrem.overgeared.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.stirdrem.overgeared.client.HeatGlintHolder;
import net.stirdrem.overgeared.client.HeatGlintRenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFeatureRenderer.class)
public abstract class ItemFeatureRendererMixin {
    // Heated items swap the plain or enchanted item type for the heat glint type; the glint is part of the item pass here.
    @WrapOperation(method = "prepareMainSubmit", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo;itemRenderType()Lnet/minecraft/client/renderer/rendertype/RenderType;"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo;itemGlintRenderType()Lnet/minecraft/client/renderer/rendertype/RenderType;")
    })
    private RenderType overgeared$heatGlint(BakedQuad.MaterialInfo material, Operation<RenderType> original,
                                            @Local(argsOnly = true) ItemFeatureRenderer.Submit submit) {
        if (!((HeatGlintHolder) (Object) submit).overgeared$isHeated()) return original.call(material);
        return HeatGlintRenderTypes.forItem(material.itemRenderType());
    }
}
