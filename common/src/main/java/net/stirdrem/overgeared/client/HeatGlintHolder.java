package net.stirdrem.overgeared.client;

/** Added by mixin to item layer states and item submits to carry whether the item is heated. */
public interface HeatGlintHolder {
    boolean overgeared$isHeated();

    void overgeared$setHeated(boolean heated);
}
