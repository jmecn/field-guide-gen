package team.terrafirmgreg.fieldguide.core;

import lombok.extern.slf4j.Slf4j;
import team.terrafirmgreg.fieldguide.Constants;
import team.terrafirmgreg.fieldguide.data.patchouli.Book;
import team.terrafirmgreg.fieldguide.data.patchouli.BookCategory;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;
import team.terrafirmgreg.fieldguide.data.patchouli.BookPage;
import team.terrafirmgreg.fieldguide.export.ExportBundle;
import team.terrafirmgreg.fieldguide.localization.Language;
import team.terrafirmgreg.fieldguide.render.PageRenderer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public final class BookGenerationRunner {

    private BookGenerationRunner() {}

    public static int run(GenerationOptions options, OutputBackend backend) throws Exception {
        log.info("Generating {} from export={}, output={}", backend.id(), options.exportDir(), options.outputDir());

        ExportBundle bundle = ExportBundle.open(options.exportDir());
        Path assetRoot = backend.assetOutputDir(options.outputDir());
        RenderEnvironment env = RenderEnvironment.open(bundle, options, assetRoot);
        SiteOutput output = backend.siteOutput();

        output.begin(env);

        Book fallback = bundle.getBooks().loadBook(Constants.FIELD_GUIDE);
        for (Language lang : resolveLanguages(bundle, options)) {
            Book book = lang == Language.EN_US
                    ? fallback
                    : bundle.getBooks().loadBook(Constants.FIELD_GUIDE, lang, fallback);

            PageRenderer pageRenderer = backend.createPageRenderer(book, env);
            LocaleHooks hooks = backend.localeHooks(book, env);
            pageRenderer.setBookMacros(book.getMacros());
            hooks.prepareBook(book, env);
            renderBook(book, pageRenderer, hooks, env);
            output.writeLocale(book, env);
        }

        output.finish(env);
        log.info("{} generation complete: {}", backend.id(), options.outputDir());
        return 0;
    }

    private static void renderBook(
            Book book,
            PageRenderer pageRenderer,
            LocaleHooks hooks,
            RenderEnvironment env) {
        for (BookCategory category : book.getCategories()) {
            hooks.prepareCategory(category, book, env);
            for (BookEntry entry : category.getEntries()) {
                if (entry.isRendered()) {
                    continue;
                }
                hooks.prepareEntry(entry, env);
                for (BookPage page : entry.getPages()) {
                    try {
                        pageRenderer.renderPage(entry, page);
                    } catch (Exception e) {
                        hooks.onPageRenderError(page, e);
                    }
                }
                entry.setInnerHtml(String.join("", entry.getBuffer()));
                entry.setRendered(true);
            }
        }
    }

    static Path resolveEmiRoot(GenerationOptions options) {
        if (options.emiDirOverride() != null && Files.isDirectory(options.emiDirOverride())) {
            return options.emiDirOverride();
        }
        Path sibling = options.exportDir().getParent().resolve("emi");
        return sibling;
    }

    private static List<Language> resolveLanguages(ExportBundle bundle, GenerationOptions options) {
        if (!options.localeCodes().isEmpty()) {
            List<Language> selected = new ArrayList<>();
            for (String code : options.localeCodes()) {
                for (Language lang : Language.values()) {
                    if (lang.getKey().equalsIgnoreCase(code.trim())) {
                        selected.add(lang);
                        break;
                    }
                }
            }
            if (!selected.isEmpty()) {
                return selected;
            }
        }
        return new ArrayList<>(bundle.getLangs().getLanguages());
    }
}
