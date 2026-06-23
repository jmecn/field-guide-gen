package team.terrafirmgreg.fieldguide.mdx;

import team.terrafirmgreg.fieldguide.localization.LocalizationManager;
import team.terrafirmgreg.fieldguide.mdx.emit.MdxTextEmitter;
import team.terrafirmgreg.fieldguide.parse.PatchouliTextParser;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
/**
 * Patchouli body text → MDX via {@link PatchouliTextParser} + {@link MdxTextEmitter}.
 */
public class MdxTextFormatter {
    private static final Pattern SEARCH_STRIP_PATTERN = Pattern.compile("\\$\\([^)]*\\)");
    private static final Pattern OL_PATTERN = Pattern.compile("\\$\\\\(br\\\\) {2}[0-9+]. ");

    public static String searchStrip(String input) {
        return SEARCH_STRIP_PATTERN.matcher(input).replaceAll("");
    }

    public static String stripVanillaFormatting(String text) {
        return text.replaceAll("§.", "");
    }

    public static void formatText(List<String> buffer, String text, LocalizationManager localizationManager) {
        formatText(buffer, text, localizationManager, null);
    }

    public static void formatText(
            List<String> buffer,
            String text,
            LocalizationManager localizationManager,
            Map<String, String> bookMacros,
            MdxLinkContext linkContext) {
        buffer.add(formatToMdx(text, localizationManager, bookMacros, linkContext));
    }

    public static String formatToMdx(
            String text,
            LocalizationManager localizationManager,
            Map<String, String> bookMacros,
            MdxLinkContext linkContext) {
        if (text == null || text.isBlank()) {
            return "";
        }
        MdxLinkContext ctx = linkContext != null
                ? linkContext
                : new MdxLinkContext("en_us", MdxLinkContext.DEFAULT_SITE_BASE);
        PatchouliTextParser parser = new PatchouliTextParser(bookMacros);
        String expanded = preprocessOrderedListMarkers(parser.expandMacros(text));
        return MdxTextPostProcessor.sanitize(MdxTextEmitter.emit(parser.parseExpanded(expanded), ctx));
    }

    public static void formatText(
            List<String> buffer,
            String text,
            LocalizationManager localizationManager,
            Map<String, String> bookMacros) {
        formatText(buffer, text, localizationManager, bookMacros, new MdxLinkContext("en_us", MdxLinkContext.DEFAULT_SITE_BASE));
    }

    static String preprocessOrderedListMarkers(String expanded) {
        return OL_PATTERN.matcher(expanded).replaceAll("$(ol)");
    }

    static String resolveKeybindKey(String keybindKey) {
        if (keybindKey.startsWith("key.")) {
            return keybindKey;
        }
        return "key." + keybindKey;
    }

    static String normalizeHexColor(String key) {
        if (!key.startsWith("#")) {
            return key;
        }
        String parse = key.substring(1);
        if (parse.length() == 3) {
            parse = "" + parse.charAt(0) + parse.charAt(0)
                    + parse.charAt(1) + parse.charAt(1)
                    + parse.charAt(2) + parse.charAt(2);
            return "#" + parse;
        }
        return key;
    }
}
