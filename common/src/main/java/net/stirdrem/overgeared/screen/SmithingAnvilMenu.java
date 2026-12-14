package net.stirdrem.overgeared.screen;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.stirdrem.overgeared.block.entity.SmithingAnvilBlockEntity;

public class SmithingAnvilMenu extends AbstractSmithingAnvilMenu {
    private SmithingAnvilMenu(int syncId, Inventory inv, SmithingAnvilBlockEntity entity) {
        this(syncId, inv, entity, new SimpleContainerData(entity.getContainerData().getCount()));
    }

    /** Client side: reads the block position written by {@code IPlatformHelper#openMenu}. */
    public SmithingAnvilMenu(int syncId, Inventory inv, FriendlyByteBuf buf) {
        this(syncId, inv, (SmithingAnvilBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SmithingAnvilMenu(int syncId, Inventory inv, SmithingAnvilBlockEntity entity, ContainerData data) {
        super(ModMenuTypes.SMITHING_ANVIL_MENU.get(), syncId, inv, entity, data);
    }
}
