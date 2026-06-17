package team.terrafirmgreg.fieldguide.mdx.write;

import team.terrafirmgreg.fieldguide.Constants;
import team.terrafirmgreg.fieldguide.data.patchouli.Book;
import team.terrafirmgreg.fieldguide.data.patchouli.BookCategory;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;

/** YAML frontmatter for Fumadocs MDX pages. */
public final class MdxFrontmatterWriter {

    private MdxFrontmatterWriter() {}

    public static String localeIndex(Book book, String locale, String homeDescription, String ogImage) {
        StringBuilder sb = new StringBuilder("---\n");
        appendLine(sb, "title", book.getName());
        appendLine(sb, "description", homeDescription);
        appendLine(sb, "seoTitle", book.getName() + " | " + Constants.MC_VERSION);
        appendLine(sb, "ogImage", ogImage);
        appendLine(sb, "locale", locale);
        sb.append("---\n\n");
        return sb.toString();
    }

    public static String categoryIndex(
            BookCategory category,
            String locale,
            String shortTitle,
            String ogImage) {
        StringBuilder sb = new StringBuilder("---\n");
        appendLine(sb, "title", category.getName());
        appendLine(sb, "description", category.getName());
        appendLine(sb, "seoTitle", category.getName() + " | " + shortTitle);
        appendLine(sb, "ogImage", ogImage);
        appendLine(sb, "icon", category.getIcon());
        appendLine(sb, "categoryId", category.getId());
        appendNumber(sb, "sortnum", category.getSort());
        appendLine(sb, "locale", locale);
        sb.append("---\n\n");
        return sb.toString();
    }

    public static String entry(BookEntry entry, String locale, String shortTitle, String ogImage) {
        StringBuilder sb = new StringBuilder("---\n");
        appendLine(sb, "title", entry.getName());
        appendLine(sb, "description", entry.getName());
        appendLine(sb, "seoTitle", entry.getName() + " | " + shortTitle);
        appendLine(sb, "ogImage", ogImage);
        appendLine(sb, "entryId", entry.getId());
        appendLine(sb, "category", entry.getCategoryId());
        appendLine(sb, "icon", entry.getIcon());
        appendNumber(sb, "sortnum", entry.getSort());
        appendLine(sb, "locale", locale);
        sb.append("---\n\n");
        return sb.toString();
    }

    private static void appendLine(StringBuilder sb, String key, String value) {
        sb.append(key).append(": ").append(yamlQuote(value)).append('\n');
    }

    private static void appendNumber(StringBuilder sb, String key, int value) {
        sb.append(key).append(": ").append(value).append('\n');
    }

    static String yamlQuote(String value) {
        if (value == null) {
            return "\"\"";
        }
        if (value.isEmpty()) {
            return "\"\"";
        }
        if (needsQuotes(value)) {
            return "\"" + value
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "") + "\"";
        }
        return value;
    }

    private static boolean needsQuotes(String value) {
        if (value.contains(":") || value.contains("#") || value.contains("\"")) {
            return true;
        }
        return value.startsWith(" ") || value.endsWith(" ")
                || value.contains("\n") || value.contains("\r");
    }
}
