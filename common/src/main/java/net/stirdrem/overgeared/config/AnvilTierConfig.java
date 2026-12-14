package net.stirdrem.overgeared.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.stirdrem.overgeared.AnvilTier;
import net.stirdrem.overgeared.Overgeared;
import net.stirdrem.overgeared.platform.Services;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the smithing anvil tiers from {@code config/overgeared-anvil-tiers.json}. Tiers are registered as blocks,
 * so the list is read once at startup and must match between client and server.
 * <pre>
 * [
 *   {"id": "stone", "blueprint": false, "max_uses": 64, "fall_block": "minecraft:cobblestone"},
 *   {"id": "iron"},
 *   {"id": "tier_a", "aliases": ["above_a"], "enabled": false},
 *   {"id": "mythril", "hammer_tag": "overgeared:mythril_smithing_hammers", "base_tag": "overgeared:mythril_anvil_bases"}
 * ]
 * </pre>
 * {@code blueprint} (default true, false for stone) controls whether the anvil has a blueprint slot.
 * {@code max_uses} (default 0, 64 for stone) is how many crafts the anvil lasts; 0 means forever.
 * {@code fall_block} (default none, cobblestone for stone) is the block the anvil turns into when it lands after
 * falling; an empty string means it lands as itself.
 */
public final class AnvilTierConfig {
    public static final String FILE = Overgeared.MOD_ID + "-anvil-tiers.json";
    /**
     * The main config files, which had the enableTierA/enableTierB options in earlier versions, and the stone anvil's
     * max_uses/enableAnvilToStone options before they moved into the tier file.
     */
    private static final List<String> OLD_CONFIG_FILES = List.of(Overgeared.MOD_ID + "-common.toml", Overgeared.MOD_ID + "-server.json");
    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private AnvilTierConfig() {
    }

    /**
     * Writes the default tier file if there is none, or adds the stone tier's {@code max_uses}/{@code fall_block} to
     * one that predates them. Call first thing in the mod entrypoint: both take old options from the main config,
     * which the loader drops once it loads that config.
     */
    public static synchronized void createDefaultFileIfMissing() {
        Path configDir = Services.PLATFORM.getConfigDir();
        Path file = configDir.resolve(FILE);
        if (Files.notExists(file)) {
            write(file, defaults(configDir));
        } else {
            migrateStoneSettings(file, readOldConfig(configDir));
        }
    }

    /** Fills in the stone tier's breaking settings from the old main config if the tier file has neither. */
    private static void migrateStoneSettings(Path file, String oldConfig) {
        try {
            JsonArray array = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement element : array) {
                JsonObject obj = element.getAsJsonObject();
                if (obj.has("id") && AnvilTier.STONE_ID.equals(obj.get("id").getAsString())
                        && !obj.has("max_uses") && !obj.has("fall_block")) {
                    AnvilTier.Definition stone = new AnvilTier.Definition(AnvilTier.STONE_ID);
                    applyOldStoneSettings(stone, oldConfig);
                    // Always written, so a disabled setting isn't migrated again on the next start
                    obj.addProperty("max_uses", stone.maxUses);
                    obj.addProperty("fall_block", stone.fallBlock != null ? stone.fallBlock.toString() : "");
                    Files.writeString(file, GSON.toJson(array), StandardCharsets.UTF_8);
                    return;
                }
            }
        } catch (Exception e) {
            Overgeared.LOGGER.error("Could not update {} with the stone anvil settings", file.getFileName(), e);
        }
    }

    /** Stone's breaking settings used to be the {@code max_uses} and {@code enableAnvilToStone} main config options. */
    private static void applyOldStoneSettings(AnvilTier.Definition stone, String oldConfig) {
        // Matches "name = value" (Forge TOML) and "\"name\": value" (Fabric JSON)
        Matcher maxUses = Pattern.compile("\\bmax_uses\"?\\s*[=:]\\s*(\\d+)").matcher(oldConfig);
        if (maxUses.find()) {
            stone.maxUses = Integer.parseInt(maxUses.group(1));
        }
        if (Pattern.compile("\\benableAnvilToStone\"?\\s*[=:]\\s*false").matcher(oldConfig).find()) {
            stone.fallBlock = null;
        }
    }

    /** Reads the tiers and hands them to {@link AnvilTier#setTiers}; called by {@link AnvilTier#all()}. */
    public static synchronized void load() {
        createDefaultFileIfMissing();
        List<AnvilTier.Definition> tiers = read(Services.PLATFORM.getConfigDir().resolve(FILE));

        Services.PLATFORM.modifyAnvilTiers(tiers);
        tiers = validate(tiers);
        AnvilTier.setTiers(tiers);
        Overgeared.LOGGER.info("Anvil tiers: {}", tiers.stream().map(t -> t.id).toList());
    }

    private static List<AnvilTier.Definition> read(Path file) {
        try {
            JsonArray array = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonArray();
            List<AnvilTier.Definition> tiers = new ArrayList<>();
            for (JsonElement element : array) {
                JsonObject obj = element.getAsJsonObject();
                AnvilTier.Definition def = new AnvilTier.Definition(obj.get("id").getAsString());
                if (obj.has("aliases")) {
                    obj.getAsJsonArray("aliases").forEach(a -> def.aliases.add(a.getAsString()));
                }
                if (obj.has("enabled")) def.enabled = obj.get("enabled").getAsBoolean();
                if (obj.has("hammer_tag")) def.hammerTag = parseTag(obj, "hammer_tag");
                if (obj.has("base_tag")) def.baseTag = parseTag(obj, "base_tag");
                if (obj.has("blueprint")) def.blueprint = obj.get("blueprint").getAsBoolean();
                if (obj.has("max_uses")) def.maxUses = obj.get("max_uses").getAsInt();
                if (obj.has("fall_block")) def.fallBlock = parseBlock(obj.get("fall_block").getAsString());
                tiers.add(def);
            }
            return tiers;
        } catch (Exception e) {
            Overgeared.LOGGER.error("Could not read {}, using the default anvil tiers", file.getFileName(), e);
            return defaults(null);
        }
    }

    @Nullable
    private static ResourceLocation parseBlock(String value) {
        if (value.isBlank()) return null;
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            throw new IllegalArgumentException("Invalid fall_block '" + value + "'");
        }
        return id;
    }

    private static ResourceLocation parseTag(JsonObject obj, String key) {
        String value = obj.get(key).getAsString();
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            throw new IllegalArgumentException("Invalid " + key + " '" + value + "'");
        }
        return id;
    }

    /** Drops invalid and duplicate tiers and makes sure the stone and iron tiers exist. */
    private static List<AnvilTier.Definition> validate(List<AnvilTier.Definition> tiers) {
        List<AnvilTier.Definition> valid = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (AnvilTier.Definition def : tiers) {
            if (def.id == null || !ID.matcher(def.id).matches()) {
                Overgeared.LOGGER.error("Skipping anvil tier with invalid id '{}' (use a-z, 0-9 and _)", def.id);
            } else if (!names.add(def.id)) {
                Overgeared.LOGGER.error("Skipping duplicate anvil tier '{}'", def.id);
            } else {
                def.aliases.removeIf(alias -> !names.add(alias.toLowerCase(Locale.ROOT)));
                valid.add(def);
            }
        }
        // Stone and iron have their own blocks and are used as recipe defaults, so they cannot be removed (only disabled)
        if (valid.stream().noneMatch(def -> def.id.equals(AnvilTier.IRON_ID))) {
            Overgeared.LOGGER.warn("Anvil tier 'iron' is required; adding it as the lowest tier");
            valid.add(0, new AnvilTier.Definition(AnvilTier.IRON_ID));
        }
        if (valid.stream().noneMatch(def -> def.id.equals(AnvilTier.STONE_ID))) {
            Overgeared.LOGGER.warn("Anvil tier 'stone' is required; adding it as the lowest tier");
            valid.add(0, new AnvilTier.Definition(AnvilTier.STONE_ID));
        }
        return valid;
    }

    /** The text of the main config, or an empty string if there is none. */
    private static String readOldConfig(@Nullable Path configDir) {
        if (configDir != null) {
            for (String name : OLD_CONFIG_FILES) {
                Path oldFile = configDir.resolve(name);
                if (Files.exists(oldFile)) {
                    try {
                        return Files.readString(oldFile, StandardCharsets.UTF_8);
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        return "";
    }

    /**
     * The tiers of earlier versions. If {@code configDir} has an old main config, its
     * {@code enableTierA}/{@code enableTierB} options decide whether those tiers start enabled, and its stone anvil
     * options supply the stone tier's {@code max_uses} and {@code fall_block}.
     */
    private static List<AnvilTier.Definition> defaults(@Nullable Path configDir) {
        String old = readOldConfig(configDir);
        AnvilTier.Definition stone = new AnvilTier.Definition(AnvilTier.STONE_ID);
        applyOldStoneSettings(stone, old);
        AnvilTier.Definition iron = new AnvilTier.Definition(AnvilTier.IRON_ID);
        AnvilTier.Definition tierA = new AnvilTier.Definition("tier_a");
        tierA.aliases.add("above_a");
        tierA.enabled = isOldOptionOn(old, "enableTierA");
        AnvilTier.Definition tierB = new AnvilTier.Definition("tier_b");
        tierB.aliases.add("above_b");
        tierB.enabled = isOldOptionOn(old, "enableTierB");
        return new ArrayList<>(List.of(stone, iron, tierA, tierB));
    }

    /** Matches {@code name = true} (Forge TOML) and {@code "name": true} (Fabric JSON). */
    private static boolean isOldOptionOn(String config, String name) {
        return Pattern.compile("\\b" + name + "\"?\\s*[=:]\\s*true").matcher(config).find();
    }

    private static void write(Path file, List<AnvilTier.Definition> tiers) {
        JsonArray array = new JsonArray();
        for (AnvilTier.Definition def : tiers) {
            JsonObject obj = new JsonObject();
            obj.addProperty("id", def.id);
            if (!def.aliases.isEmpty()) {
                JsonArray aliases = new JsonArray();
                def.aliases.forEach(aliases::add);
                obj.add("aliases", aliases);
            }
            obj.addProperty("enabled", def.enabled);
            obj.addProperty("blueprint", def.blueprint);
            // Always written for stone, so a disabled setting isn't migrated again on the next start
            boolean stone = def.id.equals(AnvilTier.STONE_ID);
            if (def.maxUses > 0 || stone) obj.addProperty("max_uses", def.maxUses);
            if (def.fallBlock != null || stone) obj.addProperty("fall_block", def.fallBlock != null ? def.fallBlock.toString() : "");
            if (def.hammerTag != null) obj.addProperty("hammer_tag", def.hammerTag.toString());
            if (def.baseTag != null) obj.addProperty("base_tag", def.baseTag.toString());
            array.add(obj);
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(array), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Overgeared.LOGGER.error("Could not write {}", file.getFileName(), e);
        }
    }
}
