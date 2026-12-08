package dragthings.client.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.joml.Matrix4f;

import java.util.Comparator;
import java.util.List;

/**
 * Preview of a painting item.
 *
 * A painting given with a chosen variant (entity_data {variant: ...}) shows
 * that picture. A plain painting picks a random one that fits when it is
 * placed, so its preview cycles through every placeable variant instead.
 */
final class PaintingPreview implements PreviewContent {

    /** The picture box is fixed so the panel does not change size between variants. */
    private static final int BOX = 128;
    private static final int FRAME = 3;
    private static final int SIZE = BOX + 2 * FRAME;
    private static final long SLIDE_MS = 1600L;
    /** Source pixels per block in the painting atlas. */
    private static final int PIXELS_PER_BLOCK = 16;

    private static final float Z_CONTENT = 1.0f;

    // Cached sorted list of the variants that can be placed.
    private static Registry<PaintingVariant> cachedRegistry = null;
    private static List<PaintingVariant> cachedVariants = List.of();

    private final PaintingVariant variant;
    private final ResourceLocation variantId;
    private final boolean random;

    private PaintingPreview(PaintingVariant variant, ResourceLocation variantId, boolean random) {
        this.variant = variant;
        this.variantId = variantId;
        this.random = random;
    }

    static boolean matches(ItemStack stack) {
        return stack.is(Items.PAINTING);
    }

    static PaintingPreview of(Minecraft mc, ItemStack stack) {
        if (mc.level == null) return new PaintingPreview(null, null, false);
        Registry<PaintingVariant> registry = mc.level.registryAccess().registryOrThrow(Registries.PAINTING_VARIANT);

        // A chosen variant?
        CustomData entityData = stack.get(DataComponents.ENTITY_DATA);
        if (entityData != null) {
            ResourceLocation id = ResourceLocation.tryParse(entityData.copyTag().getString("variant"));
            PaintingVariant chosen = id == null ? null : registry.get(id);
            if (chosen != null) return new PaintingPreview(chosen, id, false);
        }

        // Otherwise cycle through the placeable ones.
        List<PaintingVariant> all = placeable(registry);
        if (all.isEmpty()) return new PaintingPreview(null, null, true);
        int index = (int) ((System.currentTimeMillis() / SLIDE_MS) % all.size());
        PaintingVariant current = all.get(index);
        return new PaintingPreview(current, registry.getKey(current), true);
    }

    private static List<PaintingVariant> placeable(Registry<PaintingVariant> registry) {
        if (registry != cachedRegistry) {
            cachedRegistry = registry;
            List<PaintingVariant> tagged = registry.holders()
                    .filter(h -> h.is(PaintingVariantTags.PLACEABLE))
                    .map(Holder::value)
                    .sorted(Comparator.comparing((PaintingVariant v) -> String.valueOf(registry.getKey(v))))
                    .toList();
            cachedVariants = !tagged.isEmpty() ? tagged
                    : registry.holders().map(Holder::value)
                        .sorted(Comparator.comparing((PaintingVariant v) -> String.valueOf(registry.getKey(v))))
                        .toList();
        }
        return cachedVariants;
    }

    @Override public int width()  { return SIZE; }
    @Override public int height() { return SIZE; }

    @Override
    public Component caption() {
        if (variant == null || variantId == null) return Component.literal("No painting variants");
        Component name = Component.translatable(variantId.toLanguageKey("painting", "title"));
        String size = variant.width() + "x" + variant.height();
        return Component.empty().append(name).append(Component.literal("  " + size + (random ? "  (random)" : "")));
    }

    @Override
    public void draw(Minecraft mc, PoseStack ps, MultiBufferSource buffers, float x, float y, float openT) {
        if (variant == null) return;
        Matrix4f m = ps.last().pose();

        // Wooden frame behind the picture
        int frameAlpha = Math.round(0xFF * openT);
        PreviewPanel.rect(buffers, m, x, y, x + SIZE, y + SIZE, Z_CONTENT - 0.2f, (frameAlpha << 24) | 0x3B2A1A);

        // Fit the painting into the box, keeping its proportions
        float pw = variant.width() * PIXELS_PER_BLOCK;
        float ph = variant.height() * PIXELS_PER_BLOCK;
        float scale = Math.min(BOX / pw, BOX / ph);
        float w = pw * scale;
        float h = ph * scale;
        float left = x + FRAME + (BOX - w) / 2f;
        float top = y + FRAME + (BOX - h) / 2f;

        TextureAtlasSprite sprite = mc.getPaintingTextures().get(variant);
        VertexConsumer vc = buffers.getBuffer(RenderType.text(sprite.atlasLocation()));
        int a = Math.round(255f * openT);
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        vc.addVertex(m, left,     top,     Z_CONTENT).setColor(255, 255, 255, a).setUv(u0, v0).setLight(0xF000F0);
        vc.addVertex(m, left,     top + h, Z_CONTENT).setColor(255, 255, 255, a).setUv(u0, v1).setLight(0xF000F0);
        vc.addVertex(m, left + w, top + h, Z_CONTENT).setColor(255, 255, 255, a).setUv(u1, v1).setLight(0xF000F0);
        vc.addVertex(m, left + w, top,     Z_CONTENT).setColor(255, 255, 255, a).setUv(u1, v0).setLight(0xF000F0);
    }
}
