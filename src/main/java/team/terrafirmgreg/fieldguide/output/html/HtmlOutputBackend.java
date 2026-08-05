package team.terrafirmgreg.fieldguide.output.html;

import lombok.extern.slf4j.Slf4j;
import team.terrafirmgreg.fieldguide.core.LocaleHooks;
import team.terrafirmgreg.fieldguide.core.OutputBackend;
import team.terrafirmgreg.fieldguide.core.RenderEnvironment;
import team.terrafirmgreg.fieldguide.core.SiteOutput;
import team.terrafirmgreg.fieldguide.data.patchouli.Book;
import team.terrafirmgreg.fieldguide.data.patchouli.BookCategory;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;
import team.terrafirmgreg.fieldguide.data.patchouli.BookPage;
import team.terrafirmgreg.fieldguide.localization.LocalizationManager;
import team.terrafirmgreg.fieldguide.render.HtmlPageRenderer;
import team.terrafirmgreg.fieldguide.render.PageRenderer;
import team.terrafirmgreg.fieldguide.site.SiteRenderer;

import java.nio.file.Path;

/**
 * FreeMarker static-site backend ({@code field-guide-gen html}).
 *
 * <p>Adapts the shared render pipeline ({@link HtmlPageRenderer}) and the
 * {@link SiteRenderer} to the generic {@link OutputBackend} contract.</p>
 */
@Slf4j
public class HtmlOutputBackend implements OutputBackend {

    private final String recipeBookBaseUrl;
    private final String siteBaseUrl;
    private final String ogImageUrl;

    public HtmlOutputBackend(String recipeBookBaseUrl, String siteBaseUrl, String ogImageUrl) {
        this.recipeBookBaseUrl = recipeBookBaseUrl;
        this.siteBaseUrl = siteBaseUrl;
        this.ogImageUrl = ogImageUrl;
    }

    @Override
    public String id() {
        return "html";
    }

    @Override
    public Path assetOutputDir(Path outputDir) {
        // GLBs are emitted to <output>/assets/generated and referenced as
        // "../../assets/generated/..." from entry pages.
        return outputDir;
    }

    @Override
    public LocaleHooks localeHooks(Book book, RenderEnvironment env) {
        return new HtmlLocaleHooks(env.localization());
    }

    @Override
    public SiteOutput siteOutput() {
        return new HtmlSiteOutput(recipeBookBaseUrl, siteBaseUrl, ogImageUrl);
    }

    @Override
    public PageRenderer createPageRenderer(Book book, RenderEnvironment env) {
        return new HtmlPageRenderer(
                env.localization(),
                env.textureRenderer(),
                env.emiRecipes(),
                env.recipeMountIds(),
                env.entityRenders());
    }

    /** Keeps the current language in sync with the book being rendered. */
    private static final class HtmlLocaleHooks implements LocaleHooks {

        private final LocalizationManager localizationManager;

        private HtmlLocaleHooks(LocalizationManager localizationManager) {
            this.localizationManager = localizationManager;
        }

        @Override
        public void prepareBook(Book book, RenderEnvironment env) {
            localizationManager.switchLanguage(book.getLanguage());
        }

        @Override
        public void prepareCategory(BookCategory category, Book book, RenderEnvironment env) {
        }

        @Override
        public void prepareEntry(BookEntry entry, RenderEnvironment env) {
        }

        @Override
        public void onPageRenderError(BookPage page, Exception error) {
            log.warn("Page render failed: {} ({})", page.getType(), page, error);
        }
    }

    /** Adapts {@link SiteRenderer} to the {@link SiteOutput} lifecycle. */
    private static final class HtmlSiteOutput implements SiteOutput {

        private final String recipeBookBaseUrl;
        private final String siteBaseUrl;
        private final String ogImageUrl;
        private SiteRenderer renderer;

        private HtmlSiteOutput(String recipeBookBaseUrl, String siteBaseUrl, String ogImageUrl) {
            this.recipeBookBaseUrl = recipeBookBaseUrl;
            this.siteBaseUrl = siteBaseUrl;
            this.ogImageUrl = ogImageUrl;
        }

        @Override
        public void begin(RenderEnvironment env) throws Exception {
            renderer = new SiteRenderer(
                    env.localization(),
                    env.outputDir().toString(),
                    recipeBookBaseUrl,
                    siteBaseUrl,
                    ogImageUrl);
            renderer.copyStaticFiles();
            renderer.copyHandbookIcons(env.exportDir());
            renderer.copyEntityPreviews(env.exportDir());
        }

        @Override
        public void writeLocale(Book book, RenderEnvironment env) throws Exception {
            renderer.generate(book, env.textureRenderer());
        }

        @Override
        public void finish(RenderEnvironment env) throws Exception {
            renderer.writeSeoFiles();
        }
    }
}
