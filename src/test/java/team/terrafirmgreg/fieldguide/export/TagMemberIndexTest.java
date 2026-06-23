package team.terrafirmgreg.fieldguide.export;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TagMemberIndexTest {

    @Test
    void loadsTagMembersIndex(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("index"));
        Files.writeString(root.resolve("index/tag-members.json"), """
                {
                  "items": {
                    "forge:ingots/copper": ["minecraft:copper_ingot"]
                  },
                  "blocks": {},
                  "fluids": {}
                }
                """);

        TagMemberIndex idx = TagMemberIndex.load(root);
        assertEquals(List.of("minecraft:copper_ingot"), idx.getItemMembers("forge:ingots/copper"));
        assertTrue(idx.getBlockMembers("forge:ingots/copper").isEmpty());
    }

    @Test
    void exportLoaderFallsBackToBlockTagMembers(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("index"));
        Files.writeString(root.resolve("index/tag-members.json"), """
                {
                  "blocks": {
                    "afc:tualang_logs": ["afc:wood/log/tualang"]
                  }
                }
                """);

        ExportModelLoader loader = new ExportModelLoader(root, TagMemberIndex.load(root));
        assertEquals(List.of("afc:wood/log/tualang"), loader.loadTagMembers("afc:tualang_logs"));
        assertTrue(loader.loadItemTag("afc:tualang_logs").isEmpty());
    }
}
