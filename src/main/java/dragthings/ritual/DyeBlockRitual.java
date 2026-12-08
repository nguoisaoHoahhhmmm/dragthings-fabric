package dragthings.ritual;

import dragthings.Dragthings;
import dragthings.config.GameplayConfig;
import dragthings.config.RitualConfig;
import dragthings.ritual.dye.DyedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dye ritual: drag a dye into a placed block to change its colour. Works on
 * wool, carpet, concrete, terracotta, glass, beds, banners, shulker boxes
 * and candles (see {@link DyedBlocks}). One dye colours one block; the
 * stack you are dragging keeps going, so a stack paints many blocks.
 */
public final class DyeBlockRitual {

    private static final Map<Integer, ServerPlayer> active   = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer>      cooldown = new ConcurrentHashMap<>();

    // rituals.json, section "dyeBlock"
    private static RitualConfig.DyeBlock cfg() { return GameplayConfig.rituals().dyeBlock; }

    private DyeBlockRitual() {}

    public static boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof DyeItem;
    }

    public static void onStartDrag(int entityId, ServerLevel level, ServerPlayer player) {
        if (!cfg().enabled) return;
        active.put(entityId, player);
    }

    public static void onRelease(int entityId) {
        active.remove(entityId);
        cooldown.remove(entityId);
    }

    public static void tick() {
        cooldown.replaceAll((id, ticks) -> ticks - 1);
        cooldown.values().removeIf(ticks -> ticks <= 0);

        if (active.isEmpty()) return;

        Iterator<Map.Entry<Integer, ServerPlayer>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ServerPlayer> entry = it.next();
            int itemId = entry.getKey();
            ServerPlayer player = entry.getValue();

            if (player.isRemoved() || !(player.level() instanceof ServerLevel level)) {
                it.remove();
                cooldown.remove(itemId);
                continue;
            }
            if (!(level.getEntity(itemId) instanceof ItemEntity item) || !item.isAlive()) {
                it.remove();
                cooldown.remove(itemId);
                continue;
            }

            if (!cooldown.containsKey(itemId) && tryDye(level, player, item)) {
                cooldown.put(itemId, cfg().cooldownTicks);
            }
        }
    }

    private static boolean tryDye(ServerLevel level, ServerPlayer player, ItemEntity item) {
        ItemStack stack = item.getItem();
        if (!(stack.getItem() instanceof DyeItem dyeItem)) return false;
        DyeColor color = dyeItem.getDyeColor();

        // Every block the item overlaps (slightly widened, so touching counts).
        AABB box = item.getBoundingBox().inflate(cfg().touchDistance);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);

        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockPos at = pos.immutable();
            if (!level.mayInteract(player, at)
                    || player.blockActionRestricted(level, at, player.gameMode.getGameModeForPlayer())) {
                continue;
            }
            if (!DyedBlocks.dye(level, at, color)) continue;

            if (!player.getAbilities().instabuild) {
                RitualUtil.shrinkOrDiscard(item, 1);
            }
            level.playSound(null, at, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1f, 1f);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)),
                    at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.05);

            Dragthings.LOGGER.debug("Dye ritual: {} dyed {} at {}", player.getName().getString(),
                    color.getName(), at);
            return true;
        }
        return false;
    }
}
