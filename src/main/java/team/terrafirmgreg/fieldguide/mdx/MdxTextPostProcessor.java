package team.terrafirmgreg.fieldguide.mdx;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Final MDX-safe tweaks after {@link MdxTextFormatter} (KeyBind flatten, whitespace). */
final class MdxTextPostProcessor {

    private static final Set<String> ALLOWED_INLINE_TAGS = Set.of(
            "strong", "u", "span", "em", "b", "i", "a", "abbr", "code", "kbd");

    private static final Pattern COLOR_KEYBIND_ONLY = Pattern.compile(
            "<Color hex=\"([^\"]+)\"><KeyBind id=\"([^\"]+)\" /></Color>");
    private static final Pattern COLOR_PREFIX_KEYBIND = Pattern.compile(
            "<Color hex=\"([^\"]+)\">([^<]*)<KeyBind id=\"([^\"]+)\" /></Color>");
    /** Prose placeholders like {@code prevented_in_<registry_name>} — not JSX components. */
    private static final Pattern LITERAL_ANGLE_TAG = Pattern.compile("<([a-z][a-z0-9_]*)>");
    /** Full naming template including optional namespace prefix. */
    private static final Pattern NAMING_TEMPLATE = Pattern.compile(
            "(?:[a-z][a-z0-9_]*:)?[\\w.-]*<[a-z][a-z0-9_]*>");
    /** Bold Minecraft registry ids like {@code **sns:prevented_in_straw_basket**}. */
    private static final Pattern BOLD_NAMESPACED_ID = Pattern.compile(
            "\\*\\*([a-z][a-z0-9_]*:[a-z0-9_]+)\\*\\*");

    private MdxTextPostProcessor() {}

    static String sanitize(String raw) {
        if (raw == null || raw.isBlank()) {
            return raw == null ? "" : raw;
        }
        String text = raw;
        text = COLOR_PREFIX_KEYBIND.matcher(text).replaceAll("$2<KeyBind id=\"$3\" hex=\"$1\" />");
        text = COLOR_KEYBIND_ONLY.matcher(text).replaceAll("<KeyBind id=\"$2\" hex=\"$1\" />");
        text = formatIdentifierTokens(text);
        text = collapseBlankLines(text);
        return text.trim();
    }

    /** Render doc placeholders and mod ids as inline code so MDX does not treat {@code <>} as JSX. */
    static String formatIdentifierTokens(String text) {
        text = wrapNamingTemplates(text);
        text = wrapBoldNamespacedIds(text);
        return text;
    }

    private static String wrapNamingTemplates(String text) {
        Matcher matcher = NAMING_TEMPLATE.matcher(text);
        StringBuilder out = new StringBuilder(text.length());
        int pos = 0;
        while (matcher.find()) {
            out.append(text, pos, matcher.start());
            String token = matcher.group();
            if (containsUnknownAnglePlaceholder(token)) {
                out.append('`').append(token).append('`');
            } else {
                out.append(token);
            }
            pos = matcher.end();
        }
        out.append(text.substring(pos));
        return out.toString();
    }

    private static String wrapBoldNamespacedIds(String text) {
        Matcher matcher = BOLD_NAMESPACED_ID.matcher(text);
        StringBuilder out = new StringBuilder(text.length());
        int pos = 0;
        while (matcher.find()) {
            out.append(text, pos, matcher.start());
            String id = matcher.group(1);
            out.append("**`").append(id).append("`**");
            pos = matcher.end();
        }
        out.append(text.substring(pos));
        return out.toString();
    }

    private static boolean containsUnknownAnglePlaceholder(String token) {
        Matcher tag = LITERAL_ANGLE_TAG.matcher(token);
        if (!tag.find()) {
            return false;
        }
        return !ALLOWED_INLINE_TAGS.contains(tag.group(1));
    }

    private static String collapseBlankLines(String text) {
        return text.replaceAll("\n{3,}", "\n\n");
    }
}
