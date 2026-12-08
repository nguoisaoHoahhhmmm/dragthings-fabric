package dragthings.client.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;

/**
 * What a preview panel shows inside its frame (a map picture, a painting...).
 * The panel draws the frame, title and caption; this draws only the picture.
 */
interface PreviewContent {

    /** Width of the picture area in GUI pixels. Must not change between frames. */
    int width();

    /** Height of the picture area in GUI pixels. Must not change between frames. */
    int height();

    /** One short line under the picture, or null for none. May change every frame. */
    Component caption();

    /**
     * Draws the picture with its top-left at (x, y) in the panel's pixel space
     * (y down, +z toward the camera).
     *
     * @param openT 0..1 open animation, for fading
     */
    void draw(Minecraft mc, PoseStack ps, MultiBufferSource buffers, float x, float y, float openT);
}
