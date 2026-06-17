package team.terrafirmgreg.fieldguide;

import picocli.CommandLine;
import team.terrafirmgreg.fieldguide.site.SiteGenerator;
import team.terrafirmgreg.fieldguide.mdx.MdxGenerator;

import java.util.concurrent.Callable;

/**
 * field-guide-gen CLI: static HTML ({@link team.terrafirmgreg.fieldguide.output.html.HtmlOutputBackend})
 * and Fumadocs MDX ({@link team.terrafirmgreg.fieldguide.output.mdx.MdxOutputBackend})
 * via {@link team.terrafirmgreg.fieldguide.core.BookGenerationRunner}.
 */
@CommandLine.Command(
        name = "field-guide-gen",
        description = "Field Guide site generator (HTML + experimental MDX)",
        subcommands = {
                FieldGuideCli.Html.class,
                FieldGuideCli.Mdx.class
        },
        mixinStandardHelpOptions = true
)
public final class FieldGuideCli implements Runnable {

    public static void main(String[] args) {
        int code = new CommandLine(new FieldGuideCli()).execute(args);
        System.exit(code);
    }

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    @CommandLine.Command(
            name = "html",
            description = "Generate static HTML site (FreeMarker + Bootstrap)"
    )
    static final class Html implements Callable<Integer> {

        @CommandLine.Mixin
        SiteGenerator delegate;

        @Override
        public Integer call() throws Exception {
            return delegate.call();
        }
    }

    @CommandLine.Command(
            name = "mdx",
            description = "Generate experimental Fumadocs MDX artifacts (work in progress)"
    )
    static final class Mdx implements Callable<Integer> {

        @CommandLine.Mixin
        MdxGenerator delegate;

        @Override
        public Integer call() throws Exception {
            return delegate.call();
        }
    }
}
