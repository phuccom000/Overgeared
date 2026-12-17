package net.stirdrem.overgeared.compat.vanillabackport;

import net.stirdrem.overgeared.platform.Services;

/**
 * Vanilla Backport adds 1.21.11's spears. With it, Overgeared adds spear heads, their forging, knapping and casting
 * recipes, the Steel Spear, and replaces the spear crafting recipes with head + stick (data files are conditional on
 * {@link #MOD_ID}).
 */
public final class VanillaBackportCompat {
    public static final String MOD_ID = "vanillabackport";
    public static final boolean LOADED = Services.PLATFORM.isModLoaded(MOD_ID);

    private VanillaBackportCompat() {
    }
}
