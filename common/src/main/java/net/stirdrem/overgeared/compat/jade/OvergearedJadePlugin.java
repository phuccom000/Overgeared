package net.stirdrem.overgeared.compat.jade;

import net.minecraft.resources.Identifier;
import net.stirdrem.overgeared.item.ModItems;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.JadeIds;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.harvest.ToolTier;

/**
 * Jade integration. Found through {@link WailaPlugin} on NeoForge and the {@code jade} entrypoint on Fabric.
 */
@WailaPlugin
public class OvergearedJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // Jade's harvest tooltip shows the lowest pickaxe tier that can harvest the block. Steel sits between iron
        // and diamond, so blocks needing it (obsidian) show the steel pickaxe instead of the diamond one.
        registration.addHarvestPlugin(tools -> tools.insertTierAfter(JadeIds.JADE("pickaxe"),
                Identifier.withDefaultNamespace("iron_pickaxe"), ToolTier.item(ModItems.STEEL_PICKAXE.get())));
    }
}
