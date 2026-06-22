package team.terrafirmgreg.fieldguide.mdx.emit;

import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageQuest;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PatchouliQuestEmitterTest {

    @Test
    void emitsQuestWithTrigger() {
        PageQuest page = new PageQuest();
        page.setTitle("Iron Age");
        page.setTrigger("minecraft:story/iron_tools");

        List<String> buffer = new ArrayList<>();
        PatchouliQuestEmitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertEquals(
                "<PatchouliQuest title=\"Iron Age\" trigger=\"minecraft:story/iron_tools\" />\n\n",
                mdx);
    }

    @Test
    void emitsQuestWithoutTrigger() {
        PageQuest page = new PageQuest();
        page.setTitle("Manual Quest");

        List<String> buffer = new ArrayList<>();
        PatchouliQuestEmitter.emit(buffer, page);

        assertEquals("<PatchouliQuest title=\"Manual Quest\" />\n\n", buffer.get(0));
    }
}
