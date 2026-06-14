package io.asyncapi.generator.codegen;

import java.util.Map;

/** Resolves JSON/YAML local $ref pointers within an AsyncAPI document. */
public class RefResolver {

    private final Map<String, Object> root;

    public RefResolver(Map<String, Object> root) {
        this.root = root;
    }

    /**
     * Resolves "#/path/to/thing" within the document root.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> resolve(String ref) {
        if (ref == null || !ref.startsWith("#/")) {
            throw new IllegalArgumentException("Only local $ref supported (must start with '#/'): " + ref);
        }
        String[] segments = ref.substring(2).split("/");
        Object current = root;
        for (String segment : segments) {
            if (!(current instanceof Map)) {
                throw new IllegalStateException(
                        "Cannot resolve $ref '" + ref + "' at segment '" + segment + "': not an object");
            }
            current = ((Map<String, Object>) current).get(segment);
            if (current == null) {
                throw new IllegalStateException(
                        "Cannot resolve $ref '" + ref + "': segment '" + segment + "' not found");
            }
        }
        if (!(current instanceof Map)) {
            throw new IllegalStateException(
                    "$ref '" + ref + "' must point to an object, got: " + current.getClass().getSimpleName());
        }
        return (Map<String, Object>) current;
    }

    /** If the map contains "$ref", resolve it; otherwise return the map itself. */
    public Map<String, Object> resolveIfRef(Map<String, Object> obj) {
        String ref = (String) obj.get("$ref");
        return ref != null ? resolve(ref) : obj;
    }

    /** Extracts the terminal name from a $ref path. "#/components/messages/UserSignedUp" → "UserSignedUp" */
    public static String nameFromRef(String ref) {
        if (ref == null) return "Unknown";
        String[] parts = ref.split("/");
        return parts[parts.length - 1];
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> asMap(Object obj) {
        return (Map<String, Object>) obj;
    }
}
