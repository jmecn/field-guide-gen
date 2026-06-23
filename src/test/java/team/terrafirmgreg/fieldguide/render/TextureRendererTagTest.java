package team.terrafirmgreg.fieldguide.render;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import team.terrafirmgreg.fieldguide.asset.ItemImageResult;
import team.terrafirmgreg.fieldguide.export.ExportModelLoader;
import team.terrafirmgreg.fieldguide.export.IconCatalog;
import team.terrafirmgreg.fieldguide.export.TagMemberIndex;
import team.terrafirmgreg.fieldguide.localization.Language;
import team.terrafirmgreg.fieldguide.localization.LocalizationManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TextureRendererTagTest {

    @Test
    void resolvesBlockTagMembersForLogSpotlight(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("index"));
        Files.createDirectories(root.resolve("assets/icons"));
        Files.writeString(root.resolve("index/tag-members.json"), """
                {
                  "blocks": {
                    "tfc:willow_logs": ["tfc:wood/log/willow"]
                  }
                }
                """);
        Files.writeString(root.resolve("assets/icons/index.json"), """
                {
                  "cellSize": 32,
                  "items": {
                    "tfc:wood/log/willow": { "page": 0, "x": 0, "y": 0 },
                    "minecraft_web_export:missing_icon": { "page": 0, "x": 32, "y": 0 }
                  }
                }
                """);

        ExportModelLoader loader = new ExportModelLoader(root, TagMemberIndex.load(root));
        IconCatalog icons = IconCatalog.load(root);
        TextureRenderer renderer = new TextureRenderer(loader, stubL10n(), icons);

        ItemImageResult result = renderer.getItemImage("#tfc:willow_logs", false);

        assertTrue(result.isAtlas());
        assertEquals("tfc:willow_logs", result.getEmiTagId());
        assertEquals("tfc:wood/log/willow", result.primaryAtlas().registryId());
    }

    @Test
    void unknownTagFallsBackToMissingIcon(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("assets/icons"));
        Files.writeString(root.resolve("assets/icons/index.json"), """
                {
                  "cellSize": 32,
                  "items": {
                    "minecraft_web_export:missing_icon": { "page": 0, "x": 0, "y": 0 }
                  }
                }
                """);

        ExportModelLoader loader = new ExportModelLoader(root, TagMemberIndex.load(root));
        IconCatalog icons = IconCatalog.load(root);
        TextureRenderer renderer = new TextureRenderer(loader, stubL10n(), icons);

        ItemImageResult result = renderer.getItemImage("#afc:tualang_logs", false);

        assertTrue(result.isAtlas());
        assertEquals("afc:tualang_logs", result.getEmiTagId());
        assertEquals(IconCatalog.MISSING_ICON_ID, result.primaryAtlas().registryId());
    }

    @Test
    void loadTagMembersPrefersItemsOverBlocks(@TempDir Path root) throws Exception {
        Files.createDirectories(root.resolve("index"));
        Files.writeString(root.resolve("index/tag-members.json"), """
                {
                  "items": { "forge:ingots": ["minecraft:copper_ingot"] },
                  "blocks": { "forge:ingots": ["minecraft:stone"] }
                }
                """);

        ExportModelLoader loader = new ExportModelLoader(root, TagMemberIndex.load(root));
        assertEquals(List.of("minecraft:copper_ingot"), loader.loadTagMembers("forge:ingots"));
    }

    private static LocalizationManager stubL10n() {
        return new LocalizationManager() {
            @Override
            public void switchLanguage(Language lang) {}

            @Override
            public Language getCurrentLanguage() {
                return Language.EN_US;
            }

            @Override
            public String translate(String... keys) {
                return keys.length > 0 ? keys[0] : "";
            }

            @Override
            public String translateWithArgs(String key, Object... args) {
                return key + ":" + args[0];
            }

            @Override
            public Map<String, String> getKeybindings() {
                return Map.of();
            }

            @Override
            public void lazyLoadNamespace(String namespace) {}
        };
    }
}
