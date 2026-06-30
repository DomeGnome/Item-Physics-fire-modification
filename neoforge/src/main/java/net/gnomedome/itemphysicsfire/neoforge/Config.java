package net.gnomedome.itemphysicsfire.neoforge;

import net.gnomedome.itemphysicsfire.BurnRegistry;
import net.gnomedome.itemphysicsfire.FireSpreadConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * NeoForge config definition. Owns the {@code itemphysicsfire-common.toml} file and pushes the
 * resolved values into the loader-agnostic {@link FireSpreadConfig} / {@link BurnRegistry} on load.
 */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.IntValue CONTACT_TICKS = BUILDER
            .comment("Base ticks (20 = 1 second) a flaming item must dwell near a burnable block before it ignites.")
            .defineInRange("contactTicks", 20, 1, 12000);

    private static final ModConfigSpec.BooleanValue SCALE_BY_HARDNESS = BUILDER
            .comment("If true, harder blocks take proportionally longer to catch (e.g. logs burn slower than hay).")
            .define("scaleByHardness", true);

    private static final ModConfigSpec.IntValue TICKS_PER_HARDNESS = BUILDER
            .comment("Extra ticks added per point of block hardness when scaleByHardness is on (hay ~0.5, planks/logs ~2.0).")
            .defineInRange("ticksPerHardness", 20, 0, 12000);

    private static final ModConfigSpec.DoubleValue IGNITION_REACH = BUILDER
            .comment("How far (in blocks) past the item's hitbox a burnable block can be and still catch. 0 = must touch; 0.25 = within a quarter block is in danger.")
            .defineInRange("ignitionReach", 0.25, 0.0, 8.0);

    private static final ModConfigSpec.BooleanValue CONSUME_FLAMING_ITEM = BUILDER
            .comment("Consume one of the flaming items from the stack when it starts a fire.")
            .define("consumeFlamingItem", true);

    private static final ModConfigSpec.BooleanValue USE_VANILLA_FLAMMABILITY = BUILDER
            .comment("Also treat any block the game already considers flammable as burnable, in addition to the explicit list below.")
            .define("useVanillaFlammability", true);

    private static final ModConfigSpec.ConfigValue<List<? extends String>> FLAMING_ITEMS = BUILDER
            .comment("Item ids that can start fires.")
            .defineListAllowEmpty("flamingItems",
                    List.of("minecraft:torch", "minecraft:soul_torch"),
                    () -> "minecraft:torch",
                    Config::isString);

    private static final ModConfigSpec.ConfigValue<List<? extends String>> BURNABLE_BLOCKS = BUILDER
            .comment("Extra block ids that can be set on fire (added on top of vanilla flammable blocks).")
            .defineListAllowEmpty("burnableBlocks",
                    List.of(),
                    () -> "minecraft:oak_planks",
                    Config::isString);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }

    /** Copy the loaded config values into the common-side holders. */
    public static void apply() {
        FireSpreadConfig.contactTicks = CONTACT_TICKS.get();
        FireSpreadConfig.scaleByHardness = SCALE_BY_HARDNESS.get();
        FireSpreadConfig.ticksPerHardness = TICKS_PER_HARDNESS.get();
        FireSpreadConfig.ignitionReach = IGNITION_REACH.get();
        FireSpreadConfig.consumeFlamingItem = CONSUME_FLAMING_ITEM.get();
        FireSpreadConfig.useVanillaFlammability = USE_VANILLA_FLAMMABILITY.get();
        BurnRegistry.setFlamingItems(FLAMING_ITEMS.get());
        BurnRegistry.setBurnableBlocks(BURNABLE_BLOCKS.get());
    }

    private static boolean isString(Object o) {
        return o instanceof String;
    }
}
