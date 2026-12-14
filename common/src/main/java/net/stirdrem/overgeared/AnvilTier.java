package net.stirdrem.overgeared;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.stirdrem.overgeared.config.AnvilTierConfig;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A smithing anvil tier, read from {@code config/overgeared-anvil-tiers.json} (and KubeJS startup scripts), lowest first.
 * Each tier gets its own {@code overgeared:<id>_smithing_anvil} block. The {@code stone} and {@code iron} tiers
 * always exist.
 */
public final class AnvilTier {
    public static final String STONE_ID = "stone";
    public static final String IRON_ID = "iron";
    /** Defaults of the stone tier. */
    public static final int STONE_MAX_USES = 64;
    public static final ResourceLocation STONE_FALL_BLOCK = new ResourceLocation("minecraft", "cobblestone");

    private static final Map<String, AnvilTier> BY_NAME = new LinkedHashMap<>();
    private static List<AnvilTier> all;

    private final String id;
    private final int order;
    private final List<String> aliases;
    private final boolean enabled;
    private final TagKey<Item> hammerTag;
    private final TagKey<Block> baseTag;
    private final boolean blueprint;
    private final int maxUses;
    @Nullable
    private final ResourceLocation fallBlock;

    private AnvilTier(String id, int order, List<String> aliases, boolean enabled,
                      TagKey<Item> hammerTag, TagKey<Block> baseTag, boolean blueprint,
                      int maxUses, @Nullable ResourceLocation fallBlock) {
        this.id = id;
        this.order = order;
        this.aliases = List.copyOf(aliases);
        this.enabled = enabled;
        this.hammerTag = hammerTag;
        this.baseTag = baseTag;
        this.blueprint = blueprint;
        this.maxUses = maxUses;
        this.fallBlock = fallBlock;
    }

    /** Sets the configured tiers, lowest first. Called once, by {@link AnvilTierConfig}. */
    public static synchronized void setTiers(List<Definition> definitions) {
        if (all != null) {
            throw new IllegalStateException("Anvil tiers are already set");
        }
        BY_NAME.clear();
        List<AnvilTier> tiers = new ArrayList<>();
        int order = 0;
        for (Definition def : definitions) {
            AnvilTier tier = new AnvilTier(def.id, order++, def.aliases, def.enabled,
                    TagKey.create(Registries.ITEM, def.hammerTag != null ? def.hammerTag : Overgeared.id(def.id + "_smithing_hammers")),
                    TagKey.create(Registries.BLOCK, def.baseTag != null ? def.baseTag : Overgeared.id(def.id + "_anvil_bases")),
                    def.blueprint, Math.max(0, def.maxUses), def.fallBlock);
            tiers.add(tier);
            BY_NAME.put(tier.id, tier);
            for (String alias : tier.aliases) {
                BY_NAME.putIfAbsent(alias.toLowerCase(Locale.ROOT), tier);
            }
        }
        all = Collections.unmodifiableList(tiers);
    }

    /** All tiers, lowest first. The first call reads the tier config. */
    public static List<AnvilTier> all() {
        if (all == null) {
            AnvilTierConfig.load();
        }
        return all;
    }

    /** The stone tier; always present. */
    public static AnvilTier stone() {
        return byName(STONE_ID);
    }

    /** The default tier of forging recipes; always present. */
    public static AnvilTier iron() {
        return byName(IRON_ID);
    }

    /** Looks a tier up by id or alias, ignoring case. */
    @Nullable
    public static AnvilTier fromDisplayName(@Nullable String name) {
        return name == null ? null : byName(name.toLowerCase(Locale.ROOT));
    }

    private static AnvilTier byName(String name) {
        all();
        return BY_NAME.get(name);
    }

    public String id() {
        return id;
    }

    public String getDisplayName() {
        return id;
    }

    public String getLang() {
        return "gui.overgeared.tier." + id;
    }

    /** The tier's translated name, or its id if no translation exists. */
    public Component displayName() {
        return Component.translatableWithFallback(getLang(), id);
    }

    public List<String> aliases() {
        return aliases;
    }

    /** Disabled tiers are still registered, but hidden from creative tabs and recipe viewers and cannot be built. */
    public boolean isEnabled() {
        return enabled;
    }

    public TagKey<Item> hammerTag() {
        return hammerTag;
    }

    public TagKey<Block> baseTag() {
        return baseTag;
    }

    /** Whether anvils of this tier have a blueprint slot (and forge with blueprints, if blueprint forging is on). */
    public boolean hasBlueprint() {
        return blueprint;
    }

    /** Crafts before the anvil breaks; 0 means it never breaks. */
    public int maxUses() {
        return maxUses;
    }

    /**
     * The block a falling anvil of this tier turns into when it lands (and drops if it breaks mid-fall),
     * or null if it lands as itself.
     */
    @Nullable
    public Block fallBlock() {
        if (fallBlock == null) return null;
        Block block = BuiltInRegistries.BLOCK.get(fallBlock);
        return block == Blocks.AIR ? null : block;
    }

    public boolean isStone() {
        return id.equals(STONE_ID);
    }

    public String blockName() {
        return id + "_smithing_anvil";
    }

    /** @return true if this tier is higher than {@code other} */
    public boolean isEqualOrLowerThan(AnvilTier other) {
        return this.order > other.order;
    }

    public boolean isAtLeast(AnvilTier other) {
        return this.order >= other.order;
    }

    @Override
    public String toString() {
        return id;
    }

    /** A tier as read from config, before it gets its place in the order. */
    public static final class Definition {
        public final String id;
        public final List<String> aliases = new ArrayList<>();
        public boolean enabled = true;
        @Nullable
        public ResourceLocation hammerTag;
        @Nullable
        public ResourceLocation baseTag;
        public boolean blueprint;
        /** Crafts before the anvil breaks; 0 means it never breaks. */
        public int maxUses;
        /** The block the anvil turns into when it lands after falling; null to land as itself. */
        @Nullable
        public ResourceLocation fallBlock;

        public Definition(String id) {
            this.id = id;
            boolean stone = STONE_ID.equals(id);
            this.blueprint = !stone;
            this.maxUses = stone ? STONE_MAX_USES : 0;
            this.fallBlock = stone ? STONE_FALL_BLOCK : null;
        }
    }
}
