package dragthings.server;

import dragthings.Dragthings;
import dragthings.config.GameplayConfig;
import dragthings.network.FrameItemPayload;
import dragthings.network.PlaceBlockPayload;
import dragthings.network.PlaceHangingPayload;
import dragthings.ritual.FurnaceRitual;
import dragthings.ritual.fluid.FilledCauldron;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Server handling for the release actions that use a dragged item:
 * placing a BlockItem, placing a painting / item frame, or putting an item
 * into an empty item frame.
 */
public final class PlaceBlockHandler {

    private PlaceBlockHandler() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(PlaceBlockPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null || !(player.level() instanceof ServerLevel sl)) return;
                    if (player.isSpectator()) return;
                    if (!GameplayConfig.physics().enableBlockPlacement) return;
                    if (GameplayConfig.physics().placeRequiresShift && !player.isShiftKeyDown()) return;
                    BlockPos pos = payload.blockPos();
                    double distSq = player.distanceToSqr(
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                    if (distSq > DragConstants.placeReachSq()) {
                        Dragthings.LOGGER.warn("Player {} tried to place block too far away ({} blocks²)",
                                player.getName().getString(), (int) distSq);
                        return;
                    }

                    // Source must be an ItemEntity holding a BlockItem
                    // The source must be an entity this player is actually
                    // dragging — not any item lying within reach.
                    if (DragSessionRegistry.getOwned(payload.entityId(), player) == null) return;
                    Entity entity = sl.getEntity(payload.entityId());
                    if (!(entity instanceof ItemEntity itemEntity)) return;
                    if (!(itemEntity.getItem().getItem() instanceof BlockItem blockItem)) return;
                    // Command blocks, jigsaws and the like are for operators, as in vanilla.
                    if (blockItem.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) return;
                    if (itemEntity.getItem().is(DragTags.UNPLACEABLE_ITEMS)) return;

                    // Target inside world bounds
                    if (!sl.isInWorldBounds(pos)) return;
                    // Spawn protection and adventure mode, like any other block placing.
                    if (!sl.mayInteract(player, pos)
                            || player.blockActionRestricted(sl, pos, player.gameMode.getGameModeForPlayer())) return;
                    ItemStack stack = itemEntity.getItem().copyWithCount(1);
                    // A burning furnace is only lit as an item: the placed block starts normal.
                    CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
                    if (cmd != null && cmd.value() == FurnaceRitual.LIT_MODEL_DATA) {
                        stack.remove(DataComponents.CUSTOM_MODEL_DATA);
                    }

                    // hit offsets are client-supplied; keep them inside the
                    // block to avoid impossible placement positions.
                    float hitX = clamp01(payload.hitX());
                    float hitY = clamp01(payload.hitY());
                    float hitZ = clamp01(payload.hitZ());
                    Vec3 hitVec = Vec3.atLowerCornerOf(pos).add(hitX, hitY, hitZ);
                    BlockHitResult serverHit = new BlockHitResult(hitVec, payload.face(), pos, false);
                    // Claim / protection mods hook this event. Anything but PASS means "no".
                    if (UseBlockCallback.EVENT.invoker().interact(player, sl, InteractionHand.MAIN_HAND, serverHit)
                            != InteractionResult.PASS) return;
                    BlockPlaceContext ctx = new BlockPlaceContext(
                            sl, player, InteractionHand.MAIN_HAND, stack, serverHit);

                    BlockState state = blockItem.getBlock().getStateForPlacement(ctx);
                    if (state == null) return;
                    // A cauldron marked as filled places as a full cauldron.
                    state = FilledCauldron.applyOnPlacement(stack, state);
                    if (!state.canSurvive(sl, pos)) return;
                    if (!sl.getBlockState(pos).canBeReplaced(ctx)) return;
                    // Not inside a player or mob, like vanilla BlockItem.canPlace.
                    if (!sl.isUnobstructed(state, pos, CollisionContext.of(player))) return;

                    // DoublePlantBlock.getStateForPlacement does not check the
                    // space above, so a half-placed plant would be left behind.
                    if (state.getBlock() instanceof DoublePlantBlock) {
                        BlockPos above = pos.above();
                        if (!sl.isInWorldBounds(above) || !sl.getBlockState(above).canBeReplaced()) return;
                    }

                    // ── Place the block ──────────────────────────────────
                    sl.setBlock(pos, state, Block.UPDATE_ALL);

                    // setPlacedBy places the other half of multi-block
                    // blocks (doors, beds, tall plants), as vanilla
                    // BlockItem.place() does.
                    BlockState placed = sl.getBlockState(pos);
                    placed.getBlock().setPlacedBy(sl, pos, placed, player, stack);

                    // setBlock() only creates an empty BlockEntity; copy item
                    // components (e.g. chest contents from ChestLootRitual).
                    BlockEntity placedBe = sl.getBlockEntity(pos);
                    if (placedBe != null) {
                        placedBe.applyComponentsFromItemStack(stack);
                    }

                    // Server-side sound so other players hear it
                    SoundType snd = state.getSoundType();
                    sl.playSound(null,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            snd.getPlaceSound(), SoundSource.BLOCKS,
                            (snd.getVolume() + 1f) / 2f, snd.getPitch() * 0.8f);

                    // Consume one item; discard if empty
                    // A copy, so the new count is synced to clients.
                    ItemStack entityStack = itemEntity.getItem().copy();
                    entityStack.shrink(1);
                    if (entityStack.isEmpty()) {
                        itemEntity.discard();
                    } else {
                        itemEntity.setItem(entityStack);
                        // No longer being dragged: restore physics
                        itemEntity.setNoGravity(false);
                        itemEntity.noPhysics = false;
                    }

                    // The client does not send a drag-release packet when it
                    // places a block, so close the server session here too.
                    DragItemHandler.cleanupWithoutThrow(player, payload.entityId());

                    Dragthings.LOGGER.debug("Server placed {} @ {} for player {}",
                            state.getBlock(), pos, player.getName().getString());
                }));

        // Paintings and item frames are entities, not BlockItems. Let the item's
        // own useOn run on the server so vanilla picks the variant, applies
        // custom entity data, and checks the wall space.
        ServerPlayNetworking.registerGlobalReceiver(PlaceHangingPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null || !(player.level() instanceof ServerLevel level)) return;
                    placeHanging(player, level, payload);
                }));

        // Releasing a dragged item at an empty item frame puts one item in it.
        ServerPlayNetworking.registerGlobalReceiver(FrameItemPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null || !(player.level() instanceof ServerLevel level)) return;
                    putInFrame(player, level, payload);
                }));
    }

    // ── Hanging entities (paintings, item frames) ──────────────────────────

    private static void placeHanging(ServerPlayer player, ServerLevel level,
                                     PlaceHangingPayload payload) {
        ItemEntity itemEntity = ownedDraggedItem(player, level, payload.entityId());
        if (itemEntity == null) return;

        // The client already stopped dragging, so every otherwise valid but
        // failed attempt must end the server session too; otherwise the item
        // would stay frozen in mid-air.
        if (!placeAllowed(player)
                || !(itemEntity.getItem().getItem() instanceof HangingEntityItem)
                || itemEntity.getItem().is(DragTags.UNPLACEABLE_ITEMS)
                || !validHangingSpot(player, level, payload)) {
            abortPlacement(player, itemEntity);
            return;
        }

        BlockPos supportPos = payload.blockPos();
        Direction face = payload.face();
        // Use the clicked wall as the block, not the air block in front of it:
        // HangingEntityItem.useOn() adds the face normal itself.
        Vec3 hitVec = Vec3.atCenterOf(supportPos).relative(face, 0.5);
        BlockHitResult serverHit = new BlockHitResult(hitVec, face, supportPos, false);
        if (UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, serverHit)
                != InteractionResult.PASS) {
            abortPlacement(player, itemEntity);
            return;
        }

        // A copy, so the stack only shrinks if the placement actually happened.
        ItemStack useStack = itemEntity.getItem().copyWithCount(1);
        InteractionResult result = useStack.getItem().useOn(
                new UseOnContext(level, player, InteractionHand.MAIN_HAND, useStack, serverHit));
        if (!result.consumesAction() || !useStack.isEmpty()) {
            abortPlacement(player, itemEntity);
            return;
        }

        consumeDraggedItem(player, itemEntity);
        Dragthings.LOGGER.debug("Server placed hanging entity from item #{} for player {}",
                payload.entityId(), player.getName().getString());
    }

    private static boolean validHangingSpot(ServerPlayer player, ServerLevel level,
                                            PlaceHangingPayload payload) {
        BlockPos supportPos = payload.blockPos();
        Direction face = payload.face();
        // Hanging entities need a wall, never the top or bottom of a block.
        if (face.getAxis().isVertical()) return false;
        BlockPos targetPos = supportPos.relative(face);
        if (!level.isInWorldBounds(supportPos) || !level.isInWorldBounds(targetPos)) return false;
        if (player.distanceToSqr(Vec3.atCenterOf(supportPos)) > DragConstants.placeReachSq()) {
            Dragthings.LOGGER.warn("Player {} tried to place a hanging entity too far away",
                    player.getName().getString());
            return false;
        }
        return level.mayInteract(player, supportPos)
                && !player.blockActionRestricted(
                        level, supportPos, player.gameMode.getGameModeForPlayer());
    }

    // ── Item frames ────────────────────────────────────────────────────────

    private static void putInFrame(ServerPlayer player, ServerLevel level,
                                   FrameItemPayload payload) {
        ItemEntity itemEntity = ownedDraggedItem(player, level, payload.entityId());
        if (itemEntity == null) return;

        Entity target = level.getEntity(payload.frameEntityId());
        if (!placeAllowed(player)
                || !(target instanceof ItemFrame frame) || frame.isRemoved() || !frame.isAlive()
                || !frame.getItem().isEmpty()
                || player.distanceToSqr(frame.position()) > DragConstants.placeReachSq()
                || !level.mayInteract(player, frame.blockPosition())) {
            abortPlacement(player, itemEntity);
            return;
        }

        // Same guard as vanilla: a map already tracked by too many frames
        // refuses to go into another one.
        ItemStack one = itemEntity.getItem().copyWithCount(1);
        if (one.is(Items.FILLED_MAP)) {
            MapItemSavedData data = MapItem.getSavedData(one, level);
            if (data != null && data.isTrackedCountOverLimit(256)) {
                abortPlacement(player, itemEntity);
                return;
            }
        }

        // setItem() plays the add-item sound and updates map tracking itself.
        frame.setItem(one);
        frame.gameEvent(GameEvent.BLOCK_CHANGE, player);
        consumeDraggedItem(player, itemEntity);
        Dragthings.LOGGER.debug("Server put item into frame #{} for player {}",
                payload.frameEntityId(), player.getName().getString());
    }

    // ── Shared helpers ─────────────────────────────────────────────────────

    private static boolean placeAllowed(ServerPlayer player) {
        if (player.isSpectator()) return false;
        if (!GameplayConfig.physics().enableBlockPlacement) return false;
        return !GameplayConfig.physics().placeRequiresShift || player.isShiftKeyDown();
    }

    /** The entity, only when this player is actually dragging it. */
    private static ItemEntity ownedDraggedItem(ServerPlayer player, ServerLevel level, int entityId) {
        if (DragSessionRegistry.getOwned(entityId, player) == null) return null;
        if (level.getEntity(entityId) instanceof ItemEntity item && item.isAlive()) return item;
        return null;
    }

    /** Removes one item after a successful placement and ends the drag session. */
    private static void consumeDraggedItem(ServerPlayer player, ItemEntity itemEntity) {
        ItemStack remaining = itemEntity.getItem().copy();
        remaining.shrink(1);
        if (remaining.isEmpty()) {
            itemEntity.discard();
        } else {
            // A copy, so the new count is sent to clients.
            itemEntity.setItem(remaining);
            itemEntity.setNoGravity(false);
            itemEntity.noPhysics = false;
            itemEntity.setPickUpDelay(10);
        }
        // Placement does not send a drag-release packet, so stop the session here.
        DragItemHandler.cleanupWithoutThrow(player, itemEntity.getId());
    }

    /** Ends a drag whose placement was rejected, dropping the item normally. */
    private static void abortPlacement(ServerPlayer player, ItemEntity itemEntity) {
        itemEntity.setNoGravity(false);
        itemEntity.noPhysics = false;
        itemEntity.setPickUpDelay(10);
        itemEntity.hurtMarked = true;
        DragItemHandler.cleanupWithoutThrow(player, itemEntity.getId());
    }

    private static float clamp01(float value) {
        if (!Float.isFinite(value)) return 0.5f;
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}