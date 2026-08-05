package team.terrafirmgreg.fieldguide.output.mdx;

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
import team.terrafirmgreg.fieldguide.mdx.MdxLinkContext;
import team.terrafirmgreg.fieldguide.mdx.emit.MdxRecipeEmitter;
import team.terrafirmgreg.fieldguide.mdx.render.MdxPageRenderer;
import team.terrafirmgreg.fieldguide.mdx.write.MdxSiteWriter;
import team.terrafirmgreg.fieldguide.render.PageRenderer;

import java.nio.file.Path;

/**
 * Fumadocs MDX artifact backend ({@code field-guide-gen mdx}).
 *
 * <p>Adapts {@link MdxPageRenderer} and {@link MdxSiteWriter} to the generic
 * {@link OutputBackend} contract, producing {@code content/field-guide/<locale>}
 * MDX sources and {@code public/field-guide} static assets.</p>
 */
@Slf4j
public class MdxOutputBackend implements OutputBackend {

    private final String siteBasePath;

    public MdxOutputBackend(String siteBasePath) {
        this.siteBasePath = siteBasePath;
    }

    @Override
    public String id() {
        return "mdx";
    }

    @Override
    public Path assetOutputDir(Path outputDir) {
        // Matches MdxSiteWriter.publicRoot so GLBs land alongside icons/entities.
        return outputDir.resolve("public/field-guide");
    }

    @Override
    public LocaleHooks localeHooks(Book book, RenderEnvironment env) {
        return new MdxLocaleHooks(env.localization());
    }

    @Override
    public SiteOutput siteOutput() {
        return new MdxSiteOutput();
    }

    @Override
    public PageRenderer createPageRenderer(Book book, RenderEnvironment env) {
        MdxLinkContext linkContext = new MdxLinkContext(book.getLanguage().getKey(), siteBasePath);
        MdxRecipeEmitter recipes = new MdxRecipeEmitter(
                env.localization(),
                env.emiRecipes(),
                env.recipeMountIds());
        return new MdxPageRenderer(
                env.localization(),
                env.textureRenderer(),
                recipes,
                linkContext,
                env.entityRenders());
    }

    /** Keeps the current language in sync with the book being rendered. */
    private static final class MdxLocaleHooks implements LocaleHooks {

        private final LocalizationManager localizationManager;

        private MdxLocaleHooks(LocalizationManager localizationManager) {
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

    /** Adapts {@link MdxSiteWriter} to the {@link SiteOutput} lifecycle. */
    private static final class MdxSiteOutput implements SiteOutput {

        private MdxSiteWriter writer;

        @Override
        public void begin(RenderEnvironment env) throws Exception {
            writer = new MdxSiteWriter(env.outputDir(), env.localization());
            writer.copyPublicAssets(env.exportDir());
        }

        @Override
        public void writeLocale(Book book, RenderEnvironment env) throws Exception {
            writer.writeLocale(book);
        }

        @Override
        public void finish(RenderEnvironment env) throws Exception {
        }
    }
}
