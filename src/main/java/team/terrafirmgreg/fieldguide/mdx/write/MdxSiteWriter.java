package team.terrafirmgreg.fieldguide.mdx.write;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import team.terrafirmgreg.fieldguide.data.patchouli.Book;
import team.terrafirmgreg.fieldguide.data.patchouli.BookCategory;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;
import team.terrafirmgreg.fieldguide.gson.JsonUtils;
import team.terrafirmgreg.fieldguide.localization.I18n;
import team.terrafirmgreg.fieldguide.localization.LocalizationManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
public class MdxSiteWriter {

    private static final Pattern SEARCH_STRIP_PATTERN = Pattern.compile("\\$\\([^)]*\\)");
    private static final List<String> SITE_IMAGES = List.of(
            "placeholder_16.png",
            "placeholder_64.png",
            "splash.png");

    private final Path outputRoot;
    private final Path contentRoot;
    private final Path publicRoot;
    private final LocalizationManager localizationManager;

    public MdxSiteWriter(Path outputRoot, LocalizationManager localizationManager) {
        this.outputRoot = outputRoot.toAbsolutePath().normalize();
        this.contentRoot = this.outputRoot.resolve("content/field-guide");
        this.publicRoot = this.outputRoot.resolve("public/field-guide");
        this.localizationManager = localizationManager;
    }

    public void copyPublicAssets(Path exportRoot) throws IOException {
        copyTree(exportRoot.resolve("assets/icons"), publicRoot.resolve("assets/icons"), "icons");
        Path entities = exportRoot.resolve("assets/entities");
        if (Files.isDirectory(entities)) {
            copyTree(entities, publicRoot.resolve("assets/entities"), "entities");
        }
        copySiteImages();
    }

    private void copySiteImages() throws IOException {
        Path textures = Path.of("assets/textures");
        if (!Files.isDirectory(textures)) {
            log.warn("Missing assets/textures — splash/placeholders will be skipped");
            return;
        }
        Path dest = publicRoot.resolve("_images");
        Files.createDirectories(dest);
        int copied = 0;
        for (String name : SITE_IMAGES) {
            Path src = textures.resolve(name);
            if (!Files.isRegularFile(src)) {
                continue;
            }
            Files.copy(src, dest.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            copied++;
        }
        log.info("Copied {} site image(s) to {}", copied, dest);
    }

    private static void copyTree(Path src, Path dest, String label) throws IOException {
        if (!Files.isDirectory(src)) {
            throw new IOException("Missing export " + label + " at " + src.toAbsolutePath());
        }
        if (Files.exists(dest)) {
            FileUtils.deleteDirectory(dest.toFile());
        }
        FileUtils.copyDirectory(src.toFile(), dest.toFile());
        log.info("Copied field-guide {} to {}", label, dest);
    }

    public void writeLocale(Book book) throws IOException {
        String locale = book.getLanguage().getKey();
        Path localeRoot = contentRoot.resolve(locale);
        Files.createDirectories(localeRoot);

        String shortTitle = localizationManager.translate(I18n.SHORT_TITLE);
        String homeDescription = localizationManager.translate(I18n.HOME);

        writeLocaleIndex(localeRoot, book, locale, homeDescription);
        Files.writeString(
                localeRoot.resolve("meta.json"),
                FumadocsMetaWriter.localeRoot(book.getCategories()),
                StandardCharsets.UTF_8);

        List<Map<String, String>> searchTree = new ArrayList<>();
        List<BookCategory> categories = new ArrayList<>(book.getCategories());
        categories.sort(Comparator.naturalOrder());

        for (BookCategory category : categories) {
            writeCategory(localeRoot, category, locale, shortTitle, searchTree);
        }

        writeSearchIndex(locale, searchTree);
        log.info("Wrote MDX locale {} under {}", locale, localeRoot);
    }

    private void writeLocaleIndex(Path localeRoot, Book book, String locale, String homeDescription)
            throws IOException {
        StringBuilder body = new StringBuilder();
        body.append(MdxFrontmatterWriter.localeIndex(book, locale, homeDescription, MdxSeo.SPLASH_IMAGE));
        body.append("![](").append(MdxSeo.SPLASH_IMAGE).append(")\n\n");
        body.append(homeDescription).append("\n\n");
        body.append("## ").append(localizationManager.translate(I18n.CATEGORIES)).append("\n\n");
        body.append("<PatchouliCategoryCard categories={");
        body.append(categoryCardProps(book.getCategories()));
        body.append("} />\n");
        Files.writeString(localeRoot.resolve("index.mdx"), body.toString(), StandardCharsets.UTF_8);
    }

    private void writeCategory(
            Path localeRoot,
            BookCategory category,
            String locale,
            String shortTitle,
            List<Map<String, String>> searchTree) throws IOException {
        Path categoryDir = localeRoot.resolve(category.getId());
        Files.createDirectories(categoryDir);

        String ogImage = MdxSeo.ogImagePath(null);
        StringBuilder body = new StringBuilder();
        body.append(MdxFrontmatterWriter.categoryIndex(category, locale, shortTitle, ogImage));
        if (category.getDescription() != null && !category.getDescription().isBlank()) {
            body.append(category.getDescription()).append("\n\n");
        }
        body.append("<PatchouliEntryCard entries={");
        body.append(entryCardProps(category.getEntries()));
        body.append("} />\n");

        Files.writeString(categoryDir.resolve("index.mdx"), body.toString(), StandardCharsets.UTF_8);
        Files.writeString(
                categoryDir.resolve("meta.json"),
                FumadocsMetaWriter.category(category, category.getEntries()),
                StandardCharsets.UTF_8);

        List<BookEntry> entries = new ArrayList<>(category.getEntries());
        entries.sort(Comparator.naturalOrder());
        for (BookEntry entry : entries) {
            writeEntry(categoryDir, entry, locale, shortTitle);
            searchTree.addAll(entry.getSearchTree());
        }
    }

    private void writeEntry(Path categoryDir, BookEntry entry, String locale, String shortTitle)
            throws IOException {
        String ogImage = MdxSeo.ogImagePath(entry.getIconPath());
        StringBuilder body = new StringBuilder();
        body.append(MdxFrontmatterWriter.entry(entry, locale, shortTitle, ogImage));
        body.append(entry.getInnerHtml() == null ? "" : entry.getInnerHtml());
        Files.writeString(categoryDir.resolve(entry.getRelId() + ".mdx"), body.toString(), StandardCharsets.UTF_8);
    }

    private void writeSearchIndex(String locale, List<Map<String, String>> searchTree) throws IOException {
        for (Map<String, String> result : searchTree) {
            result.put("content", searchStrip(result.get("content")));
        }
        Path searchPath = outputRoot.resolve(locale).resolve("search_index.json");
        Files.createDirectories(searchPath.getParent());
        JsonUtils.writeFile(searchPath.toFile(), searchTree);
    }

    private String categoryCardProps(List<BookCategory> categories) {
        List<BookCategory> sorted = new ArrayList<>(categories);
        sorted.sort(Comparator.naturalOrder());
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < sorted.size(); i++) {
            BookCategory cat = sorted.get(i);
            if (i > 0) {
                sb.append(",\n");
            }
            sb.append("  { id: ")
                    .append(jsonString(cat.getId()))
                    .append(", name: ")
                    .append(jsonString(cat.getName()))
                    .append(", description: ")
                    .append(jsonString(stripHtml(cat.getDescription())))
                    .append(" }");
        }
        sb.append("\n]\n");
        return sb.toString();
    }

    private String entryCardProps(List<BookEntry> entries) {
        List<BookEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.naturalOrder());
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < sorted.size(); i++) {
            BookEntry entry = sorted.get(i);
            if (i > 0) {
                sb.append(",\n");
            }
            sb.append("  { id: ")
                    .append(jsonString(entry.getRelId()))
                    .append(", name: ")
                    .append(jsonString(entry.getName()))
                    .append(", icon: ")
                    .append(jsonString(entry.getIcon()))
                    .append(" }");
        }
        sb.append("\n]\n");
        return sb.toString();
    }

    private static String jsonString(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "") + "\"";
    }

    private static String stripHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("<[^>]+>", "").trim();
    }

    public static String searchStrip(String input) {
        if (input == null) {
            return "";
        }
        return SEARCH_STRIP_PATTERN.matcher(input).replaceAll("");
    }
}
