package dragthings.ritual.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a dragged item is touching.
 *
 * @param kind   water, lava or powder snow
 * @param pos    the block the fluid is in
 * @param state  that block's state (kept so a bucket can pick it up)
 * @param source true for a source block (or a waterlogged block); false for flowing fluid
 */
public record FluidHit(FluidKind kind, BlockPos pos, BlockState state, boolean source) {}
