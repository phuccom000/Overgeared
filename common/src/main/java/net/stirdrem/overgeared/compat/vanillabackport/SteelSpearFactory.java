package net.stirdrem.overgeared.compat.vanillabackport;

import com.blackgear.vanillabackport.common.level.items.spear.SpearItem;
import net.minecraft.world.item.Item;
import net.stirdrem.overgeared.item.ModToolTiers;

/** Builds the Steel Spear on Vanilla Backport's spear. Only called when {@link VanillaBackportCompat#LOADED}. */
public final class SteelSpearFactory {
    private SteelSpearFactory() {
    }

    public static Item create() {
        // Halfway between Vanilla Backport's iron and diamond spears, as on 1.21.1 and 26.3
        return new SpearItem(ModToolTiers.STEEL, 1.0F, 1.0125F, 0.55F, 2.75F, 7.75F, 6.625F, 5.1F, 10.625F, 4.6F,
                new Item.Properties());
    }
}
