package dragthings.ritual.trade;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Which trade each villager currently remembers. One entry per villager. */
public final class TradeMemory {

    private static final Map<UUID, TradeSelection> BY_VILLAGER = new ConcurrentHashMap<>();

    private TradeMemory() {}

    public static TradeSelection get(UUID villager) {
        return BY_VILLAGER.get(villager);
    }

    public static void put(TradeSelection selection) {
        BY_VILLAGER.put(selection.villager, selection);
    }

    public static TradeSelection remove(UUID villager) {
        return BY_VILLAGER.remove(villager);
    }

    /** A copy, so callers may remove entries while looping. */
    public static List<TradeSelection> snapshot() {
        return new ArrayList<>(BY_VILLAGER.values());
    }
}
