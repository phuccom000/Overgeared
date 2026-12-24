package net.stirdrem.overgeared.util;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.stirdrem.overgeared.ForgingQuality;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.config.ServerConfigCommon;

/**
 * Shared quality rolling for loot (QualityLootModifier / QualityLootFunction) and
 * mob equipment drops (MobMixin), driven by the qualityWeight* server configs.
 */
public final class LootQualityHelper {

    private LootQualityHelper() {
    }

    /** Whether mob drops (loot tables and equipment) may roll a quality. */
    public static boolean mobDropsCanHaveQuality() {
        ServerConfigCommon config = Overgeared.getConfig();
        return config.ENABLE_LOOT_QUALITY() && config.ENABLE_MOB_DROP_QUALITY();
    }

    /** Damageable items above 1 durability (same rule as BrokenHelper) that aren't blacklisted. */
    public static boolean isEligible(ItemStack stack) {
        return !stack.isEmpty()
                && stack.isDamageableItem()
                && stack.getMaxDamage() > 1
                && !stack.is(ModTags.Items.QUALITY_BLACKLIST);
    }

    public static boolean hasQuality(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(ForgingQualityHelper.QUALITY_TAG);
    }

    /** Weighted roll using the qualityWeight* configs; POOR if all weights are zero. */
    public static ForgingQuality roll(RandomSource random) {
        ServerConfigCommon config = Overgeared.getConfig();
        ForgingQuality[] tiers = ForgingQuality.tiers();
        int[] weights = {
                Math.max(0, config.QUALITY_WEIGHT_POOR()),
                Math.max(0, config.QUALITY_WEIGHT_WELL()),
                Math.max(0, config.QUALITY_WEIGHT_EXPERT()),
                Math.max(0, config.QUALITY_WEIGHT_PERFECT()),
                Math.max(0, config.QUALITY_WEIGHT_MASTER())
        };

        int total = 0;
        for (int w : weights) total += w;
        if (total == 0) return ForgingQuality.POOR;

        int r = random.nextInt(total);
        for (int i = 0; i < tiers.length; i++) {
            r -= weights[i];
            if (r < 0) return tiers[i];
        }
        return ForgingQuality.MASTER;
    }

    /**
     * Rolls a quality onto the stack unless it already has one. Blocks that are also weapons (e.g. Farmer's Delight's
     * skillet) keep their NBT when placed and broken, and their drop passes through loot again; it must keep its quality.
     */
    public static void applyRolled(ItemStack stack, RandomSource random) {
        if (hasQuality(stack)) return;
        int oldMax = stack.getMaxDamage();
        stack.getOrCreateTag().putString(ForgingQualityHelper.QUALITY_TAG, roll(random).getDisplayName());
        keepDamageRatio(stack, oldMax);
    }

    /**
     * Loot tables and mob equipment drops damage the item before its quality is rolled. Quality changes the max
     * durability, so rescale the damage to keep the same fraction worn; otherwise it can exceed the new max.
     */
    private static void keepDamageRatio(ItemStack stack, int oldMax) {
        int damage = stack.getDamageValue();
        int newMax = stack.getMaxDamage();
        if (damage <= 0 || oldMax <= 0 || newMax == oldMax) return;
        stack.setDamageValue(scaleDamage(damage, oldMax, newMax));
    }

    /** {@code damage} out of {@code oldMax}, as the same fraction of {@code newMax}; an unbroken item stays unbroken. */
    static int scaleDamage(int damage, int oldMax, int newMax) {
        if (newMax <= 1) return 0;
        int scaled = Math.round((float) damage * newMax / oldMax);
        int limit = damage < oldMax ? newMax - 1 : newMax;
        return Mth.clamp(scaled, 0, limit);
    }
}
