package net.stirdrem.overgeared.datapack;
import net.stirdrem.overgeared.util.ItemKinds;

import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeDefinition;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeSettings;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityTarget;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityValue;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class QualityAttributeReloadListener
        extends JsonDataReloadListener {

    public static final QualityAttributeReloadListener INSTANCE =
            new QualityAttributeReloadListener();

    /**
     * Replaced as a whole (never mutated) so the integrated server and the client of the host, which
     * share this field, can both write it without racing each other.
     */
    private static volatile List<QualityAttributeDefinition> definitions = List.of();

    public QualityAttributeReloadListener() {
        super("quality_attributes");
    }

    /**
     * Built on first use: item components and the new tags are only bound after the reload, so the
     * items cannot be classified (tool / armor / tag) while the listener runs.
     */
    private static volatile Set<Item> cachedItems;

    @Override
    protected void apply(Map<Identifier, JsonElement> jsons,
                         ResourceManager manager,
                         ProfilerFiller profiler) {

        List<QualityAttributeDefinition> parsed = new ArrayList<>();
        for (JsonElement element : jsons.values()) {
            parsed.add(parse(element.getAsJsonObject()));
        }
        definitions = List.copyOf(parsed);
        cachedItems = null;

        OvergearedMod.LOGGER.info("Loaded {} quality attribute files", jsons.size());
    }

    public static List<QualityAttributeDefinition> getAll() {
        return definitions;
    }

    /** The server's settings, as sent to this client; null until a server sends them. */
    private static volatile QualityAttributeSettings syncedSettings;

    /** The settings that decide how quality bonuses apply: the server's if it sent them, else this side's config. */
    public static QualityAttributeSettings settings() {
        QualityAttributeSettings synced = syncedSettings;
        return synced != null ? synced : QualityAttributeSettings.fromConfig();
    }

    /** Client side: the settings sent by the server with the definitions (SyncQualityAttributesS2CPacket). */
    public static void acceptSyncedSettings(QualityAttributeSettings settings) {
        syncedSettings = settings;
    }

    /**
     * Client side: the definitions sent by the server. Without them a client that is not the host
     * would show the base stats in tooltips (SyncQualityAttributesS2CPacket).
     */
    public static void acceptSyncedDefinitions(List<QualityAttributeDefinition> synced) {
        definitions = List.copyOf(synced);
        cachedItems = null;
    }

    private static QualityAttributeDefinition parse(JsonObject json) {

        // ---- attribute ----
        String attributeName = GsonHelper.getAsString(json, "attribute");
        Identifier attributeId = upgradeAttributeId(Identifier.tryParse(attributeName));
        if (attributeId == null || BuiltInRegistries.ATTRIBUTE.getValue(attributeId) == null) {
            OvergearedMod.LOGGER.warn("Unknown attribute '{}' in a quality_attributes file; it will have no effect", attributeName);
        }

        // ---- targets ----
        List<QualityTarget> targets = new ArrayList<>();
        JsonArray targetsJson = GsonHelper.getAsJsonArray(json, "targets");

        for (JsonElement elem : targetsJson) {
            JsonObject obj = elem.getAsJsonObject();

            QualityTarget.TargetType type = QualityTarget.TargetType
                    .valueOf(GsonHelper.getAsString(obj, "type").toUpperCase(Locale.ROOT));

            Identifier id = obj.has("id")
                    ? Identifier.tryParse(GsonHelper.getAsString(obj, "id"))
                    : null;

            targets.add(new QualityTarget(type, id));
        }

        // ---- qualities ----
        Map<String, QualityValue> qualities = new HashMap<>();
        JsonObject qualitiesJson = GsonHelper.getAsJsonObject(json, "qualities");

        for (Map.Entry<String, JsonElement> entry : qualitiesJson.entrySet()) {
            String quality = entry.getKey();
            JsonObject value = entry.getValue().getAsJsonObject();

            String opString = GsonHelper.getAsString(value, "operation")
                    .toLowerCase(Locale.ROOT);

            AttributeModifier.Operation operation = getOperation(opString);

            double amount = GsonHelper.getAsDouble(value, "amount");

            qualities.put(quality, new QualityValue(operation, amount));
        }

        return new QualityAttributeDefinition(
                attributeId,
                targets,
                qualities
        );
    }

    /**
     * Minecraft 1.21.2 dropped the "generic.", "player." and "zombie." prefixes from the vanilla attribute
     * ids, so "minecraft:generic.attack_damage" is now "minecraft:attack_damage". Old ids are mapped to
     * the new ones so datapacks written for 1.20.1 / 1.21.1 still work.
     */
    private static Identifier upgradeAttributeId(Identifier id) {
        if (id == null || !id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) return id;
        String path = id.getPath();
        for (String prefix : new String[]{"generic.", "player.", "zombie."}) {
            if (path.startsWith(prefix)) {
                return Identifier.withDefaultNamespace(path.substring(prefix.length()));
            }
        }
        return id;
    }

    private static AttributeModifier.@NotNull Operation getOperation(String opString) {
        return switch (opString) {
            case "add" -> AttributeModifier.Operation.ADD_VALUE;
            case "mult_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case "mult_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> throw new JsonSyntaxException(
                    "Unknown operation: " + opString +
                            ". Valid values: add, mult_base, mult_total");
        };
    }

    public static Set<Item> resolveItems() {
        Set<Item> items = new HashSet<>();

        for (QualityAttributeDefinition def : getAll()) {
            for (QualityTarget target : def.targets()) {

                switch (target.type()) {

                    case ITEM -> {
                        if (target.id() != null) {
                            Item item = BuiltInRegistries.ITEM.getValue(target.id());
                            items.add(item);
                        }
                    }

                    case ITEM_TAG -> {
                        if (target.id() != null) {
                            TagKey<Item> tag = TagKey.create(Registries.ITEM, target.id());
                            BuiltInRegistries.ITEM.listElements()
                                    .filter(holder -> holder.is(tag))
                                    .forEach(holder -> items.add(holder.value()));
                        }
                    }

                    case WEAPON -> {
                        BuiltInRegistries.ITEM.stream().forEach(item -> {
                            if (ItemKinds.isTiered(item) ||
                                    item instanceof ProjectileWeaponItem) {
                                items.add(item);
                            }
                        });
                    }

                    case ARMOR -> {
                        BuiltInRegistries.ITEM.stream().forEach(item -> {
                            if (ItemKinds.isArmor(item)) {
                                items.add(item);
                            }
                        });
                    }

                    case ITEM_ALL -> {
                        BuiltInRegistries.ITEM.stream().forEach(items::add);
                    }
                }
            }
        }

        return items;
    }

    public Set<Item> getAllItems() {
        Set<Item> items = cachedItems;
        if (items == null) {
            items = resolveItems();
            cachedItems = items;
        }
        return items;
    }
}
