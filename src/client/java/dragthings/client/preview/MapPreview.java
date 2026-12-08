package dragthings.client.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.joml.Matrix4f;

/**
 * Preview of a filled map: its picture, drawn by the game's own map renderer
 * (so decorations and colours match the map in your hand or in a frame).
 *
 * The client only has a map's pixels once the server has sent them. The server
 * sends them when you start dragging a map, so a map you have never held or
 * dragged shows a "drag to load" placeholder instead of a blank picture.
 */
final class MapPreview implements PreviewContent {

    /** The map picture itself is 128 x 128; the renderer adds a 7 px border around it. */
    private static final int MAP_SIZE = 128;
    private static final int BORDER = 7;
    private static final int SIZE = MAP_SIZE + 2 * BORDER;

    private static final float Z_CONTENT = 1.0f;
    private static final float Z_TEXT = 3.5f;

    private final MapId id;
    private final MapItemSavedData data;

    private MapPreview(MapId id, MapItemSavedData data) {
        this.id = id;
        this.data = data;
    }

    static boolean matches(ItemStack stack) {
        return stack.is(Items.FILLED_MAP);
    }

    static MapPreview of(Minecraft mc, ItemStack stack) {
        MapId id = stack.get(DataComponents.MAP_ID);
        MapItemSavedData data = (id == null || mc.level == null) ? null : mc.level.getMapData(id);
        return new MapPreview(id, data);
    }

    @Override public int width()  { return SIZE; }
    @Override public int height() { return SIZE; }

    @Override
    public Component caption() {
        if (id == null) return Component.literal("Empty map");
        if (data == null) return Component.literal("Map #" + id.id() + "  -  drag it to load");
        return Component.literal("Map #" + id.id() + "  -  scale 1:" + (1 << data.scale));
    }

    @Override
    public void draw(Minecraft mc, PoseStack ps, MultiBufferSource buffers, float x, float y, float openT) {
        if (data == null || id == null) {
            drawPlaceholder(mc, ps, buffers, x, y, openT);
            return;
        }
        ps.pushPose();
        ps.translate(x, y, Z_CONTENT);
        mc.gameRenderer.getMapRenderer().render(ps, buffers, id, data, false, 0xF000F0);
        ps.popPose();
    }

    private static void drawPlaceholder(Minecraft mc, PoseStack ps, MultiBufferSource buffers,
                                        float x, float y, float openT) {
        Matrix4f m = ps.last().pose();
        int alpha = Math.round(0x80 * openT);
        PreviewPanel.rect(buffers, m, x + BORDER, y + BORDER, x + BORDER + MAP_SIZE, y + BORDER + MAP_SIZE,
                Z_CONTENT, (alpha << 24) | 0x707070);

        Font font = mc.font;
        Component text = Component.literal("?");
        int a = Math.round(255f * openT);
        ps.pushPose();
        ps.translate(x + SIZE / 2f, y + SIZE / 2f, Z_TEXT);
        ps.scale(4f, 4f, 1f);
        font.drawInBatch(text, -font.width(text) / 2f, -font.lineHeight / 2f, (a << 24) | 0xFFFFFF, true,
                ps.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        ps.popPose();
    }
}
