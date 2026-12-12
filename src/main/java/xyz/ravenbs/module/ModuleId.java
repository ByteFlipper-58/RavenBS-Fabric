package xyz.ravenbs.module;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Creates persistent module identifiers that do not depend on Java package or class names.
 */
public final class ModuleId {
    public static final String NAMESPACE = "ravenbs";
    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");

    private ModuleId() {
    }

    public static String fromName(String moduleName) {
        Objects.requireNonNull(moduleName, "moduleName");

        String normalized = moduleName
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");

        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Module name must contain at least one ASCII letter or digit");
        }
        return NAMESPACE + ":" + normalized;
    }

    public static String validate(String id) {
        Objects.requireNonNull(id, "id");
        if (!VALID_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid module ID: " + id);
        }
        return id;
    }
}
