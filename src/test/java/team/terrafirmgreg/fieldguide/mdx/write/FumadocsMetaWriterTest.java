package team.terrafirmgreg.fieldguide.mdx.write;

import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.data.patchouli.BookCategory;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FumadocsMetaWriterTest {

    @Test
    void categoryMetaOrdersEntriesBySortnum() {
        BookCategory category = new BookCategory();
        category.setId("getting_started");
        category.setName("Getting Started");
        category.setIcon("tfc:item/food/orange");

        BookEntry a = entry("food_and_water", 0);
        BookEntry b = entry("size_and_weight", 0);
        BookEntry c = entry("introduction", -1);

        String json = FumadocsMetaWriter.category(category, List.of(a, b, c));

        assertTrue(json.contains("\"pages\""));
        int intro = json.indexOf("introduction");
        int food = json.indexOf("food_and_water");
        int size = json.indexOf("size_and_weight");
        assertTrue(intro >= 0 && food >= 0 && size >= 0);
        assertTrue(intro < food, "lower sortnum first");
        assertTrue(intro < size);
        assertTrue(food < size, "tie-break alphabetically by entry id");
    }

    private static BookEntry entry(String relId, int sort) {
        BookEntry entry = new BookEntry();
        entry.setRelId(relId);
        entry.setId("getting_started/" + relId);
        entry.setSort(sort);
        return entry;
    }
}
