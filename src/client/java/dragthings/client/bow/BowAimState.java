package dragthings.client.bow;

/** Mutable state of the local player's dragged weapon, shared by the client controllers. */
final class BowAimState {

    static final int DEFAULT_OVERDRAW_TICKS = 100;
    static final int DEFAULT_FISHING_CHARGE = 4;
    static final int TRIDENT_CHARGE = 10;
    static final int TRIDENT_SWING = 3;

    int boundId = -1;
    boolean nocked;
    boolean drawing;
    boolean wasKeyDown;
    int drawTicks;
    boolean crossbow;
    boolean trident;
    boolean simpleThrowable;
    /** A fishing rod: hold to wind up, click to cast the bobber or reel it back in. */
    boolean fishing;
    /** Fishing rod only: a bobber is out right now (comes from the server's NOCKED parameter). */
    boolean hooked;
    /** Fishing rod only: the rod is cranking the line back in while the key is held. */
    boolean reeling;
    boolean charged;
    /** Bow: ticks until the arrow slips. Crossbow: ticks to load it. */
    int overdrawTicks = DEFAULT_OVERDRAW_TICKS;
    int overdrawFlash;
    /** Server-sent wind-up length, so changing rituals.fishing.windupTicks works without a restart. */
    int fishingCharge = DEFAULT_FISHING_CHARGE;
    int swingTicks;

    void reset() {
        boundId = -1;
        nocked = false;
        drawing = false;
        drawTicks = 0;
        crossbow = false;
        trident = false;
        simpleThrowable = false;
        fishing = false;
        hooked = false;
        reeling = false;
        charged = false;
        overdrawFlash = 0;
        fishingCharge = DEFAULT_FISHING_CHARGE;
        swingTicks = 0;
    }
}
