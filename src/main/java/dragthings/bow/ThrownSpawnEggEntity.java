package dragthings.bow;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class ThrownSpawnEggEntity extends ThrowableItemProjectile {
    public ThrownSpawnEggEntity(EntityType<? extends ThrownSpawnEggEntity> type, Level level) {
        super(type, level);
    }

    public ThrownSpawnEggEntity(Level level, net.minecraft.world.entity.LivingEntity shooter) {
        super(ModEntities.THROWN_SPAWN_EGG, shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return net.minecraft.world.item.Items.EGG;
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide) {
            ServerLevel level = (ServerLevel) this.level();
            level.sendParticles(ParticleTypes.CLOUD,
                    hitResult.getLocation().x, hitResult.getLocation().y + 0.1, hitResult.getLocation().z,
                    10, 0.25, 0.15, 0.25, 0.02);
            level.sendParticles(ParticleTypes.POOF,
                    hitResult.getLocation().x, hitResult.getLocation().y + 0.1, hitResult.getLocation().z,
                    15, 0.5, 0.15, 0.25, 0.02);
            ItemStack stack = this.getItem();
            if (stack.getItem() instanceof SpawnEggItem egg) {
                EntityType<?> type = egg.getType(stack);
                BlockPos pos = BlockPos.containing(hitResult.getLocation());
                type.spawn(level, stack, this.getOwner() instanceof net.minecraft.world.entity.player.Player p ? p : null,
                        pos, MobSpawnType.SPAWN_EGG, true, false);
            }
            this.discard();
        }
    }
}