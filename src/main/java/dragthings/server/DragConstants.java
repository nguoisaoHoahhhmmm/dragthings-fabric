package dragthings.server;

import dragthings.config.GameplayConfig;
import dragthings.config.PhysicsConfig;

/**
 * Limits shared by the server-side drag handlers. They are read from the
 * "limits" section of physics.json on every call, so /dragthings reload takes
 * effect immediately.
 *
 * The drag distance has to cover the client's longest drag (12 blocks) plus a
 * long chain, where every follower trails 0.45 blocks further behind the one
 * ahead. The default of 24 leaves room for that while still blocking absurd
 * values (the old (0,0,0) teleport bug was 60+ blocks).
 *
 * Placing a block and eating are intentional actions on one spot, not a
 * continuation of the drag, so they use a vanilla-like reach instead.
 */
public final class DragConstants {

    private DragConstants() {}

    private static PhysicsConfig.Limits limits() { return GameplayConfig.physics().limits; }

    public static double maxDragDistanceSq() { double d = limits().maxDragDistance; return d * d; }
    public static double placeReachSq()      { double d = limits().placeReach;      return d * d; }
    public static double eatReachSq()        { double d = limits().eatReach;        return d * d; }
    public static double maxPositionStepSq() { double d = limits().maxStepPerPacket; return d * d; }
    public static double maxThrowSpeed()     { return limits().maxThrowSpeed; }
    public static int maxSessionsPerPlayer() { return limits().maxDragsPerPlayer; }
}
