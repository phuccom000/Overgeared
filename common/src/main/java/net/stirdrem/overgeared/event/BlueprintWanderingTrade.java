package net.stirdrem.overgeared.event;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.item.ToolType;
import net.stirdrem.overgeared.item.ToolTypeRegistry;
import org.jetbrains.annotations.Nullable;

import java.util.List;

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
        CompoundTag tag = result.getOrCreateTag();

        ForgingQuality quality = rollQuality(random);

        tag.putString("Quality", quality.name());
        tag.putInt("Uses", 0);

        // ---------- RANDOM TOOL TYPE ----------
        List<ToolType> types = ToolTypeRegistry.getRegisteredTypesAll();
        if (!types.isEmpty()) {
            ToolType type = types.get(random.nextInt(types.size()));
            tag.putString("ToolType", type.getId());
        }

        // ---------- EMERALD PRICE BY QUALITY ----------
        ItemStack emeraldCost = getEmeraldCostForQuality(quality);

        // A cost can't exceed a stack (getCostA clamps to max stack size), so Masterwork's two
        // stacks are split across both cost slots.
        return new MerchantOffer(
                emeraldCost,          // Cost A (emeralds)
                quality == ForgingQuality.MASTER ? new ItemStack(Items.EMERALD, 64) : ItemStack.EMPTY, // Cost B
                result,               // Result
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

    private ItemStack getEmeraldCostForQuality(ForgingQuality quality) {
        return switch (quality) {
            case MASTER -> new ItemStack(Items.EMERALD, 64);  // + 64 as cost B = 2 stacks
            case PERFECT -> new ItemStack(Items.EMERALD, 64);  // 1 stack
            case EXPERT -> new ItemStack(Items.EMERALD, 32);  // half stack
            case WELL -> new ItemStack(Items.EMERALD, 16);
            case POOR, NONE -> new ItemStack(Items.EMERALD, 8);
        };
    }
}
