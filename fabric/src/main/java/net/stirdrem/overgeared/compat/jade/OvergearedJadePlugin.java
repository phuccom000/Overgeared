package net.stirdrem.overgeared.compat.jade;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.stirdrem.overgeared.item.ModItems;
import snownee.jade.addon.harvest.HarvestToolProvider;
import snownee.jade.addon.harvest.SimpleToolHandler;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade integration. Found through {@link WailaPlugin} on Forge and the {@code jade} entrypoint on Fabric.
 */
@WailaPlugin
public class OvergearedJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // Jade's harvest tooltip shows the lowest pickaxe in this list that can harvest the block. Replacing its
        // "pickaxe" handler with one that includes Overgeared's tiers makes blocks needing copper (between stone
        // and iron) or steel (between iron and diamond) show those pickaxes instead of the next vanilla one.
        HarvestToolProvider.registerHandler(new SimpleToolHandler("pickaxe", BlockTags.MINEABLE_WITH_PICKAXE,
                Items.WOODEN_PICKAXE,
                Items.STONE_PICKAXE,
                ModItems.COPPER_PICKAXE.get(),
                Items.IRON_PICKAXE,
                ModItems.STEEL_PICKAXE.get(),
                Items.DIAMOND_PICKAXE,
                Items.NETHERITE_PICKAXE));
    }
}
