package net.stirdrem.overgeared.mixin;

import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.stirdrem.overgeared.client.HeatGlintHolder;
import net.stirdrem.overgeared.client.HeatGlintRenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Submits are drawn later in a batch, so the heated flag has to travel on the submit itself.
@Mixin(ItemFeatureRenderer.Submit.class)
public abstract class ItemFeatureRendererSubmitMixin implements HeatGlintHolder {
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

    @Inject(method = "<init>", at = @At("RETURN"))
    private void overgeared$captureHeated(CallbackInfo ci) {
        this.overgeared$heated = HeatGlintRenderTypes.submittingHeated;
    }
}
