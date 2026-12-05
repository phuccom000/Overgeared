package net.stirdrem.overgeared.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.block.custom.SmithingAnvil;
import net.stirdrem.overgeared.config.ServerConfig;
import net.stirdrem.overgeared.screen.SmithingAnvilMenu;
import org.jetbrains.annotations.Nullable;

/** The block entity of every smithing anvil; its behaviour comes from the anvil's tier. */
public class SmithingAnvilBlockEntity extends AbstractSmithingAnvilBlockEntity {
    private int craftCount = 0;

    public SmithingAnvilBlockEntity(BlockPos pPos, BlockState pBlockState) {
        this((SmithingAnvil) pBlockState.getBlock(), pPos, pBlockState);
    }

    private SmithingAnvilBlockEntity(SmithingAnvil block, BlockPos pPos, BlockState pBlockState) {
        super(block, block.getAnvilTier(), ModBlockEntities.smithingAnvilTypeFor(block), pPos, pBlockState);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        if (!pPlayer.isCrouching()) {
            return new SmithingAnvilMenu(pContainerId, pPlayerInventory, this, this.data);
        }
        return null;
    }

    @Override
    public boolean hasRecipe() {
        return anvilTier.hasBlueprint() ? super.hasRecipeWithBlueprint() : super.hasRecipe();
    }

    @Override
    public void craftItem() {
        super.craftItem();
        if (anvilTier.hasBlueprint()) {
            super.craftItemWithBlueprint();
        }

        int maxUses = anvilTier.maxUses();
        if (maxUses <= 0) return;
        craftCount++;
        setChanged();
        if (craftCount >= maxUses && level != null && !level.isClientSide) {
            level.destroyBlock(worldPosition, true);
        }
    }

    @Override
    protected ForgingQuality determineForgingQuality() {
        if (!ServerConfig.ENABLE_BLUEPRINT_FORGING.get() || !anvilTier.hasBlueprint()) {
            return super.determineForgingQualityNoBlueprint();
        }
        return super.determineForgingQuality();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (craftCount > 0) {
            tag.putInt("craftCount", craftCount);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        craftCount = tag.getInt("craftCount");
    }
}
