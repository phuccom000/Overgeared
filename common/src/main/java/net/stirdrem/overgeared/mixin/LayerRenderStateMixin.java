package net.stirdrem.overgeared.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.stirdrem.overgeared.client.HeatGlintHolder;
import net.stirdrem.overgeared.client.HeatGlintRenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public abstract class LayerRenderStateMixin implements HeatGlintHolder {
    @Unique
    private static final String SUBMIT_ITEM = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILnet/minecraft/client/resources/model/geometry/ItemQuads;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V";

    @Unique
    private boolean overgeared$heated;

    @Override
    public boolean overgeared$isHeated() {
        return this.overgeared$heated;
    }

    @Override
    public void overgeared$setHeated(boolean heated) {
        this.overgeared$heated = heated;
    }

    @Inject(method = "clear", at = @At("TAIL"))
    private void overgeared$clearHeated(CallbackInfo ci) {
        this.overgeared$heated = false;
    }

    @Inject(method = "submit", at = @At(value = "INVOKE", target = SUBMIT_ITEM))
    private void overgeared$beginHeatedSubmit(CallbackInfo ci) {
        HeatGlintRenderTypes.submittingHeated = this.overgeared$heated;
    }

    @Inject(method = "submit", at = @At(value = "INVOKE", target = SUBMIT_ITEM, shift = At.Shift.AFTER))
    private void overgeared$endHeatedSubmit(CallbackInfo ci) {
        HeatGlintRenderTypes.submittingHeated = false;
    }
}
