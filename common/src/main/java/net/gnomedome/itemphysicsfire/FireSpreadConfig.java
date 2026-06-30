package net.gnomedome.itemphysicsfire;

/**
 * Mutable holder for the tunables that drive {@link FireSpreadHandler}.
 *
 * <p>The platform layer (NeoForge {@code Config}) owns the real config file and pushes resolved
 * values in here whenever the config loads or reloads, so the common logic stays free of any
 * config-framework imports. Fields are {@code volatile} because the config can reload on a
 * different thread than the server tick that reads them.
 */
public final class FireSpreadConfig {
    /** Base ticks a flaming item must dwell near a burnable block before it ignites (20 = 1s). */
    public static volatile int contactTicks = 20;

    /** When true, harder blocks take proportionally longer to ignite (logs &gt; planks &gt; hay). */
    public static volatile boolean scaleByHardness = true;

    /** Extra ticks added per point of block hardness when {@link #scaleByHardness} is on. */
    public static volatile int ticksPerHardness = 20;

    /**
     * How far (in blocks) past the item's hitbox a burnable block can be and still catch.
     * 0 = must physically overlap; 0.25 = anything within a quarter block is in danger.
     */
    public static volatile double ignitionReach = 0.25;

    /** Shrink the flaming item's stack by one when it starts a fire. */
    public static volatile boolean consumeFlamingItem = true;

    /** Treat any block the game already considers flammable as burnable, on top of the explicit list. */
    public static volatile boolean useVanillaFlammability = true;

    private FireSpreadConfig() {
    }

    /**
     * Effective dwell time before the given block hardness ignites, in ticks.
     *
     * @param hardness {@code BlockState#getDestroySpeed}; negative (unbreakable) is clamped to 0.
     */
    public static int contactTicksFor(float hardness) {
        if (!scaleByHardness) {
            return contactTicks;
        }
        float h = Math.max(0.0f, hardness);
        return contactTicks + Math.round(h * ticksPerHardness);
    }
}
