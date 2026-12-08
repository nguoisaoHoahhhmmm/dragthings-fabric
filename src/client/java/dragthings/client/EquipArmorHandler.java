package dragthings.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragthings.network.EquipArmorPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * Hold-to-equip for armor lying in the world. Separate from eating (R):
 * its own key (V by default, rebindable) and its own progress.
 *
 * After one equip the key has to be released before another can start.
 * Otherwise the piece that was just swapped off drops at the same spot,
 * becomes the hovered item, and a held key would put it straight back on.
 */
public class EquipArmorHandler {

    private static KeyMapping equipKey;

    private static ItemEntity hovered = null;
    private static int holdTicks = 0;
    private static boolean waitRelease = false;

    private static final int HOLD_TICKS = 10; // 0.5s

    /** Helmet, chestplate, leggings, boots (also elytra, carved pumpkin, mob heads). */
    public static boolean isArmor(ItemStack stack) {
        Equipable e = Equipable.get(stack);
        return e != null && e.getEquipmentSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
    }

    public static String keyLabel() {
        return equipKey == null ? "V" : equipKey.getTranslatedKeyMessage().getString();
    }

    public static ItemEntity getHovered() { return hovered; }
    public static boolean isHolding() { return hovered != null && holdTicks > 0; }
    public static float getProgress() { return Math.min(1f, holdTicks / (float) HOLD_TICKS); }

    public static void init() {
        equipKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.dragthings.equip_armor",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V,
                "key.categories.dragthings"
        ));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { reset(); waitRelease = false; });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            if (!equipKey.isDown()) waitRelease = false;
            if (waitRelease) { reset(); return; }

            if (ItemDragHandler.isDragging()) { reset(); return; }

            ItemEntity candidate = ItemDragHandler.getHoveredItem();
            if (candidate == null || !isArmor(candidate.getItem())) { reset(); return; }

            if (candidate != hovered) {
                hovered = candidate;
                holdTicks = 0;
            }

            if (equipKey.isDown()) {
                holdTicks++;
                if (holdTicks >= HOLD_TICKS) {
                    ClientPlayNetworking.send(new EquipArmorPayload(hovered.getId()));
                    waitRelease = true;
                    reset();
                }
            } else {
                holdTicks = 0;
            }
        });
    }

    private static void reset() {
        hovered = null;
        holdTicks = 0;
    }
}