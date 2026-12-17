package net.stirdrem.overgeared.datapack;

import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TieredItem;
import net.stirdrem.overgeared.OvergearedMod;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeDefinition;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityAttributeSettings;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityTarget;
import net.stirdrem.overgeared.datapack.quality_attribute.QualityValue;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class QualityAttributeReloadListener
        extends SimpleJsonResourceReloadListener {

    public static final QualityAttributeReloadListener INSTANCE =
            new QualityAttributeReloadListener();

    /**
     * Replaced as a whole (never mutated) so the integrated server and the client of the host, which
     * share this field, can both write it without racing each other.
     */
    private static volatile List<QualityAttributeDefinition> definitions = List.of();

    public QualityAttributeReloadListener() {
        super(new Gson(), "quality_attributes");
    }

    /** Built on first use from the current definitions. */
    private static volatile Set<Item> cachedItems;

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsons,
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
        ResourceLocation attributeId = ResourceLocation.tryParse(
                GsonHelper.getAsString(json, "attribute")
        );

        // ---- targets ----
        List<QualityTarget> targets = new ArrayList<>();
        JsonArray targetsJson = GsonHelper.getAsJsonArray(json, "targets");

        for (JsonElement elem : targetsJson) {
            JsonObject obj = elem.getAsJsonObject();

            QualityTarget.TargetType type = QualityTarget.TargetType
                    .valueOf(GsonHelper.getAsString(obj, "type").toUpperCase(Locale.ROOT));

            ResourceLocation id = obj.has("id")
                    ? ResourceLocation.tryParse(GsonHelper.getAsString(obj, "id"))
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
                            Item item = BuiltInRegistries.ITEM.get(target.id());
                            items.add(item);
                        }
                    }

                    case ITEM_TAG -> {
                        if (target.id() != null) {
                            TagKey<Item> tag = TagKey.create(Registries.ITEM, target.id());
                            BuiltInRegistries.ITEM.holders()
                                    .filter(holder -> holder.is(tag))
                                    .forEach(holder -> items.add(holder.value()));
                        }
                    }

                    case WEAPON -> {
                        BuiltInRegistries.ITEM.stream().forEach(item -> {
                            if (item instanceof TieredItem ||
                                    item instanceof ProjectileWeaponItem) {
                                items.add(item);
                            }
                        });
                    }

                    case ARMOR -> {
                        BuiltInRegistries.ITEM.stream().forEach(item -> {
                            if (item instanceof ArmorItem) {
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
