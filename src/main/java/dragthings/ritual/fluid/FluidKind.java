package dragthings.ritual.fluid;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The things a dragged container can be filled from. */
public enum FluidKind {
    WATER("water", SoundEvents.BUCKET_FILL, ParticleTypes.SPLASH, Items.WATER_BUCKET),
    LAVA("lava", SoundEvents.BUCKET_FILL_LAVA, ParticleTypes.LAVA, Items.LAVA_BUCKET),
    POWDER_SNOW("powder_snow", SoundEvents.BUCKET_FILL_POWDER_SNOW, ParticleTypes.SNOWFLAKE, Items.POWDER_SNOW_BUCKET);

    /** Stable name: stored on filled cauldron items and used in lang keys. */
    public final String id;
    public final SoundEvent fillSound;
    public final ParticleOptions particle;
    /** The vanilla filled bucket for this kind. */
    public final Item bucket;

    FluidKind(String id, SoundEvent fillSound, ParticleOptions particle, Item bucket) {
        this.id = id;
        this.fillSound = fillSound;
        this.particle = particle;
        this.bucket = bucket;
    }

    /** @return the kind with this id, or null for an unknown or empty id */
    public static FluidKind byId(String id) {
        if (id == null) return null;
        for (FluidKind kind : values()) {
            if (kind.id.equals(id)) return kind;
        }
        return null;
    }
}
