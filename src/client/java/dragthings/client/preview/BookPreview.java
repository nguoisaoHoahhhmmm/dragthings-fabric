package dragthings.client.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Preview of a written book or a book and quill: the game's own open-book
 * picture with the text of one page on it. The page turns by itself every few
 * seconds, so the whole book can be read without picking it up. The left and
 * right arrow keys (rebindable) turn it by hand; the automatic turning waits
 * a while afterwards so a page being read is not taken away.
 *
 * The page area, line height and line count are the ones the book screen uses.
 * Everything comes from components the client already has, so nothing is sent
 * over the network.
 */
final class BookPreview implements PreviewContent {

    private static final ResourceLocation BOOK_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/book.png");

    /** The open book in the texture file is 192 x 192, inside a 256 x 256 file. */
    private static final int BOOK_SIZE = 192;
    private static final int TEX_SIZE = 256;

    // Where the book screen puts the text, measured from the top-left of the picture
    private static final int TEXT_X = 36;
    private static final int TEXT_Y = 30;
    private static final int TEXT_WIDTH = 114;
    private static final int MAX_LINES = 14;
    private static final int LINE_HEIGHT = 9;

    private static final long PAGE_MS = 5000L;
    /** After a manual turn, the automatic turning pauses for this long. */
    private static final long MANUAL_PAUSE_MS = 15000L;

    // Paging is shared by every frame, because a BookPreview is built again each frame.
    private static int page = 0;
    private static long nextAutoTurn = 0L;

    private static final float Z_CONTENT = 1.0f;
    private static final float Z_TEXT = 1.6f;

    private final List<Component> pages;
    private final String author;

    private BookPreview(List<Component> pages, String author) {
        this.pages = pages;
        this.author = author;
    }

    static boolean matches(ItemStack stack) {
        return stack.is(Items.WRITTEN_BOOK) || stack.is(Items.WRITABLE_BOOK);
    }

    static BookPreview of(ItemStack stack) {
        List<Component> pages = new ArrayList<>();
        String author = null;

        WrittenBookContent written = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (written != null) {
            author = written.author();
            for (Filterable<Component> page : written.pages()) pages.add(page.raw());
        } else {
            WritableBookContent writable = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
            if (writable != null) {
                for (Filterable<String> page : writable.pages()) pages.add(Component.literal(page.raw()));
            }
        }
        return new BookPreview(pages, author);
    }

    /** Start again from the first page (a different book is now shown). */
    static void resetPaging() {
        page = 0;
        nextAutoTurn = System.currentTimeMillis() + PAGE_MS;
    }

    /** Turns by hand: +1 next page, -1 previous. Pauses the automatic turning. */
    static void turn(int delta) {
        page += delta;
        nextAutoTurn = System.currentTimeMillis() + MANUAL_PAUSE_MS;
    }

    private int pageIndex() {
        if (pages.isEmpty()) return 0;
        long now = System.currentTimeMillis();
        if (now >= nextAutoTurn) {
            page++;
            nextAutoTurn = now + PAGE_MS;
        }
        return Math.floorMod(page, pages.size());
    }

    @Override public int width()  { return BOOK_SIZE; }
    @Override public int height() { return BOOK_SIZE; }

    @Override
    public Component caption() {
        if (pages.isEmpty()) return Component.literal("Empty book");
        String by = author == null || author.isEmpty() ? "" : "by " + author + "  -  ";
        String keys = pages.size() > 1 ? "  < >" : "";
        return Component.literal(by + "page " + (pageIndex() + 1) + "/" + pages.size() + keys);
    }

    @Override
    public void draw(Minecraft mc, PoseStack ps, MultiBufferSource buffers, float x, float y, float openT) {
        Matrix4f m = ps.last().pose();
        int a = Math.round(255f * openT);

        // The open book
        VertexConsumer vc = buffers.getBuffer(RenderType.text(BOOK_TEXTURE));
        float u1 = BOOK_SIZE / (float) TEX_SIZE;
        float v1 = BOOK_SIZE / (float) TEX_SIZE;
        vc.addVertex(m, x,             y,             Z_CONTENT).setColor(255, 255, 255, a).setUv(0f, 0f).setLight(0xF000F0);
        vc.addVertex(m, x,             y + BOOK_SIZE, Z_CONTENT).setColor(255, 255, 255, a).setUv(0f, v1).setLight(0xF000F0);
        vc.addVertex(m, x + BOOK_SIZE, y + BOOK_SIZE, Z_CONTENT).setColor(255, 255, 255, a).setUv(u1, v1).setLight(0xF000F0);
        vc.addVertex(m, x + BOOK_SIZE, y,             Z_CONTENT).setColor(255, 255, 255, a).setUv(u1, 0f).setLight(0xF000F0);

        if (pages.isEmpty() || a < 40) return;

        // One page of text, wrapped like the book screen does
        Font font = mc.font;
        List<FormattedCharSequence> lines = font.split(pages.get(pageIndex()), TEXT_WIDTH);
        Matrix4f textMatrix = new Matrix4f(m).translate(0f, 0f, Z_TEXT);
        int count = Math.min(MAX_LINES, lines.size());
        for (int i = 0; i < count; i++) {
            font.drawInBatch(lines.get(i), x + TEXT_X, y + TEXT_Y + i * LINE_HEIGHT,
                    (a << 24), false, textMatrix, buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        }
    }
}
