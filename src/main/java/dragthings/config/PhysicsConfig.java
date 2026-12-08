package dragthings.config;

/**
 * physics.json: how dragging moves, in real units (not percentages).
 *
 * Ranges (anything outside is clamped when the file is loaded):
 *   dragForce 0.1-2.0, maxVelocity 0.5-3.0,
 *   throwMultiplier 0.1-2.0, dragDistance 1-12, pickupRange 1-10, maxDragCount 1-8
 */
public final class PhysicsConfig {

    // ── Movement ──────────────────────────────────────────────────────────
    public float dragForce = 0.5f;
    public float maxVelocity = 1.2f;
    public float throwMultiplier = 0.8f;

    // ── Distance and reach ────────────────────────────────────────────────
    public int dragDistance = 4;
    public int pickupRange = 5;
    public boolean scrollToAdjustDistance = true;
    public int maxDragCount = 3;

    // ── Behaviour ─────────────────────────────────────────────────────────
    public boolean gravityOnRelease = true;
    /** Releasing a block item slowly while aiming at a block face places it instead of throwing. */
    public boolean enableBlockPlacement = true;
    /** Placing needs Shift held, so a normal release never turns into an accidental placement. */
    public boolean placeRequiresShift = true;

    // ── Feel of the movement ──────────────────────────────────────────────
    /** Ramp the spring up after grabbing instead of full force on the first tick. */
    public boolean enableStartupEase = true;
    /** 0-1000 ms. */
    public int startupEaseMs = 250;
    /** 0.01-1.0. How fast scrolling the drag distance eases to the new value. */
    public float distanceEaseSpeed = 0.18f;
    /** 0.1-0.9. How fast a follower that fell behind catches up. */
    public float followerCatchupSpeed = 0.40f;

    // ── Server limits (what the server accepts from a client) ─────────────
    public Limits limits = new Limits();
    // ── Weapon swing and dragged tools ─────────────────────────────────────
    public Combat combat = new Combat();
    public Tools tools = new Tools();

    /** How far and how fast the server lets a client move things. Tighten these on public servers. */
    public static final class Limits {
        /** Blocks between the player and a dragged thing (a long chain trails far behind the leader). */
        public double maxDragDistance = 24.0;    // 6-64
        /** Blocks from the player to a block a dragged item is placed on. */
        public double placeReach = 5.0;          // 2-8
        /** Blocks from the player to an item being eaten (the pickup range is also allowed). */
        public double eatReach = 5.0;            // 2-8
        /** Fastest speed an item or mob can be thrown at (blocks per tick). */
        public double maxThrowSpeed = 2.5;       // 0.5-6
        /** Farthest a dragged thing may move between two sync packets (blocks). */
        public double maxStepPerPacket = 4.0;    // 1-16
        /** Most things one player may drag at once. */
        public int maxDragsPerPlayer = 64;       // 1-256
    }

    /** Dragging a weapon through a mob hurts it. */
    public static final class Combat {
        public boolean enabled = true;
        /** Least movement per packet that counts as a swing (blocks). */
        public double minSwingDistance = 0.5;    // 0.1-3
        public double hitRadius = 1.0;           // 0.3-3
        public float baseDamage = 3.0f;          // 0-20
        /** A big sweep hits up to this many times harder. */
        public float maxMultiplier = 3.0f;       // 1-10
        /** Ticks before the same target can be hit again. */
        public int hitCooldownTicks = 10;        // 1-100
    }

    /** Dragging a pickaxe, axe, shovel or hoe against blocks. */
    public static final class Tools {
        public boolean enabled = true;
        /** Ticks of normal mining one swing is worth. Lower = faster mining. */
        public float ticksPerSwing = 5f;         // 1-20
        /** No block needs more swings than this, however hard it is. */
        public float maxSwings = 30f;            // 1-100
        /** Ticks without a swing before the cracks reset. */
        public int idleResetTicks = 40;          // 10-400
    }

    void sanitize() {
        if (limits == null) limits = new Limits();
        if (combat == null) combat = new Combat();
        if (tools == null) tools = new Tools();
        limits.maxDragDistance = ConfigFiles.clamp(limits.maxDragDistance, 6.0, 64.0);
        limits.placeReach = ConfigFiles.clamp(limits.placeReach, 2.0, 8.0);
        limits.eatReach = ConfigFiles.clamp(limits.eatReach, 2.0, 8.0);
        limits.maxThrowSpeed = ConfigFiles.clamp(limits.maxThrowSpeed, 0.5, 6.0);
        limits.maxStepPerPacket = ConfigFiles.clamp(limits.maxStepPerPacket, 1.0, 16.0);
        limits.maxDragsPerPlayer = ConfigFiles.clamp(limits.maxDragsPerPlayer, 1, 256);
        combat.minSwingDistance = ConfigFiles.clamp(combat.minSwingDistance, 0.1, 3.0);
        combat.hitRadius = ConfigFiles.clamp(combat.hitRadius, 0.3, 3.0);
        combat.baseDamage = ConfigFiles.clamp(combat.baseDamage, 0f, 20f);
        combat.maxMultiplier = ConfigFiles.clamp(combat.maxMultiplier, 1f, 10f);
        combat.hitCooldownTicks = ConfigFiles.clamp(combat.hitCooldownTicks, 1, 100);
        tools.ticksPerSwing = ConfigFiles.clamp(tools.ticksPerSwing, 1f, 20f);
        tools.maxSwings = ConfigFiles.clamp(tools.maxSwings, 1f, 100f);
        tools.idleResetTicks = ConfigFiles.clamp(tools.idleResetTicks, 10, 400);

        dragForce = ConfigFiles.clamp(dragForce, 0.1f, 2.0f);
        maxVelocity = ConfigFiles.clamp(maxVelocity, 0.5f, 3.0f);
        throwMultiplier = ConfigFiles.clamp(throwMultiplier, 0.1f, 2.0f);
        dragDistance = ConfigFiles.clamp(dragDistance, 1, 10);
        pickupRange = ConfigFiles.clamp(pickupRange, 1, 10);
        maxDragCount = ConfigFiles.clamp(maxDragCount, 1, 8);
        startupEaseMs = ConfigFiles.clamp(startupEaseMs, 0, 1000);
        distanceEaseSpeed = ConfigFiles.clamp(distanceEaseSpeed, 0.01f, 1.0f);
        followerCatchupSpeed = ConfigFiles.clamp(followerCatchupSpeed, 0.1f, 0.9f);
    }

    // ── Getters (same names the old DragThingsConfig had) ─────────────────
    public float getDragForce()            { return dragForce; }
    public float getMaxVelocity()          { return maxVelocity; }
    public float getThrowMultiplier()      { return throwMultiplier; }
    public double getDragDistance()        { return dragDistance; }
    public double getPickupRange()         { return pickupRange; }
    public float getStartupEaseSeconds()   { return enableStartupEase ? startupEaseMs / 1000f : 0f; }
    public float getDistanceEaseSpeed()    { return distanceEaseSpeed; }
    public float getFollowerCatchupSpeed() { return followerCatchupSpeed; }
}