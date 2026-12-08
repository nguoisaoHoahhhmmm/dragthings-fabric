package dragthings.client.gui.tooltip;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * The world-space billboard cannot blit a GUI sprite, so instead it samples
 * the colors of the tooltip background/frame textures that are actually
 * loaded. That makes the billboard follow a resource pack (e.g. a recolored
 * tooltip) the same way the GUI frame does.
 *
 * The resource manager is a single long-lived object, so F3+T does not change
 * its identity. A reload listener bumps a generation counter instead; the
 * next render re-samples the textures so disabling/removing a pack is picked
 * up immediately.
 */
final class TooltipFrameColors {

    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/sprites/tooltip/background.png");
    private static final ResourceLocation FRAME =
            ResourceLocation.withDefaultNamespace("textures/gui/sprites/tooltip/frame.png");

    // The game's tooltip palette. 1.21.1 draws its tooltip procedurally and
    // ships no tooltip sprite, so this is also the result when no resource
    // pack overrides the frame.
    private static final int FALLBACK_BACKGROUND = 0xF0100010;
    private static final int FALLBACK_TOP = 0x505000FF;
    private static final int FALLBACK_BOTTOM = 0x5028007F;

    private static final ResourceLocation RELOAD_ID =
            ResourceLocation.fromNamespaceAndPath("dragthings", "tooltip_frame_colors");

    private static boolean initialized;
    private static volatile int generation;
    private static int loadedGeneration = -1;
    private static ResourceManager loadedManager;
    private static int background = FALLBACK_BACKGROUND;
    private static int top = FALLBACK_TOP;
    private static int bottom = FALLBACK_BOTTOM;

    private TooltipFrameColors() {}

    /** Registers the reload hook once. */
    public static void init() {
        if (initialized) return;
        initialized = true;
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                new IdentifiableResourceReloadListener() {
                    @Override
                    public ResourceLocation getFabricId() {
                        return RELOAD_ID;
                    }

                    @Override
                    public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager,
                                                          ProfilerFiller prepareProfiler, ProfilerFiller reloadProfiler,
                                                          Executor backgroundExecutor, Executor gameExecutor) {
                        // Only invalidate; the next render samples the new textures.
                        return barrier.wait(Unit.INSTANCE)
                                .thenRunAsync(() -> generation++, gameExecutor);
                    }
                });
    }

    public static void refresh(Minecraft mc) {
        ResourceManager manager = mc.getResourceManager();
        int currentGeneration = generation;
        if (manager == loadedManager && currentGeneration == loadedGeneration) return;

        background = FALLBACK_BACKGROUND;
        top = FALLBACK_TOP;
        bottom = FALLBACK_BOTTOM;

        int[] backgroundColors = dominantColors(manager, BACKGROUND, 1);
        if (backgroundColors.length > 0) background = backgroundColors[0];

        int[] frameColors = dominantColors(manager, FRAME, 2);
        if (frameColors.length > 0) top = frameColors[0];
        if (frameColors.length > 1) bottom = frameColors[1];

        loadedManager = manager;
        loadedGeneration = currentGeneration;
    }

    public static int background() { return background; }
    public static int top() { return top; }
    public static int bottom() { return bottom; }

    /** Multiplies the alpha channel by {@code factor}, keeping the RGB. */
    public static int fade(int argb, float factor) {
        float clamped = Math.max(0f, Math.min(1f, factor));
        int alpha = Math.round(((argb >>> 24) & 0xFF) * clamped);
        return (alpha << 24) | (argb & 0xFFFFFF);
    }

    /**
     * Finds the most common visible colors in a sprite, merging near-identical
     * shades (antialiasing) by quantizing each channel to 4 bits. Returns
     * ARGB values, most common first.
     */
    private static int[] dominantColors(ResourceManager manager, ResourceLocation id, int limit) {
        Optional<Resource> resource = manager.getResource(id);
        if (resource.isEmpty()) return new int[0];

        try (InputStream stream = resource.get().open();
             NativeImage image = NativeImage.read(stream)) {
            Map<Integer, long[]> buckets = new HashMap<>();
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int a = image.getLuminanceOrAlpha(x, y) & 0xFF;
                    if (a == 0) continue;
                    int r = image.getRedOrLuminance(x, y) & 0xFF;
                    int g = image.getGreenOrLuminance(x, y) & 0xFF;
                    int b = image.getBlueOrLuminance(x, y) & 0xFF;
                    int key = ((r >> 4) << 8) | ((g >> 4) << 4) | (b >> 4);
                    long[] sums = buckets.computeIfAbsent(key, k -> new long[5]);
                    sums[0] += r;
                    sums[1] += g;
                    sums[2] += b;
                    sums[3] += a;
                    sums[4]++;
                }
            }

            List<Map.Entry<Integer, long[]>> sorted = new ArrayList<>(buckets.entrySet());
            sorted.sort(Comparator.comparingLong((Map.Entry<Integer, long[]> e) -> e.getValue()[4]).reversed());

            int count = Math.min(limit, sorted.size());
            int[] colors = new int[count];
            for (int i = 0; i < count; i++) {
                long[] sums = sorted.get(i).getValue();
                long pixels = sums[4];
                int a = (int) (sums[3] / pixels);
                int r = (int) (sums[0] / pixels);
                int g = (int) (sums[1] / pixels);
                int b = (int) (sums[2] / pixels);
                colors[i] = (a << 24) | (r << 16) | (g << 8) | b;
            }
            return colors;
        } catch (Exception e) {
            return new int[0];
        }
    }
}
