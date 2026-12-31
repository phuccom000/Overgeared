package net.stirdrem.overgeared.datagen;

import net.stirdrem.overgeared.registry.RegistryEntry;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.data.BlockTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.block.ModBlocks;
import net.stirdrem.overgeared.util.ModTags;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModBlockTagGenerator extends BlockTagsProvider {
    public ModBlockTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, Overgeared.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider pProvider) {
        this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(ModBlocks.STEEL_BLOCK.get(),
                        ModBlocks.STONE_SMITHING_ANVIL.get(),
                        ModBlocks.ALLOY_FURNACE.get(),
                        ModBlocks.NETHER_ALLOY_FURNACE.get()
                )
                .add(ModBlocks.ANVILS.entrySet().stream().filter(e -> !e.getKey().isStone()).map(e -> e.getValue().get()).toArray(Block[]::new));

        this.tag(BlockTags.MINEABLE_WITH_AXE).add(ModBlocks.DRAFTING_TABLE.get());

        this.tag(ModTags.Blocks.SMITHING_ANVIL)
                .add(ModBlocks.STONE_SMITHING_ANVIL.get())
                .add(ModBlocks.ANVILS.entrySet().stream().filter(e -> !e.getKey().isStone()).map(e -> e.getValue().get()).toArray(Block[]::new));
        this.tag(ModTags.Blocks.NEEDS_STEEL_TOOL)
                .add(
                        Blocks.OBSIDIAN,
                        Blocks.CRYING_OBSIDIAN
                );
        this.tag(ModTags.Blocks.NEEDS_COPPER_TOOL)
                .add(
                        Blocks.RAW_IRON_BLOCK,
                        Blocks.IRON_ORE,
                        Blocks.DEEPSLATE_IRON_ORE,
                        Blocks.IRON_BLOCK
                );
        this.tag(BlockTags.NEEDS_DIAMOND_TOOL)
                .add(Blocks.NETHERITE_BLOCK,
                        Blocks.RESPAWN_ANCHOR,
                        Blocks.ANCIENT_DEBRIS)
                .replace(true);
        this.tag(BlockTags.NEEDS_IRON_TOOL)
                .remove(Blocks.RAW_IRON_BLOCK,
                        Blocks.IRON_ORE,
                        Blocks.DEEPSLATE_IRON_ORE,
                        Blocks.IRON_BLOCK)
                .addTag(ModTags.Blocks.NEEDS_COPPER_TOOL);

        this.tag(BlockTags.create(ResourceLocation.tryBuild("forge", "storage_blocks/steel")))
                .add(ModBlocks.STEEL_BLOCK.get());
        this.tag(ModTags.Blocks.STONE_ANVIL_BASES)
                .add(Blocks.STONE
                );
        this.tag(ModTags.Blocks.IRON_ANVIL_BASES)
                .add(Blocks.ANVIL
                );


    }
}