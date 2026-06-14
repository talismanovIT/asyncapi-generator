package io.asyncapi.generator.codegen;

import java.util.Arrays;
import java.util.stream.Collectors;

public final class NameUtils {

    private NameUtils() {}

    /** "user-signed-up" / "user_signed_up" / "user/signedup" → "UserSignedup" */
    public static String toClassName(String name) {
        return Arrays.stream(name.split("[_\\-/. ]"))
                .filter(s -> !s.isEmpty())
                .map(s -> Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase())
                .collect(Collectors.joining());
    }

    /** "UserSignedup" → "userSignedup" */
    public static String toLowerCamel(String name) {
        if (name == null || name.isEmpty()) return name;
        String cls = toClassName(name);
        return Character.toLowerCase(cls.charAt(0)) + cls.substring(1);
    }

    /** "user/signedup" → "USER_SIGNEDUP" */
    public static String toConstantName(String address) {
        return address.replaceAll("[^a-zA-Z0-9]", "_").toUpperCase();
    }

    /** Maps an AsyncAPI schema type + format to a Java type string. */
    public static String toJavaType(java.util.Map<String, Object> schema) {
        if (schema == null) return "Object";
        String ref = (String) schema.get("$ref");
        if (ref != null) {
            return RefResolver.nameFromRef(ref);
        }
        String type = (String) schema.getOrDefault("type", "object");
        String format = (String) schema.getOrDefault("format", "");
        return switch (type) {
            case "string" -> switch (format) {
                case "date-time" -> "java.time.OffsetDateTime";
                case "date"      -> "java.time.LocalDate";
                case "uuid"      -> "java.util.UUID";
                case "byte"      -> "byte[]";
                default          -> "String";
            };
            case "integer" -> "long".equals(format) ? "Long" : "Integer";
            case "number"  -> "float".equals(format) ? "Float" : "java.math.BigDecimal";
            case "boolean" -> "Boolean";
            case "array"   -> {
                Object items = schema.get("items");
                if (items instanceof java.util.Map) {
                    String inner = toJavaType(RefResolver.asMap(items));
                    yield "java.util.List<" + inner + ">";
                }
                yield "java.util.List<Object>";
            }
            default -> "Object";
        };
    }

    /** Ensures a field name does not clash with Java keywords. */
    public static String safeFieldName(String name) {
        return switch (name) {
            case "class", "interface", "enum", "default", "return",
                    "new", "import", "package", "static", "final" -> name + "_";
            default -> toLowerCamel(name);
        };
    }
}
