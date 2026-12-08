package dragthings.ritual.fluid;

import dragthings.config.RitualConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;

/**
 * One kind of item that can be filled by dragging it through a fluid.
 * Implementations: {@link BucketFill}, {@link BottleFill}, {@link CauldronFill}.
 */
public interface FluidFiller {

    /** Is this filler switched on in rituals.json (section "fluidFill")? */
    boolean enabled(RitualConfig.FluidFill cfg);

    /** Can this stack be filled at all (empty bucket, glass bottle, unfilled cauldron)? */
    boolean accepts(ItemStack stack);

    /**
     * Fills ONE item of {@code source} from {@code hit}.
     *
     * @return the filled item (count 1), or an empty stack when it cannot be
     *         filled here (wrong fluid, not a source, protected area, ...)
     */
    ItemStack fillOne(ServerLevel level, ServerPlayer player, ItemStack source, FluidHit hit);

    /** Sound played when the fill succeeds. */
    default SoundEvent sound(FluidHit hit) {
        return hit.kind().fillSound;
    }
}
