package team.terrafirmgreg.fieldguide.site;

import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine;
import team.terrafirmgreg.fieldguide.core.BookGenerationRunner;
import team.terrafirmgreg.fieldguide.core.GenerationOptions;
import team.terrafirmgreg.fieldguide.output.html.HtmlOutputBackend;

import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.Callable;

@Slf4j
public class SiteGenerator implements Callable<Integer> {

    @CommandLine.Option(
            names = {"-e", "--export-dir"},
            required = true,
            description = "guide-export root (manifest.json + assets/ + data/)"
    )
    String exportDir;

    @CommandLine.Option(
            names = {"-o", "--output-dir"},
            description = "Static site output directory",
            defaultValue = "./dist"
    )
    String outputDir;

    @CommandLine.Option(
            names = {"--locales"},
            description = "Comma-separated locale codes (default: all in export)",
            split = ","
    )
    List<String> locales;

    @CommandLine.Option(
            names = {"--emi-dir"},
            description = "EMI export bundle root (bundle.json + recipes/); default: <export-dir>/../emi"
    )
    String emiDir;

    @CommandLine.Option(
            names = {"--recipe-book-base-url"},
            description = "External recipe viewer base URL for EMI item/tag links (empty = disable)",
            defaultValue = SiteRenderer.DEFAULT_RECIPE_BOOK_BASE_URL
    )
    String recipeBookBaseUrl;

    @CommandLine.Option(
            names = {"--site-base-url"},
            description = "Public site base URL for canonical links, Open Graph, and sitemap (no trailing slash)",
            defaultValue = SiteSeo.DEFAULT_SITE_BASE_URL
    )
    String siteBaseUrl;

    @CommandLine.Option(
            names = {"--og-image-url"},
            description = "Default Open Graph / Twitter image URL (wiki logo recommended)",
            defaultValue = SiteSeo.DEFAULT_OG_IMAGE_URL
    )
    String ogImageUrl;

    public static void main(String[] args) {
        int code = new CommandLine(new SiteGenerator()).execute(args);
        System.exit(code);
    }

    @Override
    public Integer call() throws Exception {
        GenerationOptions options = new GenerationOptions(
                Paths.get(exportDir),
                Paths.get(outputDir),
                locales,
                emiDir == null || emiDir.isBlank() ? null : Paths.get(emiDir));
        return BookGenerationRunner.run(
                options,
                new HtmlOutputBackend(recipeBookBaseUrl, siteBaseUrl, ogImageUrl));
    }
}
