package net.stirdrem.overgeared.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.block.custom.SmithingAnvil;
import net.stirdrem.overgeared.screen.SmithingAnvilMenu;
import org.jetbrains.annotations.Nullable;

/** The block entity of every smithing anvil; its behaviour comes from the anvil's tier. */
public class SmithingAnvilBlockEntity extends AbstractSmithingAnvilBlockEntity {
    private int craftCount = 0;

    public SmithingAnvilBlockEntity(BlockPos pos, BlockState state) {
        this((SmithingAnvil) state.getBlock(), pos, state);
    }

    private SmithingAnvilBlockEntity(SmithingAnvil block, BlockPos pos, BlockState state) {
        super(block, block.getAnvilTier(), ModBlockEntities.smithingAnvilTypeFor(block), pos, state);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.overgeared.smithing_anvil");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        if (!player.isShiftKeyDown()) {
            return new SmithingAnvilMenu(syncId, playerInventory, this, this.data);
        }
        return null;
    }

    @Override
    protected String determineForgingQuality() {
        if (!Overgeared.getConfig().ENABLE_BLUEPRINT_FORGING() || !anvilTier.hasBlueprint()) {
            return super.determineForgingQualityNoBlueprint();
        }
        return super.determineForgingQuality();
    }

    @Override
    public String blueprintQuality() {
        if (!Overgeared.getConfig().ENABLE_BLUEPRINT_FORGING() || !anvilTier.hasBlueprint()) {
            return ForgingQuality.PERFECT.getDisplayName();
        }
        return super.blueprintQuality();
    }

    @Override
    protected boolean blueprintSetsDifficulty() {
        // Without a blueprint slot, blueprintQuality() is a stand-in, not a real blueprint
        return Overgeared.getConfig().ENABLE_BLUEPRINT_FORGING() && anvilTier.hasBlueprint();
    }

    @Override
    public boolean hasRecipe() {
        return anvilTier.hasBlueprint() ? super.hasRecipeWithBlueprint() : super.hasRecipe();
    }

    @Override
    protected void craftItem() {
        super.craftItem();
        if (anvilTier.hasBlueprint()) {
            super.craftItemWithBlueprint();
        }

        int maxUses = anvilTier.maxUses();
        if (maxUses <= 0) return;
        craftCount++;
        setChanged();
        if (craftCount >= maxUses && level != null && !level.isClientSide) {
            level.destroyBlock(worldPosition, true, null, 512);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (craftCount > 0) {
            tag.putInt("craftCount", craftCount);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        craftCount = tag.getInt("craftCount");
    }
}
