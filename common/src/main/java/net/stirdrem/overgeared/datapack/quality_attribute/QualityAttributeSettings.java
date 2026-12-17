package net.stirdrem.overgeared.datapack.quality_attribute;

import net.minecraft.resources.ResourceLocation;
import net.stirdrem.overgeared.config.ServerConfig;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The server's "Quality Attribute Bonuses" settings. Clients use the copy the server sends them, so item tooltips
 * match the server's config rather than the client's own.
 *
 * @param enabled    whether quality attribute bonuses apply at all
 * @param multiplier applied to every bonus amount (0 removes them, 1 keeps them as defined)
 * @param blacklist  attributes that quality never modifies
 */
public record QualityAttributeSettings(boolean enabled, double multiplier, List<ResourceLocation> blacklist) {
    public static final QualityAttributeSettings DEFAULT = new QualityAttributeSettings(true, 1.0, List.of());

    public QualityAttributeSettings {
        blacklist = List.copyOf(blacklist);
    }

    /** The settings from this side's config, or the defaults if it isn't loaded yet. */
    public static QualityAttributeSettings fromConfig() {
        try {
            List<ResourceLocation> blacklist = new ArrayList<>();
            for (String entry : ServerConfig.QUALITY_ATTRIBUTE_BLACKLIST.get()) {
                ResourceLocation id = ResourceLocation.tryParse(entry.trim());
                if (id != null) blacklist.add(id);
            }
            return new QualityAttributeSettings(ServerConfig.ENABLE_QUALITY_ATTRIBUTES.get(),
                    ServerConfig.QUALITY_ATTRIBUTE_MULTIPLIER.get(), blacklist);
        } catch (IllegalStateException e) {
            return DEFAULT; // Config not loaded yet
        }
    }

    public boolean isBlacklisted(@Nullable ResourceLocation attribute) {
        return attribute != null && blacklist.contains(attribute);
    }
}
