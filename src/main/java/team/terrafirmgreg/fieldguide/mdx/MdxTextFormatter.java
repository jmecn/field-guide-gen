package team.terrafirmgreg.fieldguide.mdx;

import lombok.extern.slf4j.Slf4j;
import team.terrafirmgreg.fieldguide.localization.LocalizationManager;
import team.terrafirmgreg.fieldguide.render.ListHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Patchouli $(...) markup → Fumadocs-safe MDX (Markdown paragraphs/lists + inline JSX).
 */
@Slf4j
public class MdxTextFormatter {
    private static final Map<String, String> VANILLA_COLORS = Map.ofEntries(
        Map.entry("0", "#000000"),
        Map.entry("1", "#0000AA"),
        Map.entry("2", "#00AA00"),
        Map.entry("3", "#00AAAA"),
        Map.entry("4", "#AA0000"),
        Map.entry("5", "#AA00AA"),
        Map.entry("6", "#FFAA00"),
        Map.entry("7", "#AAAAAA"),
        Map.entry("8", "#555555"),
        Map.entry("9", "#5555FF"),
        Map.entry("a", "#55FF55"),
        Map.entry("b", "#55FFFF"),
        Map.entry("c", "#FF5555"),
        Map.entry("d", "#FF55FF"),
        Map.entry("e", "#FFFF55"),
        Map.entry("f", "#FFFFFF")
    );

    /** Patchouli {@code Book.DEFAULT_MACROS}. */
    private static final Map<String, String> DEFAULT_MACROS = Map.of(
        "$(list", "$(li",
        "/$", "$()",
        "<br>", "$(br)",
        "$(item)", "$(#b0b)",
        "$(thing)", "$(#490)"
    );

    private static final Pattern SEARCH_STRIP_PATTERN = Pattern.compile("\\$\\([^)]*\\)");
    private static final Pattern FORMATTING_PATTERN = Pattern.compile("(\\$\\(([^)]*)\\))|§(.)");
    private static final Pattern OL_PATTERN = Pattern.compile("\\$\\\\(br\\\\) {2}[0-9+]. ");

    private final List<String> buffer;
    private final Map<String, String> keybindings;
    private String root;
    /** Inline closers only — never structural tags like list markers. */
    private final List<String> inlineStack;
    private final LocalizationManager localizationManager;
    private final MdxLinkContext linkContext;
    private boolean externalLinkOpen;

    public MdxTextFormatter(
            List<String> buffer,
            String text,
            LocalizationManager localizationManager,
            Map<String, String> bookMacros,
            MdxLinkContext linkContext) {
        this.buffer = buffer;
        this.localizationManager = localizationManager;
        this.linkContext = linkContext != null ? linkContext : new MdxLinkContext("en_us", MdxLinkContext.DEFAULT_SITE_BASE);
        this.keybindings = localizationManager != null ? localizationManager.getKeybindings() : new HashMap<>();
        this.root = "p";
        this.inlineStack = new ArrayList<>();

        processText(expandMacros(text, bookMacros));
    }

    public static Map<String, String> mergeMacros(Map<String, String> bookMacros) {
        Map<String, String> merged = new LinkedHashMap<>(DEFAULT_MACROS);
        if (bookMacros != null) {
            merged.putAll(bookMacros);
        }
        return merged;
    }

    /** Patchouli {@code BookTextParser.expandMacros}. */
    public static String expandMacros(String text, Map<String, String> bookMacros) {
        if (text == null) {
            return "";
        }
        Map<String, String> macros = mergeMacros(bookMacros);
        String actualText = text;
        for (int i = 0; i < 10; i++) {
            String newText = actualText;
            for (Map.Entry<String, String> entry : macros.entrySet()) {
                newText = newText.replace(entry.getKey(), entry.getValue());
            }
            if (newText.equals(actualText)) {
                break;
            }
            actualText = newText;
        }
        return actualText;
    }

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
        new MdxTextFormatter(buffer, text, localizationManager, bookMacros, linkContext);
    }

    public static String formatToMdx(
            String text,
            LocalizationManager localizationManager,
            Map<String, String> bookMacros,
            MdxLinkContext linkContext) {
        if (text == null || text.isBlank()) {
            return "";
        }
        List<String> buffer = new ArrayList<>();
        formatText(buffer, text, localizationManager, bookMacros, linkContext);
        return MdxTextPostProcessor.sanitize(String.join("", buffer));
    }

    public static void formatText(
            List<String> buffer,
            String text,
            LocalizationManager localizationManager,
            Map<String, String> bookMacros) {
        formatText(buffer, text, localizationManager, bookMacros, new MdxLinkContext("en_us", MdxLinkContext.DEFAULT_SITE_BASE));
    }

    private void processText(String text) {
        text = OL_PATTERN.matcher(text).replaceAll("$(ol)");

        int cursor = 0;
        Matcher matcher = FORMATTING_PATTERN.matcher(text);

        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();

            String key = matcher.group(2);
            if (key == null) {
                key = matcher.group(3);
            }

            if (start > cursor) {
                buffer.add(text.substring(cursor, start));
            }

            processFormattingKey(key, text, end);

            cursor = end;
        }

        if (cursor < text.length()) {
            buffer.add(text.substring(cursor));
        }

        flushInlineStack();
        transitionRoot("");
    }

    private void processFormattingKey(String key, String text, int end) {
        if (key.isEmpty() || key.equals("reset") || key.equals("clear")) {
            resetInlineFormatting();
        } else if (key.equals("bold") || key.equals("l")) {
            if (insideColor()) {
                matchingTags("<strong>", "</strong>");
            } else {
                matchingTags("**", "**");
            }
        } else if (key.equals("italic") || key.equals("italics") || key.equals("o")) {
            matchingTags("*", "*");
        } else if (key.equals("underline") || key.equals("n")) {
            matchingTags("<u>", "</u>");
        } else if (key.equals("strike") || key.equals("m")) {
            matchingTags("~~", "~~");
        } else if (key.equals("k") || key.equals("obf")) {
            buffer.add("$(" + key + ")");
        } else if (key.equals("nocolor")) {
            closeColorSpan();
        } else if (key.equals("br")) {
            lineBreak(1);
        } else if (key.equals("br2") || key.equals("2br") || key.equals("p")) {
            lineBreak(2);
        } else if (key.equals("ol")) {
            transitionRoot("ol");
        } else if (ListHelper.isListFormat(key)) {
            flushInlineStack();
            transitionRoot(listRootKey(ListHelper.extractListLevel(key)));
        } else if (key.startsWith("l:http")) {
            externalLinkOpen = true;
            String url = key.substring(2);
            matchingTags("[", " ↪](" + url + ")");
        } else if (key.startsWith("l:")) {
            String link = key.substring(2);
            String href = linkContext.entryHref(link);
            matchingTags("[", "](" + href + ")");
        } else if (key.equals("/l")) {
            closeLink();
        } else if (key.startsWith("t:") || key.startsWith("tooltip:")) {
            openTooltip(key.substring(key.indexOf(':') + 1));
        } else if (key.equals("/t")) {
            closeTooltip();
        } else if (key.startsWith("c:") || key.startsWith("command:")) {
            openCommand(key.substring(key.indexOf(':') + 1));
        } else if (key.equals("/c")) {
            closeCommand();
        } else if (key.equals("playername")) {
            buffer.add("Player");
        } else if (key.startsWith("#")) {
            colorTags(normalizeHexColor(key));
        } else if (key.equals("d")) {
            String nextText = text.substring(end, Math.min(end + 20, text.length())).toLowerCase();
            if (nextText.contains("white") || nextText.contains("brilliant")) {
                matchingTags("<span class=\"minecraft-white\">", "</span>");
            } else {
                colorTags("#FF55FF");
            }
        } else if (VANILLA_COLORS.containsKey(key)) {
            colorTags(VANILLA_COLORS.get(key));
        } else if (key.equals("item")) {
            matchingTags("<Color variant=\"item\">", "</Color>");
        } else if (key.equals("thing")) {
            matchingTags("<Color variant=\"thing\">", "</Color>");
        } else if (key.startsWith("k:")) {
            appendKeybind(key.substring(2));
        } else {
            log.debug("Unrecognized Formatting Code $({}), leaving literal", key);
            buffer.add("$(" + key + ")");
        }
    }

    private void resetInlineFormatting() {
        flushInlineStack();
        externalLinkOpen = false;
    }

    private void lineBreak(int count) {
        if (inListRoot()) {
            for (int i = 0; i < count; i++) {
                buffer.add("\n");
            }
            return;
        }
        for (int i = 0; i < count; i++) {
            transitionRoot("p");
        }
    }

    private boolean inListRoot() {
        return root.startsWith("li") || "ol".equals(root);
    }

    private boolean insideColor() {
        return inlineStack.stream().anyMatch(tag -> tag.equals("</Color>"));
    }

    private void appendKeybind(String keybindKey) {
        String resolvedKey = resolveKeybindKey(keybindKey);
        buffer.add("<KeyBind id=\"" + escapeAttr(resolvedKey) + "\" />");
    }

    static String resolveKeybindKey(String keybindKey) {
        if (keybindKey.startsWith("key.")) {
            return keybindKey;
        }
        return "key." + keybindKey;
    }

    private void openTooltip(String tooltipText) {
        matchingTags("<Tooltip title=\"" + escapeAttr(tooltipText) + "\">", "</Tooltip>");
    }

    private void closeTooltip() {
        closeInlineTag("</Tooltip>");
    }

    private void openCommand(String command) {
        String cmd = command.startsWith("/") ? command : "/" + command;
        buffer.add("`" + cmd.replace("`", "\\`") + "`");
    }

    private void closeCommand() {
        // $(/c) closes command span in Patchouli; commands are emitted as single MD tokens.
    }

    private void matchingTags(String start, String end) {
        buffer.add(start);
        inlineStack.add(end);
    }

    private void colorTags(String color) {
        matchingTags("<Color hex=\"" + color + "\">", "</Color>");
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
        if (parse.length() == 6) {
            return key;
        }
        return key;
    }

    /** Close inline tags only (Patchouli reset / end of span cluster). */
    private void flushInlineStack() {
        for (int i = inlineStack.size() - 1; i >= 0; i--) {
            buffer.add(inlineStack.get(i));
        }
        inlineStack.clear();
    }

    /** Patchouli $(/l): end link without closing other inline tags. */
    private void closeLink() {
        for (int i = inlineStack.size() - 1; i >= 0; i--) {
            String closer = inlineStack.get(i);
            if (closer.startsWith("](")) {
                buffer.add(inlineStack.remove(i));
                externalLinkOpen = false;
                return;
            }
        }
    }

    private void closeColorSpan() {
        closeInlineTag("</Color>");
    }

    /** Remove and emit a single inline closer from the stack. */
    private boolean closeInlineTag(String closer) {
        for (int i = inlineStack.size() - 1; i >= 0; i--) {
            if (closer.equals(inlineStack.get(i))) {
                buffer.add(inlineStack.remove(i));
                return true;
            }
        }
        return false;
    }

    private static String listRootKey(int level) {
        return level == 1 ? "li" : "li" + level;
    }

    private static int listLevelFromRoot(String rootName) {
        if ("li".equals(rootName)) {
            return 1;
        }
        if (rootName.startsWith("li") && rootName.length() > 2) {
            return Character.digit(rootName.charAt(2), 10);
        }
        return 1;
    }

    private static String markdownListPrefix(int level) {
        return "  ".repeat(Math.max(0, level - 1)) + "- ";
    }

    private void transitionRoot(String newRoot) {
        if (root.equals(newRoot)) {
            if ("p".equals(root)) {
                buffer.add("\n\n");
            } else if ("ol".equals(root)) {
                buffer.add("\n1. ");
            } else if (root.startsWith("li")) {
                buffer.add("\n" + markdownListPrefix(listLevelFromRoot(root)));
            }
            return;
        }

        String out = transitionMarkdown(root, newRoot);
        if (out != null && !out.isEmpty()) {
            buffer.add(out);
        }
        root = newRoot;
    }

    /**
     * Markdown structural transitions (replaces HTML {@code <p>/<ul>/<li>} from FGM TextFormatter).
     */
    private static String transitionMarkdown(String from, String to) {
        if ("p".equals(from)) {
            if ("".equals(to)) {
                return "";
            }
            if ("p".equals(to)) {
                return "\n\n";
            }
            if ("ol".equals(to)) {
                return "\n\n1. ";
            }
            if (ListHelper.isListFormat(to)) {
                return "\n\n" + markdownListPrefix(ListHelper.extractListLevel(to));
            }
        }

        if ("ol".equals(from)) {
            if ("".equals(to)) {
                return "\n";
            }
            if ("p".equals(to)) {
                return "\n\n";
            }
            if ("ol".equals(to)) {
                return "\n1. ";
            }
        }

        if (from.startsWith("li")) {
            int fromLevel = listLevelFromRoot(from);
            if ("".equals(to)) {
                return "\n";
            }
            if ("p".equals(to)) {
                return "\n\n";
            }
            if (ListHelper.isListFormat(to)) {
                int toLevel = ListHelper.extractListLevel(to);
                return "\n" + markdownListPrefix(toLevel);
            }
            if ("ol".equals(to)) {
                return "\n\n1. ";
            }
        }

        log.debug("Unhandled MDX root transition {} -> {}", from, to);
        return "";
    }

    private static String escapeAttr(String value) {
        return value
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;");
    }
}
