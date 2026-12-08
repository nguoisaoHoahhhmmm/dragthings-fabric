package dragthings.ritual.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Finds out which fluid, if any, a dragged item is inside. */
public final class FluidProbe {

    private FluidProbe() {}

    /** @return what the item's centre is in, or null when it is in none of them */
    public static FluidHit probe(ServerLevel level, ItemEntity item) {
        BlockPos pos = BlockPos.containing(item.getBoundingBox().getCenter());
        BlockState state = level.getBlockState(pos);
        FluidState fluid = state.getFluidState();

        if (fluid.is(FluidTags.WATER)) return new FluidHit(FluidKind.WATER, pos, state, fluid.isSource());
        if (fluid.is(FluidTags.LAVA)) return new FluidHit(FluidKind.LAVA, pos, state, fluid.isSource());
        if (state.is(Blocks.POWDER_SNOW)) return new FluidHit(FluidKind.POWDER_SNOW, pos, state, true);
        return null;
    }
}
