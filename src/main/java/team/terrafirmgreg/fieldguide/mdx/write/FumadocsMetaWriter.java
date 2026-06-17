package team.terrafirmgreg.fieldguide.mdx.write;

import team.terrafirmgreg.fieldguide.data.patchouli.BookCategory;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;
import team.terrafirmgreg.fieldguide.gson.JsonUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Writes Fumadocs {@code meta.json} sidecar files. */
public final class FumadocsMetaWriter {

    private FumadocsMetaWriter() {}

    public static String localeRoot(List<BookCategory> categories) {
        List<BookCategory> sorted = new ArrayList<>(categories);
        sorted.sort(Comparator.naturalOrder());
        List<String> pages = sorted.stream().map(BookCategory::getId).toList();
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("pages", pages);
        return JsonUtils.toJson(meta);
    }

    public static String category(BookCategory category, List<BookEntry> entries) {
        List<BookEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.naturalOrder());
        List<String> pages = sorted.stream().map(BookEntry::getRelId).toList();
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("title", category.getName());
        meta.put("icon", category.getIcon());
        meta.put("pages", pages);
        return JsonUtils.toJson(meta);
    }
}
