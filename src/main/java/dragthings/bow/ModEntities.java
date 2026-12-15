package dragthings.bow;

import dragthings.Dragthings;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    private ModEntities() {}

    public static final EntityType<ThrownSpawnEggEntity> THROWN_SPAWN_EGG = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(Dragthings.MOD_ID, "thrown_spawn_egg"),
            FabricEntityTypeBuilder.<ThrownSpawnEggEntity>create(MobCategory.MISC, ThrownSpawnEggEntity::new)
                    .dimensions(EntityDimensions.fixed(0.25f, 0.25f))
                    .trackRangeChunks(4).trackedUpdateRate(10)
                    .build()
    );

    public static void register() {
        // static init does registration
    }
}