package dragthings.bow;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * What a dragged bow is doing right now. One exists per dragged bow and lives
 * exactly as long as its drag session (BowHandler creates and removes it).
 */
final class BowState {

    final ServerLevel level;
    final UUID owner;

    /** True for a crossbow, false for a bow. */
    boolean crossbow;
    /** True for a trident: nothing to nock, hold to wind up, click to throw. */
    boolean trident;
    /** True for a wind charge: hold to compress, click to launch. */
    boolean simpleThrowable;
    long throwAt;
    /** Trident/throwable: the direction the throw will take. */
    Vec3 throwAim;
    /** Crossbow only: it holds a loaded projectile (mirrors the item's charged_projectiles component). */
    boolean charged;
    /** Crossbow only: the loaded crossbow is raised and the cursor is free. */
    boolean aiming;

    /** The nocked arrow (count 1, components kept), or null when the weapon is empty. */
    ItemStack arrow;
    boolean drawing;
    /** Game tick the draw started. */
    long drawStart;
    /** The bow cannot take a new arrow before this game tick (stops an ejected arrow being re-nocked at once). */
    long nockBlockedUntil;
    /** Last known bow position, used to hand the arrow back if the bow vanishes. */
    Vec3 lastPos;
    /** Where the player says the bow points (only shown to other players, never used to shoot). */
    Vec3 aim = Vec3.ZERO;
    /** Game tick of the last pose packet sent to other players. */
    long lastRelay;

    BowState(ServerLevel level, UUID owner, Vec3 pos) {
        this.level = level;
        this.owner = owner;
        this.lastPos = pos;
    }
}
