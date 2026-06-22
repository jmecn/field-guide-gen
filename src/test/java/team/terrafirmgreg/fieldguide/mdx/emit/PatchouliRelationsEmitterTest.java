package team.terrafirmgreg.fieldguide.mdx.emit;

import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageQuest;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageRelations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PatchouliRelationsEmitterTest {

    @Test
    void emitsRelationsComponent() {
        PageRelations page = new PageRelations();
        page.setTitle("Further Reading");
        page.setEntries(List.of(
                "tfc:getting_started/size_and_weight",
                "tfc:mechanics/drinks"));

        List<String> buffer = new ArrayList<>();
        PatchouliRelationsEmitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertTrue(mdx.contains("<PatchouliRelations title=\"Further Reading\""));
        assertTrue(mdx.contains("\"tfc:getting_started/size_and_weight\""));
        assertTrue(mdx.contains("\"tfc:mechanics/drinks\""));
    }

    @Test
    void skipsWhenEntriesMissing() {
        PageRelations page = new PageRelations();
        page.setTitle("Empty");

        List<String> buffer = new ArrayList<>();
        PatchouliRelationsEmitter.emit(buffer, page);

        assertTrue(buffer.isEmpty());
    }
}
