package dragthings.ritual.dye;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Map;
import java.util.Set;

/**
 * Knows which blocks can be dyed and what they turn into.
 *
 * A coloured block is recognised by its id ("red_wool" = colour + family), so
 * every dyeable block of the game (and of mods that follow the same naming)
 * works without a hand-written list per colour. Block properties (facing,
 * lit, waterlogged ...) and block-entity data (banner patterns, shulker box
 * contents) are carried over to the new block.
 */
public final class DyedBlocks {

    /** Families that exist in all 16 colours: "<colour>_<family>". */
    private static final Set<String> COLORED_FAMILIES = Set.of(
            "wool", "carpet", "concrete", "concrete_powder", "terracotta", "glazed_terracotta",
            "stained_glass", "stained_glass_pane", "bed", "banner", "wall_banner",
            "shulker_box", "candle");

    /** Uncoloured blocks that become part of a family when dyed: plain id -> family. */
    private static final Map<String, String> PLAIN = Map.of(
            "terracotta", "terracotta",
            "glass", "stained_glass",
            "glass_pane", "stained_glass_pane",
            "shulker_box", "shulker_box",
            "candle", "candle");

    /** Block flags: send to clients, but do not run neighbour shape updates (they would break bed halves). */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private DyedBlocks() {}

    /** Block id path without the colour, or null if the block cannot be dyed. */
    private static String family(Block block) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        String plain = PLAIN.get(path);
        if (plain != null) return plain;
        for (DyeColor color : DyeColor.values()) {
            String prefix = color.getName() + "_";
            if (path.startsWith(prefix) && COLORED_FAMILIES.contains(path.substring(prefix.length()))) {
                return path.substring(prefix.length());
            }
        }
        return null;
    }

    /** The same block in another colour, or null if it is not dyeable or already that colour. */
    public static BlockState recolor(BlockState state, DyeColor color) {
        String family = family(state.getBlock());
        if (family == null) return null;

        ResourceLocation oldId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        ResourceLocation newId = ResourceLocation.fromNamespaceAndPath(oldId.getNamespace(),
                color.getName() + "_" + family);
        if (newId.equals(oldId)) return null;

        Block target = BuiltInRegistries.BLOCK.getOptional(newId).orElse(null);
        if (target == null) return null;

        BlockState result = target.defaultBlockState();
        for (Property<?> property : state.getProperties()) {
            result = copy(state, result, property);
        }
        return result;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.hasProperty(property) ? to.setValue(property, from.getValue(property)) : to;
    }

    /**
     * Dyes the block at pos (and the other half of a bed). Returns false if
     * the block is not dyeable or already has this colour.
     */
    public static boolean dye(ServerLevel level, BlockPos pos, DyeColor color) {
        BlockState state = level.getBlockState(pos);
        BlockState dyed = recolor(state, color);
        if (dyed == null) return false;

        BlockPos otherHalf = null;
        BlockState otherDyed = null;
        if (state.getBlock() instanceof BedBlock) {
            Direction toHead = state.getValue(BedBlock.FACING);
            otherHalf = state.getValue(BedBlock.PART) == BedPart.FOOT
                    ? pos.relative(toHead) : pos.relative(toHead.getOpposite());
            otherDyed = recolor(level.getBlockState(otherHalf), color);
            if (otherDyed == null) otherHalf = null;
        }

        replace(level, pos, dyed);
        if (otherHalf != null) replace(level, otherHalf, otherDyed);
        return true;
    }

    /** Swaps the block and moves its block-entity data (banner patterns, shulker contents) across. */
    private static void replace(ServerLevel level, BlockPos pos, BlockState newState) {
        BlockEntity old = level.getBlockEntity(pos);
        CompoundTag saved = old != null ? old.saveWithoutMetadata(level.registryAccess()) : null;

        level.setBlock(pos, newState, FLAGS);

        if (saved != null) {
            BlockEntity fresh = level.getBlockEntity(pos);
            if (fresh != null) {
                fresh.loadWithComponents(saved, level.registryAccess());
                fresh.setChanged();
            }
        }
    }
}
