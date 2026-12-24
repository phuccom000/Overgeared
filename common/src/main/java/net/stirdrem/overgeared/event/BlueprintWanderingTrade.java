package net.stirdrem.overgeared.event;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.components.BlueprintData;
import net.stirdrem.overgeared.components.ModComponents;
import net.stirdrem.overgeared.item.ToolType;
import net.stirdrem.overgeared.item.ToolTypeRegistry;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class BlueprintWanderingTrade implements VillagerTrades.ItemListing {

    private final ItemStack blueprintItem;
    private final int maxUses;
    private final int traderXp;

    public BlueprintWanderingTrade(ItemStack blueprintItem, int maxUses, int traderXp) {
        this.blueprintItem = blueprintItem;
        this.maxUses = maxUses;
        this.traderXp = traderXp;
    }

    @Override
    public @Nullable MerchantOffer getOffer(Entity entity, RandomSource random) {

        ItemStack result = blueprintItem.copy();

        BlueprintData blueprintData = result.get(ModComponents.BLUEPRINT_DATA.get());

        // Create default data if missing
        if (blueprintData == null) {
            blueprintData = new BlueprintData(
                    ForgingQuality.WELL.getDisplayName(),
                    "sword",
                    0
            );
        }

        // ---------- QUALITY ROLL ----------
        ForgingQuality quality = rollQuality(random);

        // ---------- RANDOM TOOL TYPE ----------
        List<ToolType> types = ToolTypeRegistry.getRegisteredTypesAll();

        if (!types.isEmpty()) {
            ToolType type = types.get(random.nextInt(types.size()));

            BlueprintData newData = blueprintData
                    .withQuality(quality.getDisplayName())
                    .withUses(0)
                    .withToolType(type.getId());

            result.set(ModComponents.BLUEPRINT_DATA.get(), newData);
        }

        // ---------- EMERALD PRICE BY QUALITY ----------
        ItemCost emeraldCost = getEmeraldCostForQuality(quality);

        // A cost can't exceed a stack (getCostA clamps to max stack size), so Masterwork's two
        // stacks are split across both cost slots.
        return new MerchantOffer(
                emeraldCost,
                quality == ForgingQuality.MASTER ? Optional.of(new ItemCost(Items.EMERALD, 64)) : Optional.empty(),
                result,
                maxUses,
                traderXp,
                0.05F
        );
    }

    private ForgingQuality rollQuality(RandomSource random) {
        int roll = random.nextInt(1000);

        // 0–9     → MASTER  (1%)
        // 10–249  → PERFECT (24%)
        // 250–999 → EXPERT  (75%)

        if (roll < 10) return ForgingQuality.MASTER;
        if (roll < 250) return ForgingQuality.PERFECT;
        return ForgingQuality.EXPERT;
    }

    private ItemCost getEmeraldCostForQuality(ForgingQuality quality) {
        return switch (quality) {
            case MASTER -> new ItemCost(Items.EMERALD, 64);  // + 64 as cost B = 2 stacks
            case PERFECT -> new ItemCost(Items.EMERALD, 64);  // 1 stack
            case EXPERT -> new ItemCost(Items.EMERALD, 32);  // half stack
            case POOR -> new ItemCost(Items.EMERALD, 8);
            default -> new ItemCost(Items.EMERALD, 16);
        };
    }
}
