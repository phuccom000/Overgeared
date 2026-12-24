package net.stirdrem.overgeared.loot;

import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.stirdrem.overgeared.item.ModItems;

import java.util.Set;

public class ModLootModifiers {
    private static final ResourceLocation JUNGLE_TEMPLE_DISPENSER = new ResourceLocation("minecraft", "chests/jungle_temple_dispenser");

    private static final Set<ResourceLocation> RARE_CHESTS = Set.of(
            new ResourceLocation("minecraft", "chests/stronghold_corridor"),
            new ResourceLocation("minecraft", "chests/stronghold_crossing"),
            new ResourceLocation("minecraft", "chests/stronghold_library"),
            new ResourceLocation("minecraft", "chests/desert_pyramid"),
            new ResourceLocation("minecraft", "chests/shipwreck_treasure"),
            new ResourceLocation("minecraft", "chests/woodland_mansion"),
            new ResourceLocation("minecraft", "chests/jungle_temple"),
            new ResourceLocation("minecraft", "chests/ancient_city"),
            new ResourceLocation("minecraft", "chests/pillager_outpost"),
            new ResourceLocation("minecraft", "chests/buried_treasure"));

    private static final Set<ResourceLocation> COMMON_CHESTS = Set.of(
            new ResourceLocation("minecraft", "chests/abandoned_mineshaft"),
            new ResourceLocation("minecraft", "chests/simple_dungeon"));

    public static void register() {
        LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
            tableBuilder.apply(QualityLootFunction.INSTANCE);

            // Same chances as Forge's global loot modifiers (ModGlobalLootModifiersProvider), one independent roll each
            if (RARE_CHESTS.contains(id)) {
                addChance(tableBuilder, ModItems.STEEL_INGOT.get(), 0.75f);
                addChance(tableBuilder, ModItems.DIAMOND_UPGRADE_SMITHING_TEMPLATE.get(), 0.5f);
            } else if (COMMON_CHESTS.contains(id)) {
                addChance(tableBuilder, ModItems.STEEL_INGOT.get(), 0.5f);
                addChance(tableBuilder, ModItems.STEEL_INGOT.get(), 0.35f);
                addChance(tableBuilder, ModItems.DIAMOND_UPGRADE_SMITHING_TEMPLATE.get(), 0.15f);
            } else if (JUNGLE_TEMPLE_DISPENSER.equals(id)) {
                addChance(tableBuilder, ModItems.IRON_UPGRADE_ARROW.get(), 0.5f);
            }
        });
    }

    private static void addChance(LootTable.Builder tableBuilder, Item item, float chance) {
        tableBuilder.withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(item))
                .when(LootItemRandomChanceCondition.randomChance(chance)));
    }
}
