package net.gnomedome.itemphysicsfire;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared, loader-agnostic entry point and constants for ItemPhysics Fire.
 *
 * <p>This re-creates the classic ItemPhysic behaviour where a flaming item (a dropped torch)
 * resting on a flammable surface sets it alight. The event wiring lives in the platform
 * module (see {@code net.gnomedome.itemphysicsfire.neoforge}); this class only holds the mod
 * identity and is the common-side init hook.
 */
public final class ItemPhysicsFire {
    public static final String MOD_ID = "itemphysicsfire";
    public static final String NAME = "ItemPhysics Fire";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private ItemPhysicsFire() {
    }

    public static void init() {
        LOGGER.info("[{}] ready - flaming items will set burnable blocks alight", NAME);
    }
}
