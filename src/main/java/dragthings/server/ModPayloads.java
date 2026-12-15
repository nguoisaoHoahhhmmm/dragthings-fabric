package dragthings.server;

import dragthings.network.ArmGrabPayload;
import dragthings.network.ArmStatePayload;
import dragthings.network.BowActionPayload;
import dragthings.network.BowAimPayload;
import dragthings.network.BowPoseSyncPayload;
import dragthings.network.BowStatePayload;
import dragthings.network.ShieldGuardPayload;
import dragthings.network.BundleEjectPayload;
import dragthings.network.DragItemPayload;
import dragthings.network.EatItemPayload;
import dragthings.network.EquipArmorPayload;
import dragthings.network.EnderChestSyncPayload;
import dragthings.network.FrameItemPayload;
import dragthings.network.MobDragPayload;
import dragthings.network.PlaceBlockPayload;
import dragthings.network.PlaceHangingPayload;
import dragthings.network.RitualProgressPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Registers every payload type. Must run before any receiver is registered. */
public final class ModPayloads {

    private ModPayloads() {}

    public static void register() {
        // Client -> Server
        PayloadTypeRegistry.playC2S().register(DragItemPayload.TYPE, DragItemPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(MobDragPayload.TYPE, MobDragPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PlaceBlockPayload.TYPE, PlaceBlockPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PlaceHangingPayload.TYPE, PlaceHangingPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(FrameItemPayload.TYPE, FrameItemPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(EatItemPayload.TYPE, EatItemPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(EquipArmorPayload.TYPE, EquipArmorPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ArmGrabPayload.TYPE, ArmGrabPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BundleEjectPayload.TYPE, BundleEjectPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BowActionPayload.TYPE, BowActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BowAimPayload.TYPE, BowAimPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ShieldGuardPayload.TYPE, ShieldGuardPayload.CODEC);

        // Server -> Client
        PayloadTypeRegistry.playS2C().register(RitualProgressPayload.TYPE, RitualProgressPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ArmStatePayload.TYPE, ArmStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(EnderChestSyncPayload.TYPE, EnderChestSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BowStatePayload.TYPE, BowStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BowPoseSyncPayload.TYPE, BowPoseSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ShieldGuardPayload.TYPE, ShieldGuardPayload.CODEC);
    }
}