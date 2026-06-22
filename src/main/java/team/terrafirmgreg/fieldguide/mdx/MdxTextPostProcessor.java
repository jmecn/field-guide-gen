package team.terrafirmgreg.fieldguide.mdx;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Final MDX-safe tweaks after {@link MdxTextFormatter} (KeyBind flatten, whitespace). */
final class MdxTextPostProcessor {

    private static final Pattern COLOR_KEYBIND_ONLY = Pattern.compile(
            "<Color hex=\"([^\"]+)\"><KeyBind id=\"([^\"]+)\" /></Color>");
    private static final Pattern COLOR_PREFIX_KEYBIND = Pattern.compile(
            "<Color hex=\"([^\"]+)\">([^<]*)<KeyBind id=\"([^\"]+)\" /></Color>");

    private MdxTextPostProcessor() {}

    static String sanitize(String raw) {
        if (raw == null || raw.isBlank()) {
            return raw == null ? "" : raw;
        }
        String text = raw;
        text = COLOR_PREFIX_KEYBIND.matcher(text).replaceAll("$2<KeyBind id=\"$3\" hex=\"$1\" />");
        text = COLOR_KEYBIND_ONLY.matcher(text).replaceAll("<KeyBind id=\"$2\" hex=\"$1\" />");
        text = collapseBlankLines(text);
        return text.trim();
    }

    private static String collapseBlankLines(String text) {
        return text.replaceAll("\n{3,}", "\n\n");
    }
}
