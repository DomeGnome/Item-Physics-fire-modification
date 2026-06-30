package net.gnomedome.itemphysicsfire.neoforge;

import net.gnomedome.itemphysicsfire.BurnRegistry;
import net.gnomedome.itemphysicsfire.FireSpreadConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The actual feature. The entry point calls {@link #onItemEntityTick(ItemEntity)} once per server
 * tick for every {@link ItemEntity}.
 *
 * <ol>
 *     <li>ignore items that aren't a configured flaming item</li>
 *     <li>look for a burnable block within the configured reach of the item's hitbox</li>
 *     <li>while in range, count up a dwell timer stored on the entity itself</li>
 *     <li>once the timer passes the configured threshold, place fire and (optionally) consume one
 *         of the flaming items</li>
 * </ol>
 *
 * <p>Lives in the NeoForge module because it uses NeoForge extension methods
 * ({@code Entity#getPersistentData}, {@code BlockState#isFlammable}).
 */
public final class FireSpreadHandler {
    private static final String DWELL_TAG = "itemphysicsfire_dwell";

    private FireSpreadHandler() {
    }

    public static void onItemEntityTick(ItemEntity item) {
        if (!(item.level() instanceof ServerLevel level) || !item.isAlive()) {
            return;
        }
        if (!BurnRegistry.isFlaming(item.getItem())) {
            return;
        }

        Ignition ignition = findIgnitionSpot(level, item);
        if (ignition == null) {
            // nothing burnable in range - reset the dwell timer
            item.getPersistentData().putInt(DWELL_TAG, 0);
            return;
        }

        int dwell = item.getPersistentData().getInt(DWELL_TAG) + 1;
        if (dwell < FireSpreadConfig.contactTicksFor(ignition.hardness())) {
            item.getPersistentData().putInt(DWELL_TAG, dwell);
            return;
        }

        BlockPos firePos = ignition.firePos();
        level.setBlockAndUpdate(firePos, BaseFireBlock.getState(level, firePos));
        item.getPersistentData().putInt(DWELL_TAG, 0);

        if (FireSpreadConfig.consumeFlamingItem) {
            item.getItem().shrink(1);
            if (item.getItem().isEmpty()) {
                item.discard();
            }
        }
    }

    /** A burnable block found in range, paired with where its fire should be placed. */
    private record Ignition(BlockPos firePos, float hardness) {
    }

    /**
     * Looks for the closest burnable block within {@link FireSpreadConfig#ignitionReach} of the
     * item and returns where to light it (or {@code null} if nothing qualifies).
     *
     * <p>Range is measured from the item's actual hitbox, not the block grid: the hitbox is inflated
     * by the configured reach and every block cell it overlaps is considered. A reach of {@code 0.25}
     * therefore means "anything the torch comes within a quarter of a block of is in danger", and a
     * resting torch (hitbox already touching the block it sits on) ignites at any positive reach.
     */
    private static Ignition findIgnitionSpot(ServerLevel level, ItemEntity item) {
        double reach = Math.max(0.0, FireSpreadConfig.ignitionReach);
        AABB box = item.getBoundingBox().inflate(reach);
        Vec3 origin = item.position();

        int minX = Mth.floor(box.minX);
        int minY = Mth.floor(box.minY);
        int minZ = Mth.floor(box.minZ);
        int maxX = Mth.floor(box.maxX);
        int maxY = Mth.floor(box.maxY);
        int maxZ = Mth.floor(box.maxZ);

        Ignition best = null;
        double bestDistSq = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (!isBurnable(level, cursor, state)) {
                        continue;
                    }
                    BlockPos firePos = findFireSpot(level, cursor.immutable(), origin);
                    if (firePos == null) {
                        continue;
                    }
                    double distSq = origin.distanceToSqr(Vec3.atCenterOf(cursor));
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq;
                        best = new Ignition(firePos, state.getDestroySpeed(level, cursor));
                    }
                }
            }
        }
        return best;
    }

    /**
     * Picks an air/replaceable cell to drop fire into for a burnable block at {@code burnable}.
     *
     * <p>Lights the block itself, top first:
     * <ol>
     *     <li>the top face - a torch resting on a block lights the block it sits on, not the ground
     *         beside it;</li>
     *     <li>the horizontal side facing the item (e.g. a torch beside a log);</li>
     *     <li>any other horizontal side, then the bottom.</li>
     * </ol>
     * Returns {@code null} only if none of those cells can hold fire.
     */
    private static BlockPos findFireSpot(ServerLevel level, BlockPos burnable, Vec3 origin) {
        BlockPos above = burnable.above();
        if (canPlaceFire(level, above)) {
            return above;
        }
        for (Direction dir : horizontalsFacing(burnable, origin)) {
            BlockPos candidate = burnable.relative(dir);
            if (canPlaceFire(level, candidate)) {
                return candidate;
            }
        }
        BlockPos below = burnable.below();
        return canPlaceFire(level, below) ? below : null;
    }

    /**
     * The four horizontal directions, ordered so the one pointing from the block toward the item
     * comes first (and its opposite last) - i.e. the side nearest the torch is tried first.
     */
    private static Direction[] horizontalsFacing(BlockPos burnable, Vec3 origin) {
        double dx = origin.x - (burnable.getX() + 0.5);
        double dz = origin.z - (burnable.getZ() + 0.5);
        Direction primary;
        Direction secondary;
        if (Math.abs(dx) >= Math.abs(dz)) {
            primary = dx >= 0 ? Direction.EAST : Direction.WEST;
            secondary = dz >= 0 ? Direction.SOUTH : Direction.NORTH;
        } else {
            primary = dz >= 0 ? Direction.SOUTH : Direction.NORTH;
            secondary = dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return new Direction[]{primary, secondary, secondary.getOpposite(), primary.getOpposite()};
    }

    private static boolean isBurnable(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (BurnRegistry.isExplicitlyBurnable(state)) {
            return true;
        }
        return FireSpreadConfig.useVanillaFlammability && state.isFlammable(level, pos, Direction.UP);
    }

    private static boolean canPlaceFire(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }
}
