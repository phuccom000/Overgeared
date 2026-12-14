package net.stirdrem.overgeared.block.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.stirdrem.overgeared.block.ModBlocks;
import net.stirdrem.overgeared.block.custom.SmithingAnvil;
import net.stirdrem.overgeared.platform.Services;
import net.stirdrem.overgeared.platform.services.IPlatformHelper;
import net.stirdrem.overgeared.registry.RegistrationProvider;
import net.stirdrem.overgeared.registry.RegistryEntry;

import java.util.function.Supplier;

public class ModBlockEntities {
    public static final RegistrationProvider<BlockEntityType<?>> BLOCK_ENTITIES = RegistrationProvider.get(Registries.BLOCK_ENTITY_TYPE);

    private static RegistryEntry<BlockEntityType<SmithingAnvilBlockEntity>> smithingAnvil;
    /**
     * Shared by every smithing anvil except stone; keeps the iron anvil's old id so placed anvils keep their contents.
     * Registered with the tiered anvils by {@link ModBlocks#registerTieredAnvils()}.
     */
    public static final Supplier<BlockEntityType<SmithingAnvilBlockEntity>> SMITHING_ANVIL_BE = () -> {
        if (smithingAnvil == null) {
            throw new IllegalStateException("The smithing anvils are not registered yet");
        }
        return smithingAnvil.get();
    };
    /**
     * The stone smithing anvil's block entity. Same class as {@link #SMITHING_ANVIL_BE}; kept as its own type so stone
     * anvils in existing worlds keep their contents.
     */
    public static final RegistryEntry<BlockEntityType<SmithingAnvilBlockEntity>> STONE_SMITHING_ANVIL_BE =
            register("stone_smithing_table_be", SmithingAnvilBlockEntity::new, ModBlocks.STONE_SMITHING_ANVIL);
    public static final RegistryEntry<BlockEntityType<AlloySmelterBlockEntity>> ALLOY_FURNACE_BE =
            register("alloy_furnace_be", AlloySmelterBlockEntity::new, ModBlocks.ALLOY_FURNACE);
    public static final RegistryEntry<BlockEntityType<NetherAlloySmelterBlockEntity>> NETHER_ALLOY_FURNACE_BE =
            register("nether_alloy_furnace_be", NetherAlloySmelterBlockEntity::new, ModBlocks.NETHER_ALLOY_FURNACE);
    public static final RegistryEntry<BlockEntityType<CastFurnaceBlockEntity>> CAST_FURNACE_BE =
            register("casting_furnace_be", CastFurnaceBlockEntity::new, ModBlocks.CAST_FURNACE);

    @SafeVarargs
    private static <T extends BlockEntity> RegistryEntry<BlockEntityType<T>> register(
            String name, IPlatformHelper.BlockEntityFactory<T> factory, Supplier<? extends Block>... blocks) {
        return BLOCK_ENTITIES.register(name, () -> {
            Block[] valid = new Block[blocks.length];
            for (int i = 0; i < blocks.length; i++) valid[i] = blocks[i].get();
            return Services.PLATFORM.createBlockEntityType(factory, valid);
        });
    }

    /** Registers the block entity type of the smithing anvils; called by {@link ModBlocks#registerTieredAnvils()}. */
    public static void registerTieredAnvilBlockEntity() {
        smithingAnvil = BLOCK_ENTITIES.register("smithing_table_be", () -> Services.PLATFORM.createBlockEntityType(
                SmithingAnvilBlockEntity::new,
                ModBlocks.ANVILS.entrySet().stream()
                        .filter(entry -> !entry.getKey().isStone())
                        .map(entry -> entry.getValue().get())
                        .toArray(Block[]::new)));
    }

    /** The block entity type of a smithing anvil block. */
    public static BlockEntityType<SmithingAnvilBlockEntity> smithingAnvilTypeFor(SmithingAnvil anvil) {
        return anvil.getAnvilTier().isStone() ? STONE_SMITHING_ANVIL_BE.get() : SMITHING_ANVIL_BE.get();
    }

    /** Class-loads this registry; call from the loader entrypoint after {@link ModBlocks#init()}. */
    public static void init() {
    }
}
