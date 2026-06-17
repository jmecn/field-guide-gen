package team.terrafirmgreg.fieldguide.core;

import team.terrafirmgreg.fieldguide.data.patchouli.Book;
import team.terrafirmgreg.fieldguide.render.PageRenderer;

import java.nio.file.Path;

public interface OutputBackend {

    String id();

    Path assetOutputDir(Path outputDir);

    LocaleHooks localeHooks(Book book, RenderEnvironment env);

    SiteOutput siteOutput();

    PageRenderer createPageRenderer(Book book, RenderEnvironment env);
}
