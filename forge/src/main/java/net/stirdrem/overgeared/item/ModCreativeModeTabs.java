package net.stirdrem.overgeared.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.AnvilTier;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.block.ModBlocks;
import net.stirdrem.overgeared.compat.vanillabackport.VanillaBackportCompat;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Overgeared.MOD_ID);

    public static final RegistryObject<CreativeModeTab> OVERGEARED_TAB = CREATIVE_MODE_TABS.register("overgeared_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.IRON_TONGS.get()))
                    .title(Component.translatable("creativetab.overgeared_tab"))
                    .displayItems((pParameters, pOutput) -> {
                        // General materials/tools
                        pOutput.accept(ModItems.CRUDE_STEEL.get());
                        pOutput.accept(ModItems.HEATED_CRUDE_STEEL.get());
                        pOutput.accept(ModItems.ROCK.get());
                        pOutput.accept(ModItems.COPPER_NUGGET.get());
                        pOutput.accept(ModItems.STEEL_INGOT.get());
                        pOutput.accept(ModItems.STEEL_NUGGET.get());
                        pOutput.accept(ModItems.IRON_ARROW_HEAD.get());
                        pOutput.accept(ModItems.STEEL_ARROW_HEAD.get());
                        pOutput.accept(ModItems.DIAMOND_SHARD.get());
                        pOutput.accept(ModItems.IRON_UPGRADE_ARROW.get());
                        pOutput.accept(ModItems.STEEL_UPGRADE_ARROW.get());
                        pOutput.accept(ModItems.DIAMOND_UPGRADE_ARROW.get());
                        pOutput.accept(ModItems.HEATED_COPPER_INGOT.get());
                        pOutput.accept(ModItems.HEATED_IRON_INGOT.get());
                        pOutput.accept(ModItems.HEATED_SILVER_INGOT.get());
                        pOutput.accept(ModItems.HEATED_STEEL_INGOT.get());
                        pOutput.accept(ModItems.NETHERITE_ALLOY.get());
                        pOutput.accept(ModItems.HEATED_NETHERITE_ALLOY.get());
                        pOutput.accept(ModItems.COPPER_PLATE.get());
                        pOutput.accept(ModItems.IRON_PLATE.get());
                        pOutput.accept(ModItems.STEEL_PLATE.get());
                        pOutput.accept(ModItems.IRON_TONG.get());
                        pOutput.accept(ModItems.STEEL_TONG.get());
                        pOutput.accept(ModItems.WOODEN_TONGS.get());
                        pOutput.accept(ModItems.IRON_TONGS.get());
                        pOutput.accept(ModItems.STEEL_TONGS.get());
                        pOutput.accept(ModItems.STONE_HAMMER_HEAD.get());
                        pOutput.accept(ModItems.COPPER_HAMMER_HEAD.get());
                        pOutput.accept(ModItems.STEEL_HAMMER_HEAD.get());
                        pOutput.accept(ModItems.COPPER_SMITHING_HAMMER.get());
                        pOutput.accept(ModItems.SMITHING_HAMMER.get());
                        pOutput.accept(ModItems.EMPTY_BLUEPRINT.get());
                        pOutput.accept(ModItems.BLUEPRINT.get());
                        pOutput.accept(ModItems.DIAMOND_UPGRADE_SMITHING_TEMPLATE.get());
                        pOutput.accept(ModItems.UNFIRED_TOOL_CAST.get());
                        pOutput.accept(ModItems.CLAY_TOOL_CAST.get());
                        pOutput.accept(ModItems.NETHER_TOOL_CAST.get());
                        //pOutput.accept(ModItems.WOODEN_BUCKET.get());
                        pOutput.accept(ModItems.COPPER_HELMET.get());
                        pOutput.accept(ModItems.COPPER_CHESTPLATE.get());
                        pOutput.accept(ModItems.COPPER_LEGGINGS.get());
                        pOutput.accept(ModItems.COPPER_BOOTS.get());

                        pOutput.accept(ModItems.STEEL_HELMET.get());
                        pOutput.accept(ModItems.STEEL_CHESTPLATE.get());
                        pOutput.accept(ModItems.STEEL_LEGGINGS.get());
                        pOutput.accept(ModItems.STEEL_BOOTS.get());

                        pOutput.accept(ModItems.COPPER_SWORD.get());
                        pOutput.accept(ModItems.COPPER_PICKAXE.get());
                        pOutput.accept(ModItems.COPPER_AXE.get());
                        pOutput.accept(ModItems.COPPER_SHOVEL.get());
                        pOutput.accept(ModItems.COPPER_HOE.get());

                        pOutput.accept(ModItems.STEEL_SWORD.get());
                        pOutput.accept(ModItems.STEEL_PICKAXE.get());
                        pOutput.accept(ModItems.STEEL_AXE.get());
                        pOutput.accept(ModItems.STEEL_SHOVEL.get());
                        pOutput.accept(ModItems.STEEL_HOE.get());
                        if (ModItems.STEEL_SPEAR != null) pOutput.accept(ModItems.STEEL_SPEAR.get());

                        // === STONE ===
                        pOutput.accept(ModItems.STONE_SWORD_BLADE.get());
                        pOutput.accept(ModItems.STONE_PICKAXE_HEAD.get());
                        pOutput.accept(ModItems.STONE_AXE_HEAD.get());
                        pOutput.accept(ModItems.STONE_SHOVEL_HEAD.get());
                        pOutput.accept(ModItems.STONE_HOE_HEAD.get());
                        if (VanillaBackportCompat.LOADED) pOutput.accept(ModItems.STONE_SPEAR_HEAD.get());

                        // === COPPER ===
                        pOutput.accept(ModItems.COPPER_SWORD_BLADE.get());
                        pOutput.accept(ModItems.COPPER_PICKAXE_HEAD.get());
                        pOutput.accept(ModItems.COPPER_AXE_HEAD.get());
                        pOutput.accept(ModItems.COPPER_SHOVEL_HEAD.get());
                        pOutput.accept(ModItems.COPPER_HOE_HEAD.get());
                        if (VanillaBackportCompat.LOADED) pOutput.accept(ModItems.COPPER_SPEAR_HEAD.get());

                        // === IRON ===
                        pOutput.accept(ModItems.IRON_SWORD_BLADE.get());
                        pOutput.accept(ModItems.IRON_PICKAXE_HEAD.get());
                        pOutput.accept(ModItems.IRON_AXE_HEAD.get());
                        pOutput.accept(ModItems.IRON_SHOVEL_HEAD.get());
                        pOutput.accept(ModItems.IRON_HOE_HEAD.get());
                        if (VanillaBackportCompat.LOADED) pOutput.accept(ModItems.IRON_SPEAR_HEAD.get());

                        // === GOLD ===
                        pOutput.accept(ModItems.GOLDEN_SWORD_BLADE.get());
                        pOutput.accept(ModItems.GOLDEN_PICKAXE_HEAD.get());
                        pOutput.accept(ModItems.GOLDEN_AXE_HEAD.get());
                        pOutput.accept(ModItems.GOLDEN_SHOVEL_HEAD.get());
                        pOutput.accept(ModItems.GOLDEN_HOE_HEAD.get());
                        if (VanillaBackportCompat.LOADED) pOutput.accept(ModItems.GOLDEN_SPEAR_HEAD.get());

                        // === STEEL ===
                        pOutput.accept(ModItems.STEEL_SWORD_BLADE.get());
                        pOutput.accept(ModItems.STEEL_PICKAXE_HEAD.get());
                        pOutput.accept(ModItems.STEEL_AXE_HEAD.get());
                        pOutput.accept(ModItems.STEEL_SHOVEL_HEAD.get());
                        pOutput.accept(ModItems.STEEL_HOE_HEAD.get());
                        if (VanillaBackportCompat.LOADED) pOutput.accept(ModItems.STEEL_SPEAR_HEAD.get());

                        // === DIAMOND ===
                       /* pOutput.accept(ModItems.DIAMOND_SWORD_BLADE.get());
                        pOutput.accept(ModItems.DIAMOND_PICKAXE_HEAD.get());
                        pOutput.accept(ModItems.DIAMOND_AXE_HEAD.get());
                        pOutput.accept(ModItems.DIAMOND_SHOVEL_HEAD.get());
                        pOutput.accept(ModItems.DIAMOND_HOE_HEAD.get());
*/
                        for (AnvilTier tier : AnvilTier.all()) {
                            if (tier.isEnabled()) pOutput.accept(ModBlocks.anvilFor(tier));
                        }
                        pOutput.accept(ModBlocks.STEEL_BLOCK.get());
                        pOutput.accept(ModBlocks.DRAFTING_TABLE.get());
                        pOutput.accept(ModBlocks.ALLOY_FURNACE.get());
                        pOutput.accept(ModBlocks.NETHER_ALLOY_FURNACE.get());
                        pOutput.accept(ModBlocks.CAST_FURNACE.get());

                    })
                    .build());
    public static final RegistryObject<CreativeModeTab> LINGERING_ARROWS_TAB =
            CREATIVE_MODE_TABS.register("lingering_arrows_tab",
                    () -> CreativeModeTab.builder()
                            .icon(() -> new ItemStack(Blocks.FLETCHING_TABLE))
                            .title(Component.translatable("creativetab.overgeared.lingering_arrows_tab"))
                            .displayItems((parameters, output) -> {
                                // Only add items if the config allows it
                                if (!Overgeared.getConfig().ENABLE_FLETCHING_RECIPES()) return;

                                output.accept(Items.ARROW);
                                output.accept(ModItems.IRON_UPGRADE_ARROW.get());
                                output.accept(ModItems.STEEL_UPGRADE_ARROW.get());
                                output.accept(ModItems.DIAMOND_UPGRADE_ARROW.get());

                                for (Potion potion : ForgeRegistries.POTIONS) {
                                    if (potion == Potions.EMPTY) continue;

                                    ItemStack arrow = new ItemStack(Items.TIPPED_ARROW);
                                    arrow.getOrCreateTag().putString("Potion", ForgeRegistries.POTIONS.getKey(potion).toString());
                                    output.accept(arrow);
                                }

                                for (Potion potion : ForgeRegistries.POTIONS) {
                                    if (potion == Potions.EMPTY) continue;

                                    ItemStack arrow = new ItemStack(ModItems.LINGERING_ARROW.get());
                                    arrow.getOrCreateTag().putString("Potion", ForgeRegistries.POTIONS.getKey(potion).toString());
                                    output.accept(arrow);
                                }

                                for (Potion potion : ForgeRegistries.POTIONS) {
                                    if (potion == Potions.EMPTY) continue;

                                    ItemStack iron = new ItemStack(ModItems.IRON_UPGRADE_ARROW.get());
                                    iron.getOrCreateTag().putString("Potion", ForgeRegistries.POTIONS.getKey(potion).toString());
                                    output.accept(iron);

                                    ItemStack ironLingering = iron.copy();
                                    ironLingering.getOrCreateTag().putBoolean("LingeringPotion", true);
                                    output.accept(ironLingering);
                                }

                                for (Potion potion : ForgeRegistries.POTIONS) {
                                    if (potion == Potions.EMPTY) continue;

                                    ItemStack steel = new ItemStack(ModItems.STEEL_UPGRADE_ARROW.get());
                                    steel.getOrCreateTag().putString("Potion", ForgeRegistries.POTIONS.getKey(potion).toString());
                                    output.accept(steel);

                                    ItemStack steelLingering = steel.copy();
                                    steelLingering.getOrCreateTag().putBoolean("LingeringPotion", true);
                                    output.accept(steelLingering);
                                }

                                for (Potion potion : ForgeRegistries.POTIONS) {
                                    if (potion == Potions.EMPTY) continue;

                                    ItemStack diamond = new ItemStack(ModItems.DIAMOND_UPGRADE_ARROW.get());
                                    diamond.getOrCreateTag().putString("Potion", ForgeRegistries.POTIONS.getKey(potion).toString());
                                    output.accept(diamond);

                                    ItemStack diamondLingering = diamond.copy();
                                    diamondLingering.getOrCreateTag().putBoolean("LingeringPotion", true);
                                    output.accept(diamondLingering);
                                }
                            })
                            .build());

    public static final RegistryObject<CreativeModeTab> BLUEPRINT_TAB = CREATIVE_MODE_TABS.register("blueprint_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.BLUEPRINT.get()))
                    .title(Component.translatable("creativetab.overgeared.blueprint_tab"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.EMPTY_BLUEPRINT.get());
                        // === Blueprint Variants ===
                        for (ToolType toolType : ToolTypeRegistry.getRegisteredTypesAll()) {
                            for (ForgingQuality quality : ForgingQuality.tiers()) {
                                ItemStack blueprint = new ItemStack(ModItems.BLUEPRINT.get());
                                CompoundTag tag = blueprint.getOrCreateTag();

                                tag.putString("ToolType", toolType.getId());
                                tag.putString("Quality", quality.name());
                                tag.putInt("Uses", 0);

                                blueprint.setTag(tag);
                                output.accept(blueprint);
                            }
                        }
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
