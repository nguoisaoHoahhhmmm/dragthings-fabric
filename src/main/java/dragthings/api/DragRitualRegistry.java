package dragthings.api;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Registry for addon {@link DragRitual}s. Prefer {@link DragThingsApi#registerRitual}. */
public final class DragRitualRegistry {

    private DragRitualRegistry() {}

    private static final Map<String, DragRitual> BY_ID = new ConcurrentHashMap<>();
    private static final List<DragRitual> ORDER = new CopyOnWriteArrayList<>();

    public static void register(DragRitual ritual) {
        Objects.requireNonNull(ritual, "ritual");
        ResourceLocation id = Objects.requireNonNull(ritual.id(), "ritual.id()");
        if (BY_ID.putIfAbsent(id.toString(), ritual) != null) {
            throw new IllegalStateException("Duplicate DragThings ritual id: " + id);
        }
        ORDER.add(ritual);
    }

    public static Optional<DragRitual> get(ResourceLocation id) {
        return id == null ? Optional.empty() : Optional.ofNullable(BY_ID.get(id.toString()));
    }

    /** Internal lookup used by the server; returns null when the id is a built-in ritual. */
    public static DragRitual find(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    /** Registration-order snapshot. */
    public static List<DragRitual> all() {
        return List.copyOf(ORDER);
    }

    public static boolean isEmpty() {
        return ORDER.isEmpty();
    }
}
