package team.terrafirmgreg.fieldguide.core;

import team.terrafirmgreg.fieldguide.data.patchouli.Book;
import team.terrafirmgreg.fieldguide.data.patchouli.BookCategory;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;
import team.terrafirmgreg.fieldguide.data.patchouli.BookPage;

public interface LocaleHooks {

    void prepareBook(Book book, RenderEnvironment env);

    void prepareCategory(BookCategory category, Book book, RenderEnvironment env);

    void prepareEntry(BookEntry entry, RenderEnvironment env);

    void onPageRenderError(BookPage page, Exception error);
}
