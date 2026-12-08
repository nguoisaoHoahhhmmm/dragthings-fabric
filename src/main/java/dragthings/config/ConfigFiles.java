package dragthings.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dragthings.Dragthings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Reads and writes the JSON files in config/dragthings/.
 *
 * - A missing file is created with the defaults.
 * - A field missing from a file takes its default (new options appear after an update).
 * - Values are clamped by each config's own sanitize(), then the file is
 *   written back, so it always shows the values that are really in use.
 * - A file that cannot be parsed, or holds a value sanitize() cannot handle, is
 *   renamed to <name>.broken and the defaults are used.
 * - A warning is logged whenever values had to be adjusted.
 */
public final class ConfigFiles {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ConfigFiles() {}

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("dragthings");
    }

    public static <T> T load(String fileName, Class<T> type, Supplier<T> defaults, Consumer<T> sanitize) {
        Path file = dir().resolve(fileName);
        T value = null;

        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                value = GSON.fromJson(reader, type);
            } catch (IOException | JsonParseException e) {
                Dragthings.LOGGER.warn("Could not read {} ({}); keeping a copy as {}.broken and using defaults",
                        fileName, e.getMessage(), fileName);
                try {
                    Files.move(file, file.resolveSibling(fileName + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) { }
            }
        }
        boolean fromFile = value != null;
        if (value == null) value = defaults.get();

        String before = GSON.toJson(value);
        try {
            sanitize.accept(value);
        } catch (RuntimeException e) {
            // A value the file got wrong in a way sanitize() did not expect.
            Dragthings.LOGGER.warn("{} has an invalid value ({}); keeping a copy as {}.broken and using defaults",
                    fileName, e, fileName);
            try {
                Files.move(file, file.resolveSibling(fileName + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) { }
            value = defaults.get();
            before = GSON.toJson(value);
            sanitize.accept(value);
        }
        if (fromFile && !before.equals(GSON.toJson(value))) {
            Dragthings.LOGGER.warn("Some values in {} were out of range or invalid and were adjusted (the file was updated)", fileName);
        }
        save(fileName, value);
        return value;
    }

    public static void save(String fileName, Object value) {
        try {
            Files.createDirectories(dir());
            try (Writer writer = Files.newBufferedWriter(dir().resolve(fileName))) {
                GSON.toJson(value, writer);
            }
        } catch (IOException e) {
            Dragthings.LOGGER.warn("Could not write {}: {}", fileName, e.getMessage());
        }
    }

    // ── Id helpers for sanitize() ─────────────────────────────────────────

    /** True for a well-formed id such as "minecraft:pig". */
    public static boolean isValidId(String id) {
        return id != null && ResourceLocation.tryParse(id) != null;
    }

    /**
     * Cleans a list of ids from a config file: trims, lowercases, removes
     * blanks, duplicates and malformed ids (logging each one), never returns null.
     */
    public static List<String> cleanIds(List<String> ids, String where) {
        List<String> out = new ArrayList<>();
        if (ids == null) return out;
        for (String raw : ids) {
            String id = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
            if (id.isEmpty()) continue;
            if (!isValidId(id)) {
                Dragthings.LOGGER.warn("{}: \"{}\" is not a valid id, ignoring it", where, raw);
                continue;
            }
            if (!out.contains(id)) out.add(id);
        }
        return out;
    }

    // ── Clamp helpers for sanitize() ──────────────────────────────────────
    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    public static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
    public static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
