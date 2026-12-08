package dragthings.server;

import dragthings.config.GameplayConfig;
import dragthings.config.MobDragConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Which mobs a player may grab, decided on the SERVER from mob_drag.json.
 *
 * The client applies the same rules only to hide the prompt. They must be
 * enforced here as well, because a modified client can send any entity id.
 */
public final class MobDragRules {

    private MobDragRules() {}

    public static boolean canGrab(ServerPlayer player, LivingEntity mob) {
        MobDragConfig cfg = GameplayConfig.mobDrag();
        if (!cfg.enableMobDrag) return false;
        if (mob instanceof Player || !mob.isAlive()) return false;
        if (!typeAllowed(mob, cfg)) return false;

        // Somebody else's tamed pet is theirs to move.
        if (!cfg.allowOthersPets && mob instanceof OwnableEntity pet) {
            UUID owner = pet.getOwnerUUID();
            if (owner != null && !owner.equals(player.getUUID())) return false;
        }
        return true;
    }

    private static boolean typeAllowed(LivingEntity entity, MobDragConfig cfg) {
        // The tag beats every other rule, so an addon or datapack can always say no.
        if (entity.getType().is(DragTags.UNDRAGGABLE_MOBS)) return false;

        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();

        if (cfg.isBlacklisted(id)) return false;
        if (cfg.isAllowlisted(id)) return true;

        if (entity instanceof EnderDragon || entity instanceof WitherBoss) return cfg.allowBoss;
        if (entity instanceof Enemy) return cfg.allowHostile;
        if (entity instanceof NeutralMob) return cfg.allowNeutral;
        return cfg.allowPassive;
    }

    /** How far away a grab may start: the configured pickup range plus slack for lag. */
    public static double maxStartDistanceSq() {
        double reach = GameplayConfig.mobDrag().getPickupRange() + 4.0;
        return Math.min(DragConstants.maxDragDistanceSq(), reach * reach);
    }
}
