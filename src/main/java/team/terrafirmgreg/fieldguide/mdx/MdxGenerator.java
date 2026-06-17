package team.terrafirmgreg.fieldguide.mdx;

import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine;
import team.terrafirmgreg.fieldguide.core.BookGenerationRunner;
import team.terrafirmgreg.fieldguide.core.GenerationOptions;
import team.terrafirmgreg.fieldguide.mdx.MdxLinkContext;
import team.terrafirmgreg.fieldguide.output.mdx.MdxOutputBackend;

import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.Callable;

@Slf4j
public class MdxGenerator implements Callable<Integer> {

    @CommandLine.Option(
            names = {"-e", "--export-dir"},
            required = true,
            description = "guide-export root (manifest.json + assets/ + data/)"
    )
    String exportDir;

    @CommandLine.Option(
            names = {"-o", "--output-dir"},
            description = "MDX artifact output directory",
            defaultValue = "./site-artifact"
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
            names = {"--site-base-path"},
            description = "Public URL path prefix for internal links (no trailing slash)",
            defaultValue = MdxLinkContext.DEFAULT_SITE_BASE
    )
    String siteBasePath;

    @Override
    public Integer call() throws Exception {
        GenerationOptions options = new GenerationOptions(
                Paths.get(exportDir),
                Paths.get(outputDir),
                locales,
                emiDir == null || emiDir.isBlank() ? null : Paths.get(emiDir));
        return BookGenerationRunner.run(options, new MdxOutputBackend(siteBasePath));
    }
}
