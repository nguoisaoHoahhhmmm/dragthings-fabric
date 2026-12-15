package dragthings.bow;

import dragthings.api.DragSpaces;
import dragthings.api.ThrowableRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.Vec3;

public final class ProjectileThrowHandler {
    private ProjectileThrowHandler() {}

    public static boolean accepts(ItemStack stack) {
        return ThrowableWeapons.isThrowable(stack) || ThrowableRegistry.accepts(stack);
    }

    /** Throws one item. Returns false if it could not be thrown (caller should refund). */
    public static boolean throwOne(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 origin, Vec3 aim, float velocityMultiplier, float inaccuracy) {
        // Projectile spawn positions are global; when the dragged item lives
        // in a sub-level, its raw position must be projected first.
        origin = DragSpaces.toGlobal(level, origin);

        var addon = ThrowableRegistry.handlerFor(stack);
        if (addon.isPresent()) {
            return addon.get().throwOne(level, player, stack, origin, aim, velocityMultiplier, inaccuracy);
        }

        if (stack.is(Items.ENDER_EYE)) {
            if (!level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return false;
            var strongholdPos = level.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, player.blockPosition(), 100, false);
            if (strongholdPos == null) return false;
            EyeOfEnder eye = new EyeOfEnder(level, origin.x, origin.y, origin.z);
            eye.setItem(stack.copyWithCount(1));
            eye.signalTo(strongholdPos);
            level.addFreshEntity(eye);
            level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 0.5f,
                    0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
            return true;
        }

        if (stack.getItem() instanceof SpawnEggItem) {
            ThrownSpawnEggEntity egg = new ThrownSpawnEggEntity(level, player);
            egg.setItem(stack.copyWithCount(1));
            egg.setPos(origin.x, origin.y, origin.z);
            egg.shoot(aim.x, aim.y, aim.z, 1.5f * velocityMultiplier, inaccuracy);
            level.addFreshEntity(egg);
            level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.EGG_THROW, SoundSource.PLAYERS, 0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
            return true;
        }

        Projectile proj = createSimpleProjectile(level, player, stack, origin);
        if (proj == null) return false;
        proj.shoot(aim.x, aim.y, aim.z, 1.5f * velocityMultiplier, inaccuracy);
        level.addFreshEntity(proj);
        SoundEvent snd = throwSound(stack);
        level.playSound(null, origin.x, origin.y, origin.z, snd, SoundSource.PLAYERS, 1.0f, 1.0f);
        return true;
    }

    private static Projectile createSimpleProjectile(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 origin) {
        if (stack.is(Items.WIND_CHARGE)) {
            WindCharge wind = new WindCharge(level, origin.x, origin.y, origin.z, Vec3.ZERO);
            wind.setOwner(player);
            return wind;
        } else if (stack.is(Items.ENDER_PEARL)) {
            ThrownEnderpearl e = new ThrownEnderpearl(level, player);
            e.setItem(stack);
            e.setPos(origin.x, origin.y, origin.z);
            return e;
        } else if (stack.is(Items.SNOWBALL)) {
            Snowball e = new Snowball(level, player);
            e.setItem(stack);
            e.setPos(origin.x, origin.y, origin.z);
            return e;
        } else if (stack.is(Items.EGG)) {
            ThrownEgg e = new ThrownEgg(level, player);
            e.setItem(stack);
            e.setPos(origin.x, origin.y, origin.z);
            return e;
        } else if (stack.is(Items.EXPERIENCE_BOTTLE)) {
            ThrownExperienceBottle e = new ThrownExperienceBottle(level, player);
            e.setItem(stack);
            e.setPos(origin.x, origin.y, origin.z);
            return e;
        } else if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            ThrownPotion e = new ThrownPotion(level, player);
            e.setItem(stack);
            e.setPos(origin.x, origin.y, origin.z);
            return e;
        }
        return null;
    }

    private static SoundEvent throwSound(ItemStack stack) {
        if (stack.is(Items.WIND_CHARGE)) return SoundEvents.WIND_CHARGE_THROW;
        if (stack.is(Items.ENDER_PEARL)) return SoundEvents.ENDER_PEARL_THROW;
        if (stack.is(Items.SNOWBALL)) return SoundEvents.SNOWBALL_THROW;
        if (stack.is(Items.EGG)) return SoundEvents.EGG_THROW;
        if (stack.is(Items.EXPERIENCE_BOTTLE)) return SoundEvents.EXPERIENCE_BOTTLE_THROW;
        if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) return SoundEvents.SPLASH_POTION_THROW;
        return SoundEvents.SNOWBALL_THROW;
    }
}