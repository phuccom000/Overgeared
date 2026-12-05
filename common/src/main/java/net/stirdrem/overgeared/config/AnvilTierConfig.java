package net.stirdrem.overgeared.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.stirdrem.overgeared.AnvilTier;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.platform.Services;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
    public static final String FILE = OvergearedMod.MOD_ID + "-anvil-tiers.json";
    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private AnvilTierConfig() {
    }

    public static void load(Path configDir) {
        Path file = configDir.resolve(FILE);
        String oldCommon = readOldCommonConfig(configDir.resolve(ModConfigs.COMMON_FILE));
        List<AnvilTier.Definition> tiers;
        if (Files.notExists(file)) {
            tiers = defaults(oldCommon);
            write(file, tiers);
        } else {
            boolean[] migrated = {false};
            tiers = read(file, oldCommon, migrated);
            if (migrated[0]) {
                write(file, tiers);
            }
        }

        Services.PLATFORM.modifyAnvilTiers(tiers);
        tiers = validate(tiers);
        AnvilTier.setTiers(tiers);
        OvergearedMod.LOGGER.info("Anvil tiers: {}", tiers.stream().map(t -> t.id).toList());
    }

    /**
     * @param oldCommon the old common config's text, which supplies the stone tier's {@code max_uses} and
     *                  {@code fall_block} if the file predates them
     * @param migrated  set to true if any tier was filled in from {@code oldCommon} and the file should be rewritten
     */
    private static List<AnvilTier.Definition> read(Path file, String oldCommon, boolean[] migrated) {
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
                if (obj.has("hammer_tag")) def.hammerTag = ResourceLocation.parse(obj.get("hammer_tag").getAsString());
                if (obj.has("base_tag")) def.baseTag = ResourceLocation.parse(obj.get("base_tag").getAsString());
                if (obj.has("blueprint")) def.blueprint = obj.get("blueprint").getAsBoolean();
                if (obj.has("max_uses")) def.maxUses = obj.get("max_uses").getAsInt();
                if (obj.has("fall_block")) def.fallBlock = parseBlock(obj.get("fall_block").getAsString());
                if (def.id.equals(AnvilTier.STONE_ID) && !obj.has("max_uses") && !obj.has("fall_block")) {
                    applyOldStoneSettings(def, oldCommon);
                    migrated[0] = true;
                }
                tiers.add(def);
            }
            return tiers;
        } catch (Exception e) {
            OvergearedMod.LOGGER.error("Could not read {}, using the default anvil tiers", file.getFileName(), e);
            return defaults(oldCommon);
        }
    }

    @Nullable
    private static ResourceLocation parseBlock(String id) {
        return id.isBlank() ? null : ResourceLocation.parse(id);
    }

    private static String readOldCommonConfig(Path oldCommonConfig) {
        if (Files.exists(oldCommonConfig)) {
            try {
                return Files.readString(oldCommonConfig, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
            }
        }
        return "";
    }

    /** Stone's breaking settings used to be the {@code max_uses} and {@code enableAnvilToStone} common config options. */
    private static void applyOldStoneSettings(AnvilTier.Definition stone, String oldCommon) {
        Matcher maxUses = Pattern.compile("(?m)^\\s*max_uses\\s*=\\s*(\\d+)").matcher(oldCommon);
        if (maxUses.find()) {
            stone.maxUses = Integer.parseInt(maxUses.group(1));
        }
        if (Pattern.compile("(?m)^\\s*enableAnvilToStone\\s*=\\s*false").matcher(oldCommon).find()) {
            stone.fallBlock = null;
        }
    }

    /** Drops invalid and duplicate tiers and makes sure the stone and iron tiers exist. */
    private static List<AnvilTier.Definition> validate(List<AnvilTier.Definition> tiers) {
        List<AnvilTier.Definition> valid = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (AnvilTier.Definition def : tiers) {
            if (def.id == null || !ID.matcher(def.id).matches()) {
                OvergearedMod.LOGGER.error("Skipping anvil tier with invalid id '{}' (use a-z, 0-9 and _)", def.id);
            } else if (!names.add(def.id)) {
                OvergearedMod.LOGGER.error("Skipping duplicate anvil tier '{}'", def.id);
            } else {
                def.aliases.removeIf(alias -> !names.add(alias.toLowerCase(java.util.Locale.ROOT)));
                valid.add(def);
            }
        }
        // Stone and iron have their own blocks and are used as recipe defaults, so they cannot be removed (only disabled)
        if (valid.stream().noneMatch(def -> def.id.equals(AnvilTier.IRON_ID))) {
            OvergearedMod.LOGGER.warn("Anvil tier 'iron' is required; adding it as the lowest tier");
            valid.add(0, new AnvilTier.Definition(AnvilTier.IRON_ID));
        }
        if (valid.stream().noneMatch(def -> def.id.equals(AnvilTier.STONE_ID))) {
            OvergearedMod.LOGGER.warn("Anvil tier 'stone' is required; adding it as the lowest tier");
            valid.add(0, new AnvilTier.Definition(AnvilTier.STONE_ID));
        }
        return valid;
    }

    /**
     * The tiers of earlier versions. {@code old}, the old common config's text, supplies the old
     * {@code enableTierA}/{@code enableTierB} and stone anvil options.
     */
    private static List<AnvilTier.Definition> defaults(String old) {
        AnvilTier.Definition stone = new AnvilTier.Definition(AnvilTier.STONE_ID);
        applyOldStoneSettings(stone, old);
        AnvilTier.Definition iron = new AnvilTier.Definition(AnvilTier.IRON_ID);
        AnvilTier.Definition tierA = new AnvilTier.Definition("tier_a");
        tierA.aliases.add("above_a");
        tierA.enabled = Pattern.compile("enableTierA\\s*=\\s*true").matcher(old).find();
        AnvilTier.Definition tierB = new AnvilTier.Definition("tier_b");
        tierB.aliases.add("above_b");
        tierB.enabled = Pattern.compile("enableTierB\\s*=\\s*true").matcher(old).find();
        return new ArrayList<>(List.of(stone, iron, tierA, tierB));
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
            OvergearedMod.LOGGER.error("Could not write {}", file.getFileName(), e);
        }
    }
}
