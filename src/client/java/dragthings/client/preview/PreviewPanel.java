package dragthings.client.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragthings.client.gui.tooltip.TooltipPanelFrame;
import dragthings.client.gui.tooltip.TooltipSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * The frame around a preview: two animated dividers, a dark backdrop with a
 * thin border, the item name on top and an optional caption underneath.
 *
 * Drawn into a PoseStack that is already placed in the world, turned toward
 * the camera, and scaled so one unit = one GUI pixel (y down). The panel's
 * origin is the middle of its BOTTOM edge, so it grows upward, like the
 * container preview.
 */
final class PreviewPanel {

    private static final int PAD = 8;
    private static final int TITLE_H = 14;
    private static final int CAPTION_H = 12;
    private static final int DIVIDER_GAP = 8;
    private static final int DIVIDER_EXTRA_W = 28;

    private static final float Z_BACK = 0f;
    private static final float Z_BORDER = 0.2f;
    private static final float Z_LINE = 0.2f;
    private static final float Z_TEXT = 3.5f;

    private PreviewPanel() {}

    static void draw(Minecraft mc, PoseStack ps, MultiBufferSource buffers,
                     float appear, Component title, PreviewContent content,
                     net.minecraft.world.item.Rarity rarity) {
        Font font = mc.font;
        Matrix4f m = ps.last().pose();

        float lineT = Mth.clamp(appear / 0.4f, 0f, 1f);
        float openT = Mth.clamp((appear - 0.4f) / 0.6f, 0f, 1f);
        openT = openT * openT * (3f - 2f * openT);
        int a = Math.round(255f * openT);

        Component caption = content.caption();
        int w = content.width() + 2 * PAD;
        int h = PAD + TITLE_H + content.height() + (caption != null ? CAPTION_H : 0) + PAD;
        float left = -w / 2f;
        float top = -h;

        // Dividers. Always ask the buffer source for a fresh consumer: keeping
        // one across a call that asks for another RenderType ends the open
        // builder and the old consumer then throws "Not building!".
        float halfW = (w / 2f + DIVIDER_EXTRA_W) * lineT;
        TooltipPanelFrame.divider(mc, buffers.getBuffer(RenderType.gui()), m, 0f, halfW,
                top - DIVIDER_GAP - TooltipSettings.lineThickness(), Z_LINE, lineT, rarity);
        TooltipPanelFrame.divider(mc, buffers.getBuffer(RenderType.gui()), m, 0f, halfW,
                DIVIDER_GAP, Z_LINE, lineT, rarity);
        if (a < 8) return;

        // Same frame/backdrop as the tooltip (style + resource-pack aware).
        TooltipPanelFrame.draw(mc, buffers.getBuffer(RenderType.gui()), m,
                left, top, left + w, top + h, openT, rarity);

        // Name, centered
        font.drawInBatch(title, -font.width(title) / 2f, top + PAD, (a << 24) | 0xFFFFFF, true,
                new Matrix4f(m).translate(0f, 0f, Z_TEXT), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);

        // The picture
        float contentX = -content.width() / 2f;
        float contentY = top + PAD + TITLE_H;
        if (openT >= 0.35f) {
            content.draw(mc, ps, buffers, contentX, contentY, openT);
        }

        if (caption != null && a >= 120) {
            font.drawInBatch(caption, -font.width(caption) / 2f, contentY + content.height() + 3,
                    (a << 24) | 0xAAAAAA, false,
                    new Matrix4f(m).translate(0f, 0f, Z_TEXT), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        }
    }

    /** A flat colored rectangle. Shared with the content classes. */
    static void rect(MultiBufferSource buffers, Matrix4f m, float x1, float y1, float x2, float y2,
                     float z, int argb) {
        VertexConsumer vc = buffers.getBuffer(RenderType.gui());
        vc.addVertex(m, x1, y1, z).setColor(argb);
        vc.addVertex(m, x1, y2, z).setColor(argb);
        vc.addVertex(m, x2, y2, z).setColor(argb);
        vc.addVertex(m, x2, y1, z).setColor(argb);
    }
}
