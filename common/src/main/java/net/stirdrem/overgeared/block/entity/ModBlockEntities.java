package net.stirdrem.overgeared.block.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.stirdrem.overgeared.registry.DeferredHolder;
import net.stirdrem.overgeared.registry.DeferredRegister;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.block.ModBlocks;
import net.stirdrem.overgeared.block.custom.SmithingAnvil;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OvergearedMod.MOD_ID);

    /** Shared by every smithing anvil except stone; keeps the id of the original iron anvil's block entity. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmithingAnvilBlockEntity>> SMITHING_ANVIL_BE =
            BLOCK_ENTITIES.register("smithing_table_be", () ->
                    BlockEntityType.Builder.of(SmithingAnvilBlockEntity::new,
                                    ModBlocks.ANVILS.entrySet().stream()
                                            .filter(entry -> !entry.getKey().isStone())
                                            .map(entry -> entry.getValue().get())
                                            .toArray(Block[]::new)).
                            build(null));

    /**
     * The stone smithing anvil's block entity. Same class as {@link #SMITHING_ANVIL_BE}; kept as its own type so stone
     * anvils in existing worlds keep their contents.
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmithingAnvilBlockEntity>> STONE_SMITHING_ANVIL_BE =
            BLOCK_ENTITIES.register("stone_smithing_table_be", () ->
                    BlockEntityType.Builder.of(SmithingAnvilBlockEntity::new,
                                    ModBlocks.STONE_SMITHING_ANVIL.get()).
                            build(null));

    /** The block entity type of a smithing anvil block. */
    public static BlockEntityType<SmithingAnvilBlockEntity> smithingAnvilTypeFor(SmithingAnvil anvil) {
        return anvil.getAnvilTier().isStone() ? STONE_SMITHING_ANVIL_BE.get() : SMITHING_ANVIL_BE.get();
    }
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloySmelterBlockEntity>> ALLOY_FURNACE_BE =
            BLOCK_ENTITIES.register("alloy_furnace_be", () ->
                    BlockEntityType.Builder.of(AlloySmelterBlockEntity::new,
                            ModBlocks.ALLOY_FURNACE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NetherAlloySmelterBlockEntity>> NETHER_ALLOY_FURNACE_BE =
            BLOCK_ENTITIES.register("nether_alloy_furnace_be", () ->
                    BlockEntityType.Builder.of(NetherAlloySmelterBlockEntity::new,
                            ModBlocks.NETHER_ALLOY_FURNACE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CastingSmelterBlockEntity>> CAST_FURNACE_BE =
            BLOCK_ENTITIES.register("casting_furnace_be", () ->
                    BlockEntityType.Builder.of(CastingSmelterBlockEntity::new,
                            ModBlocks.CAST_FURNACE.get()).build(null));

    public static void register() {
        BLOCK_ENTITIES.register();
    }
}
