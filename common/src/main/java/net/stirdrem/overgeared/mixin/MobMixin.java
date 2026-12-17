package net.stirdrem.overgeared.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.stirdrem.overgeared.loot.LootQuality;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Rolls a quality onto mob equipment as it drops. Vanilla damages the item just before this call, and
 * {@link LootQuality} rescales that damage to the quality's max durability.
 */
@Mixin(Mob.class)
public abstract class MobMixin {

    @ModifyArg(
            method = "dropCustomDeathLoot",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Mob;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;"
            ),
            index = 1
    )
    private ItemStack overgeared$rollEquipmentQuality(ItemStack stack) {
        Mob self = (Mob) (Object) this;
        if (self.level().isClientSide()) return stack;
        LootQuality.applyToMobEquipment(stack, self.getRandom());
        return stack;
    }
}
