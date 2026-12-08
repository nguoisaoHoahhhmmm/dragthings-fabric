package dragthings.ritual;

import dragthings.Dragthings;
import dragthings.config.GameplayConfig;
import dragthings.config.RitualConfig;
import dragthings.ritual.fluid.BottleFill;
import dragthings.ritual.fluid.BucketFill;
import dragthings.ritual.fluid.CauldronFill;
import dragthings.ritual.fluid.FluidFiller;
import dragthings.ritual.fluid.FluidHit;
import dragthings.ritual.fluid.FluidProbe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fluid fill ritual: drag an empty bucket, a glass bottle or a cauldron
 * through water, lava or powder snow to fill it.
 *
 * This class only follows the dragged item and decides when to act; what each
 * item turns into lives in dragthings.ritual.fluid ({@link BucketFill},
 * {@link BottleFill}, {@link CauldronFill}).
 */
public final class FluidFillRitual {

    private static final List<FluidFiller> FILLERS =
            List.of(new BucketFill(), new BottleFill(), new CauldronFill());

    private static final Map<Integer, ServerPlayer> active   = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer>      cooldown = new ConcurrentHashMap<>();

    // rituals.json, section "fluidFill"
    private static RitualConfig.FluidFill cfg() { return GameplayConfig.rituals().fluidFill; }

    private FluidFillRitual() {}

    /** Should dragging this stack start the ritual? */
    public static boolean accepts(ItemStack stack) {
        for (FluidFiller filler : FILLERS) {
            if (filler.accepts(stack)) return true;
        }
        return false;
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

            if (!cooldown.containsKey(itemId) && tryFill(level, player, item)) {
                cooldown.put(itemId, cfg().cooldownTicks);
            }
        }
    }

    private static boolean tryFill(ServerLevel level, ServerPlayer player, ItemEntity item) {
        FluidHit hit = FluidProbe.probe(level, item);
        if (hit == null) return false;

        ItemStack stack = item.getItem();
        for (FluidFiller filler : FILLERS) {
            if (!filler.enabled(cfg()) || !filler.accepts(stack)) continue;

            ItemStack filled = filler.fillOne(level, player, stack, hit);
            if (filled.isEmpty()) continue;

            if (stack.getCount() == 1) {
                // Swap in place, so the player keeps dragging the filled item.
                item.setItem(filled);
            } else {
                // Fill one of the stack; the filled one drops out next to the rest.
                RitualUtil.shrinkOrDiscard(item, 1);
                RitualUtil.spawnResult(level, item, filled);
            }

            level.playSound(null, item.blockPosition(), filler.sound(hit), SoundSource.BLOCKS, 1f, 1f);
            level.sendParticles(hit.kind().particle,
                    item.getX(), item.getY() + 0.3, item.getZ(), 10, 0.25, 0.2, 0.25, 0.05);

            Dragthings.LOGGER.debug("Fluid fill ritual: {} -> {} in {} (item #{})",
                    stack.getHoverName().getString(), filled.getHoverName().getString(),
                    hit.kind(), item.getId());
            return true;
        }
        return false;
    }
}
