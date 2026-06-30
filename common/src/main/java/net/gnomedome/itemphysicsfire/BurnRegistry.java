package net.gnomedome.itemphysicsfire;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The two lists the whole feature is built around:
 * <ul>
 *     <li>{@code flamingItems}  - item types that can start a fire (default: torches)</li>
 *     <li>{@code burnableBlocks} - block types that can be set alight</li>
 * </ul>
 *
 * <p>Both are resolved from string ids supplied by the config. This class stays loader-agnostic, so
 * it only knows about the <em>explicit</em> burnable list; the platform layer additionally folds in
 * vanilla/NeoForge flammability (see {@code FireSpreadHandler}) so every flammable block works too.
 */
public final class BurnRegistry {
    private static volatile Set<Item> flamingItems = Set.of();
    private static volatile Set<Block> burnableBlocks = Set.of();

    private BurnRegistry() {
    }

    public static void setFlamingItems(List<? extends String> ids) {
        flamingItems = resolve(ids, BuiltInRegistries.ITEM::getOptional);
    }

    public static void setBurnableBlocks(List<? extends String> ids) {
        burnableBlocks = resolve(ids, BuiltInRegistries.BLOCK::getOptional);
    }

    /** @return true if this stack is a configured flaming item (e.g. a torch). */
    public static boolean isFlaming(ItemStack stack) {
        return !stack.isEmpty() && flamingItems.contains(stack.getItem());
    }

    /** @return true if this block is on the explicit burnable list (ignores vanilla flammability). */
    public static boolean isExplicitlyBurnable(BlockState state) {
        return !state.isAir() && burnableBlocks.contains(state.getBlock());
    }

    private static <T> Set<T> resolve(List<? extends String> ids, Function<ResourceLocation, Optional<T>> lookup) {
        Set<T> out = new HashSet<>();
        for (String raw : ids) {
            String id = raw.trim();
            if (id.isEmpty()) {
                continue;
            }
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null) {
                ItemPhysicsFire.LOGGER.warn("Ignoring invalid id '{}' in config", id);
                continue;
            }
            lookup.apply(rl).ifPresentOrElse(out::add,
                    () -> ItemPhysicsFire.LOGGER.warn("Ignoring unknown registry id '{}' in config", id));
        }
        return Collections.unmodifiableSet(out);
    }
}
