package net.stirdrem.overgeared.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.stirdrem.overgeared.client.ForgingRecipeBookComponent;

public class SmithingAnvilScreen extends AbstractSmithingAnvilScreen<SmithingAnvilMenu> {

    public SmithingAnvilScreen(SmithingAnvilMenu pMenu, Inventory pPlayerInventory, Component pTitle) {
        super(pMenu, pPlayerInventory, pTitle, new ForgingRecipeBookComponent(), pMenu.hasBlueprintSlot());
    }
}
