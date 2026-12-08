package dragthings.server;

import dragthings.network.EquipArmorPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server side of "equip armor": wears an armor item entity lying in the world. */
public final class EquipArmorHandler {

    private EquipArmorHandler() {}

    private static final int COOLDOWN_TICKS = 10;
    private static final Map<UUID, Long> lastEquipTick = new ConcurrentHashMap<>();

    /** Helmet, chestplate, leggings, boots (also elytra, carved pumpkin, mob heads). */
    public static boolean isArmor(ItemStack stack) {
        Equipable e = Equipable.get(stack);
        return e != null && e.getEquipmentSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
    }

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                lastEquipTick.remove(handler.player.getUUID()));

        ServerPlayNetworking.registerGlobalReceiver(EquipArmorPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null || !(player.level() instanceof ServerLevel level)) return;

                    Entity entity = level.getEntity(payload.entityId());
                    if (!(entity instanceof ItemEntity itemEntity) || !itemEntity.isAlive()) return;

                    long now = level.getGameTime();
                    Long last = lastEquipTick.get(player.getUUID());
                    if (last != null && now - last < COOLDOWN_TICKS) return;

                    double distSq = player.distanceToSqr(
                            itemEntity.getX(), itemEntity.getY(), itemEntity.getZ());
                    if (distSq > DragConstants.eatReachSq()) return;

                    ItemStack stack = itemEntity.getItem().copy();
                    Equipable equipable = Equipable.get(stack);
                    if (equipable == null || !isArmor(stack)) return;
                    EquipmentSlot slot = equipable.getEquipmentSlot();

                    ItemStack old = player.getItemBySlot(slot);
                    // Curse of binding: the worn piece cannot be swapped out (creative ignores it).
                    if (!old.isEmpty() && !player.isCreative()
                            && EnchantmentHelper.has(old, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
                        return;
                    }

                    player.setItemSlot(slot, stack.copyWithCount(1));
                    lastEquipTick.put(player.getUUID(), now);

                    stack.shrink(1);
                    if (stack.isEmpty()) itemEntity.discard();
                    else itemEntity.setItem(stack); // copy, so clients get the new count

                    // The piece that was worn drops where the new one lay.
                    if (!old.isEmpty()) {
                        ItemEntity dropped = new ItemEntity(level,
                                itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), old.copy());
                        dropped.setDeltaMovement(0, 0.15, 0);
                        level.addFreshEntity(dropped);
                    }

                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            equipable.getEquipSound().value(), SoundSource.PLAYERS, 1.0F, 1.0F);

                    if (DragSessionRegistry.getOwned(payload.entityId(), player) != null) {
                        DragItemHandler.cleanupWithoutThrow(player, payload.entityId());
                    }
                }));
    }
}
