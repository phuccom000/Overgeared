package net.stirdrem.overgeared.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.stirdrem.overgeared.registry.DeferredBlock;
import net.stirdrem.overgeared.registry.DeferredRegister;
import net.stirdrem.overgeared.AnvilTier;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.block.custom.*;
import net.stirdrem.overgeared.item.ModItems;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(OvergearedMod.MOD_ID);

    /** One smithing anvil per tier, in tier order. */
    public static final Map<AnvilTier, DeferredBlock<SmithingAnvil>> ANVILS = registerAnvils();

    /** The iron smithing anvil, the default tier. */
    public static final DeferredBlock<SmithingAnvil> IRON_SMITHING_ANVIL = ANVILS.get(AnvilTier.iron());

    /** The stone smithing anvil, the lowest tier. */
    public static final DeferredBlock<SmithingAnvil> STONE_SMITHING_ANVIL = ANVILS.get(AnvilTier.stone());

    public static final DeferredBlock<Block> STEEL_BLOCK = registerBlock("steel_block",
            Block::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));

    public static final DeferredBlock<BlueprintWorkbenchBlock> DRAFTING_TABLE = registerBlock("drafting_table",
            BlueprintWorkbenchBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE));

    public static final DeferredBlock<AlloySmelterBlock> ALLOY_FURNACE = registerBlock("alloy_furnace",
            AlloySmelterBlock::new, () -> BlockBehaviour.Properties
                    .ofFullCopy(Blocks.BRICKS)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 6.0F)
                    .lightLevel(litBlockEmission()));

    public static final DeferredBlock<NetherAlloySmelterBlock> NETHER_ALLOY_FURNACE = registerBlock("nether_alloy_furnace",
            NetherAlloySmelterBlock::new, () -> BlockBehaviour.Properties
                    .ofFullCopy(Blocks.NETHER_BRICKS)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 6.0F)
                    .lightLevel(litBlockEmission()));

    public static final DeferredBlock<CastingSmelterBlock> CAST_FURNACE = registerBlock("casting_furnace",
            CastingSmelterBlock::new, () -> BlockBehaviour.Properties
                    .ofFullCopy(Blocks.RED_NETHER_BRICKS)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 6.0F)
                    .lightLevel(litBlockEmission()));

    private static Map<AnvilTier, DeferredBlock<SmithingAnvil>> registerAnvils() {
        Map<AnvilTier, DeferredBlock<SmithingAnvil>> anvils = new LinkedHashMap<>();
        for (AnvilTier tier : AnvilTier.all()) {
            // The stone anvil is a block of stone with its own model; every other tier is a metal anvil
            boolean stone = tier.isStone();
            anvils.put(tier, registerBlock(tier.blockName(),
                    p -> new SmithingAnvil(tier, p, stone ? SmithingAnvil.STONE_SHAPE : SmithingAnvil.ANVIL_SHAPE),
                    () -> BlockBehaviour.Properties.ofFullCopy(stone ? Blocks.STONE : Blocks.ANVIL).noOcclusion()));
        }
        return Collections.unmodifiableMap(anvils);
    }

    /** The smithing anvil block of a tier. */
    public static SmithingAnvil anvilFor(AnvilTier tier) {
        return ANVILS.get(tier).get();
    }

    private static ToIntFunction<BlockState> litBlockEmission() {
        return (p_50763_) -> p_50763_.getValue(BlockStateProperties.LIT) ? 13 : 0;
    }

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> factory, Supplier<BlockBehaviour.Properties> properties) {
        DeferredBlock<T> toReturn = BLOCKS.registerBlock(name, factory, properties);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        ModItems.ITEMS.registerSimpleBlockItem(name, block, Item.Properties::new);
    }

    public static void register() {
        BLOCKS.register();
    }
}
