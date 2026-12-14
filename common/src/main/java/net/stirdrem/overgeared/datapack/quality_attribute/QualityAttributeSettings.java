package net.stirdrem.overgeared.datapack.quality_attribute;

import net.minecraft.resources.ResourceLocation;
import net.stirdrem.overgeared.Overgeared;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The server's "Quality Attribute Bonuses" settings. Clients use the copy the server sends them with the
 * quality_attributes definitions, so item tooltips match the server's config rather than the client's own.
 *
 * @param enabled    whether quality attribute bonuses apply at all
 * @param multiplier applied to every bonus amount (0 removes them, 1 keeps them as defined)
 * @param blacklist  attributes that quality never modifies
 */
public record QualityAttributeSettings(boolean enabled, double multiplier, List<ResourceLocation> blacklist) {
    public static final QualityAttributeSettings DEFAULT = new QualityAttributeSettings(true, 1.0, List.of());

    /** The server's settings, as sent to this client; null until a server sends them. */
    private static volatile QualityAttributeSettings synced;

    public QualityAttributeSettings {
        blacklist = List.copyOf(blacklist);
    }

    /** The settings that decide how quality bonuses apply: the server's if it sent them, else this side's config. */
    public static QualityAttributeSettings current() {
        QualityAttributeSettings settings = synced;
        return settings != null ? settings : fromConfig();
    }

    /** Client side: the settings sent by the server (see QualityAttributeSync). */
    public static void acceptSynced(QualityAttributeSettings settings) {
        synced = settings;
    }

    /** The settings from this side's config, or the defaults if it isn't loaded yet. */
    public static QualityAttributeSettings fromConfig() {
        try {
            List<ResourceLocation> blacklist = new ArrayList<>();
            for (String entry : Overgeared.getConfig().QUALITY_ATTRIBUTE_BLACKLIST()) {
                ResourceLocation id = ResourceLocation.tryParse(entry.trim());
                if (id != null) blacklist.add(id);
            }
            return new QualityAttributeSettings(Overgeared.getConfig().ENABLE_QUALITY_ATTRIBUTES(),
                    Overgeared.getConfig().QUALITY_ATTRIBUTE_MULTIPLIER(), blacklist);
        } catch (RuntimeException e) {
            return DEFAULT; // Config not loaded yet
        }
    }

    /** Whether the bonus for {@code attribute} is skipped altogether. */
    public boolean skips(@Nullable ResourceLocation attribute) {
        return !enabled || multiplier == 0 || (attribute != null && blacklist.contains(attribute));
    }
}
