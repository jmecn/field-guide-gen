package team.terrafirmgreg.fieldguide.core;

import team.terrafirmgreg.fieldguide.data.patchouli.Book;

public interface SiteOutput {

    void begin(RenderEnvironment env) throws Exception;

    void writeLocale(Book book, RenderEnvironment env) throws Exception;

    void finish(RenderEnvironment env) throws Exception;
}
