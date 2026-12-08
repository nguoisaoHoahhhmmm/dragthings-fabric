package dragthings.client.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dragthings.client.DragThingsConfig;
import com.mojang.blaze3d.platform.InputConstants;
import dragthings.client.ItemDragHandler;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A billboard above a filled map, painting or book that shows its picture or text.
 * Shown for the item you are dragging and, optionally, for the one you look at.
 *
 * This class decides WHEN and WHERE; PreviewPanel draws the frame and
 * MapPreview / PaintingPreview draw the picture. The on/off switches are in
 * the Cloth config (category "preview").
 */
public final class PreviewBillboardRenderer {

    private static final double MAX_DISTANCE = 16.0;
    /** Blocks between the item and the bottom of the panel. */
    /** World size of one GUI pixel at 2.5 blocks away. */
    private static final float PIXEL_SIZE = 0.006f;
    private static final float OPEN_SECONDS = 0.35f;
    private static final float CLOSE_SECONDS = 0.2f;

    private static KeyMapping prevPageKey;
    private static KeyMapping nextPageKey;

    private static ItemEntity shown = null;
    private static float appear = 0f;
    private static long lastNanos = 0L;

    private PreviewBillboardRenderer() {}

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(PreviewBillboardRenderer::render);

        // Left / right arrow turn the page of a book that is being previewed.
        prevPageKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.dragthings.preview_prev_page",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT,
                "key.categories.dragthings"));
        nextPageKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.dragthings.preview_next_page",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT,
                "key.categories.dragthings"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // Always use the clicks up, so they do not pile up while no book is shown.
            boolean book = mc.screen == null && shown != null && appear > 0f && BookPreview.matches(shown.getItem());
            while (prevPageKey.consumeClick()) { if (book) BookPreview.turn(-1); }
            while (nextPageKey.consumeClick()) { if (book) BookPreview.turn(1); }
        });
    }

    /** True when the preview needs Shift, so the tooltip can show a "[Shift] for preview" hint. */
    public static boolean requiresShift() {
        return cfg().requireShift;
    }

    /** True for a map or painting whose preview is switched on. */
    public static boolean isPreviewable(ItemStack stack) {
        if (!cfg().enabled) return false;
        if (MapPreview.matches(stack)) return cfg().maps;
        if (PaintingPreview.matches(stack)) return cfg().paintings;
        if (BookPreview.matches(stack)) return cfg().books;
        return false;
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (!cfg().enabled || mc.level == null || mc.player == null || ctx.consumers() == null) {
            reset();
            return;
        }

        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0f : Math.min((now - lastNanos) / 1_000_000_000f, 0.05f);
        lastNanos = now;

        ItemEntity target = pickTarget(mc);
        if (target != null) {
            if (target != shown) BookPreview.resetPaging();
            shown = target;
            appear = Math.min(1f, appear + dt / OPEN_SECONDS);
        } else {
            appear = Math.max(0f, appear - dt / CLOSE_SECONDS);
        }
        if (shown == null || appear <= 0f) {
            if (appear <= 0f) shown = null;
            return;
        }
        if (!shown.isAlive() || !isPreviewable(shown.getItem())) {
            reset();
            return;
        }

        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        Vec3 cam = ctx.camera().getPosition();
        Vec3 anchor = shown.getPosition(partial).add(0, DragThingsConfig.get().preview.heightAbove / 100f, 0);
        double dist = cam.distanceTo(anchor);
        if (dist > MAX_DISTANCE) return;

        ItemStack stack = shown.getItem();
        PreviewContent content;
        if (MapPreview.matches(stack)) content = MapPreview.of(mc, stack);
        else if (BookPreview.matches(stack)) content = BookPreview.of(stack);
        else content = PaintingPreview.of(mc, stack);

        float s = PIXEL_SIZE * DragThingsConfig.get().preview.scale / 100f * Mth.clamp((float) dist / 2.5f, 0.7f, 3f);
        PoseStack ps = ctx.matrixStack();
        ps.pushPose();
        ps.translate(anchor.x - cam.x, anchor.y - cam.y, anchor.z - cam.z);
        ps.mulPose(ctx.camera().rotation());   // face the camera
        ps.scale(s, -s, s);                    // one unit = one GUI pixel, y down
        PreviewPanel.draw(mc, ps, ctx.consumers(), appear, stack.getHoverName(), content, stack.getRarity());
        ps.popPose();
    }

    /** The map / painting being dragged, else (optionally) the one being hovered. */
    private static ItemEntity pickTarget(Minecraft mc) {
        if (cfg().requireShift && !isShiftDown(mc)) return null;
        ItemEntity dragged = ItemDragHandler.getDraggedItem();
        if (dragged != null) return isPreviewable(dragged.getItem()) ? dragged : null;
        if (!cfg().showOnHover) return null;
        ItemEntity hovered = ItemDragHandler.getHoveredItem();
        return hovered != null && isPreviewable(hovered.getItem()) ? hovered : null;
    }

    private static boolean isShiftDown(Minecraft mc) {
        long window = mc.getWindow().getWindow();
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private static DragThingsConfig.PreviewConfig cfg() {
        return DragThingsConfig.get().preview;
    }

    private static void reset() {
        shown = null;
        appear = 0f;
        lastNanos = 0L;
    }
}
