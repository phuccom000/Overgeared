package net.stirdrem.overgeared.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.stirdrem.overgeared.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

/**
 * Gives the Steel Spear Vanilla Backport's in-hand spear model. Its SpearRenderer only knows its own spears (a fixed
 * {@code SPEARS} set, whose models it registers and renders) and looks their models up in the {@code minecraft}
 * namespace. Skipped when Vanilla Backport isn't installed ({@link Pseudo}); every injector is optional, so a change on
 * their side only loses the 3D model.
 */
@Pseudo
@Mixin(targets = "com.blackgear.vanillabackport.client.level.renderer.item.SpearRenderer", remap = false)
public abstract class VanillaBackportSpearRendererMixin {

    /** Adds the Steel Spear to {@code SPEARS}, which the renderer registers for and builds its models from. */
    @ModifyExpressionValue(method = "<clinit>", require = 0, remap = false, at = @At(value = "INVOKE",
            target = "Ljava/util/Set;of(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/Set;"))
    private static Set<Object> overgeared$addSteelSpear(Set<Object> spears) {
        if (ModItems.STEEL_SPEAR == null) return spears;
        Set<Object> withSteel = new HashSet<>(spears);
        withSteel.add(ModItems.STEEL_SPEAR.get());
        return Set.copyOf(withSteel);
    }

    /** Spears from other mods keep their own namespace: overgeared:steel_spear uses overgeared:item/steel_spear_in_hand. */
    @Inject(method = "create", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void overgeared$ownNamespace(Item item, CallbackInfoReturnable<ModelResourceLocation> cir) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)) {
            cir.setReturnValue(new ModelResourceLocation(
                    ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_in_hand"), "inventory"));
        }
    }
}
