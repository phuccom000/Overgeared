package net.stirdrem.overgeared.screen;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.stirdrem.overgeared.block.entity.SmithingAnvilBlockEntity;

public class SmithingAnvilMenu extends AbstractSmithingAnvilMenu {

    public SmithingAnvilMenu(int containerId, Inventory inv, RegistryFriendlyByteBuf extraData) {
        this(containerId, inv, (SmithingAnvilBlockEntity) inv.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(12));
    }

    public SmithingAnvilMenu(int containerId, Inventory inv, SmithingAnvilBlockEntity entity, ContainerData data) {
        super(ModMenuTypes.SMITHING_ANVIL_MENU.get(), containerId, inv, entity, data);
    }
}
