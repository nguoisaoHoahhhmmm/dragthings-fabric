package dragthings.api;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Registry for custom throwable items.
 *
 * Register the predicate and handler together, on both client and server
 * (a common initializer is enough). The predicate is also used on the client
 * to recognise the item as throwable for aiming and hand animations.
 */
public final class ThrowableRegistry {

    private ThrowableRegistry() {}

    public record Entry(Predicate<ItemStack> accepts, ThrowableHandler handler) {}

    private static final List<Entry> ENTRIES = new CopyOnWriteArrayList<>();

    public static void register(Predicate<ItemStack> accepts, ThrowableHandler handler) {
        Objects.requireNonNull(accepts, "accepts");
        Objects.requireNonNull(handler, "handler");
        ENTRIES.add(new Entry(accepts, handler));
    }

    public static boolean accepts(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        for (Entry entry : ENTRIES) {
            try {
                if (entry.accepts().test(stack)) return true;
            } catch (RuntimeException ignored) {
                // A broken addon predicate must not break every drag.
            }
        }
        return false;
    }

    /** First registered handler that accepts this stack, if any. */
    public static Optional<ThrowableHandler> handlerFor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        for (Entry entry : ENTRIES) {
            try {
                if (entry.accepts().test(stack)) return Optional.of(entry.handler());
            } catch (RuntimeException ignored) {
                // A broken addon predicate must not break every drag.
            }
        }
        return Optional.empty();
    }
}
