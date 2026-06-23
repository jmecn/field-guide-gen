package team.terrafirmgreg.fieldguide.mdx.render;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.asset.ItemImageResult;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageImage;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageMultiblock;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageQuest;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageRelations;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageSpotlight;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageText;
import team.terrafirmgreg.fieldguide.data.tfc.page.PageTable;
import team.terrafirmgreg.fieldguide.export.EntityRenderResolver;
import team.terrafirmgreg.fieldguide.gson.JsonUtils;
import team.terrafirmgreg.fieldguide.render.TextureRenderer;
import team.terrafirmgreg.fieldguide.site.emi.EmiRecipeIndex;
import team.terrafirmgreg.fieldguide.mdx.emit.MdxRecipeEmitter;
import team.terrafirmgreg.fieldguide.mdx.MdxLinkContext;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MdxPageRendererTest {

    private MdxPageRenderer renderer;

    @BeforeEach
    void setUp() {
        MdxRecipeEmitter recipes = new MdxRecipeEmitter(null, EmiRecipeIndex.load(Path.of("missing-emi")), Map.of());
        renderer = new MdxPageRenderer(
                null,
                null,
                recipes,
                new MdxLinkContext("en_us", "/modern/field-guide"),
                EntityRenderResolver.fromMeta(Map.of()));
    }

    @Test
    void foodAndWaterSnippetProducesExpectedMdx() throws Exception {
        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/food_and_water_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }
        entry.setId("getting_started/food_and_water");
        entry.setRelId("food_and_water");
        entry.setCategoryId("getting_started");

        for (var page : entry.getPages()) {
            renderer.renderPage(entry, page);
        }

        String mdx = String.join("", entry.getBuffer());

        assertTrue(mdx.contains("<span id=\"basics\" />"), "anchor before title");
        assertTrue(mdx.contains("## Basics"), "markdown heading");
        assertTrue(mdx.contains("manage your thirst"), "body text");
        assertTrue(mdx.contains("---"), "empty page divider");
        assertTrue(mdx.contains("<EmiRecipe recipeId=\"tfc:clay_knapping/jug\" />")
                || mdx.contains("<RecipeFallback recipeId=\"tfc:clay_knapping/jug\" />"), "recipe component");
        assertTrue(mdx.contains("[jug](/modern/field-guide/en_us/getting_started/pottery#jug)"), "internal link");
        assertFalse(mdx.contains("</a>"), "no HTML anchors in body");
    }

    @Test
    void spotlightPageProducesPatchouliSpotlightComponent() throws Exception {
        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/spotlight_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }

        PageSpotlight page = (PageSpotlight) entry.getPages().get(0);
        renderer.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("<PatchouliSpotlight title=\"Leather Flask Side\""), "spotlight component");
        assertTrue(mdx.contains("\"kind\": \"item\", \"id\": \"waterflasks:leather_side\""), "item prop");
        assertTrue(mdx.contains("Flask Sides are used in both flask recipes."), "text after spotlight");
    }

    @Test
    void spotlightResolvesIconWhenTextureRendererAvailable() {
        TextureRenderer textures = new TextureRenderer(null, null, null) {
            @Override
            public ItemImageResult getItemImage(String item, boolean placeholder) {
                return ItemImageResult.legacy("assets/icons/test-item.png", "Test Item", item);
            }
        };
        MdxRecipeEmitter recipes = new MdxRecipeEmitter(null, EmiRecipeIndex.load(Path.of("missing-emi")), Map.of());
        MdxPageRenderer withIcons = new MdxPageRenderer(
                null,
                textures,
                recipes,
                new MdxLinkContext("en_us", "/modern/field-guide"),
                EntityRenderResolver.fromMeta(Map.of()));

        BookEntry entry = new BookEntry();
        entry.setId("test/spotlight");
        PageSpotlight page = new PageSpotlight();
        page.setType("patchouli:spotlight");
        page.setTitle("Resolved");
        page.setItem(List.of(new team.terrafirmgreg.fieldguide.data.patchouli.page.PageSpotlightItem("item", "minecraft:diamond")));

        withIcons.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("\"name\": \"Test Item\""), "resolved item name");
        assertTrue(mdx.contains("\"icon\": \"/modern/field-guide/assets/icons/test-item.png\""), "resolved icon url");
    }

    @Test
    void spotlightFallsBackWhenIconResolutionFails() {
        TextureRenderer textures = new TextureRenderer(null, null, null) {
            @Override
            public ItemImageResult getItemImage(String item, boolean placeholder) {
                throw new IllegalStateException("missing icon");
            }
        };
        MdxRecipeEmitter recipes = new MdxRecipeEmitter(null, EmiRecipeIndex.load(Path.of("missing-emi")), Map.of());
        MdxPageRenderer withIcons = new MdxPageRenderer(
                null,
                textures,
                recipes,
                new MdxLinkContext("en_us", "/modern/field-guide"),
                EntityRenderResolver.fromMeta(Map.of()));

        BookEntry entry = new BookEntry();
        entry.setId("test/spotlight");
        PageSpotlight page = new PageSpotlight();
        page.setType("patchouli:spotlight");
        page.setTitle("Missing Icon");
        page.setItem(List.of(new team.terrafirmgreg.fieldguide.data.patchouli.page.PageSpotlightItem("item", "unknown:item")));

        withIcons.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("## Missing Icon"), "title heading on fallback");
        assertTrue(mdx.contains("<Muted tooltip="), "muted fallback");
        assertTrue(mdx.contains("unknown:item"), "item id in fallback");
        assertFalse(mdx.contains("<PatchouliSpotlight"), "no component on fallback");
    }

    @Test
    void tablePageProducesPatchouliTableWithTitleFirst() throws Exception {
        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/table_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }

        PageTable page = (PageTable) entry.getPages().get(0);
        renderer.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.indexOf("## Wolf Variant Locations") < mdx.indexOf("<PatchouliTable"), "title before table");
        assertTrue(mdx.contains("<PatchouliTable data={{"));
        assertTrue(mdx.contains("\"columns\": 1"));
        assertTrue(mdx.contains("\"text\": \"Variant\", \"bold\": true"));
        assertFalse(mdx.contains("size=\"small\""));
    }

    @Test
    void tableSmallPageIncludesSizeAndLegend() throws Exception {
        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/table_small_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }

        PageTable page = (PageTable) entry.getPages().get(0);
        renderer.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("## Glass Color Availability"));
        assertTrue(mdx.contains("The availability of glass colors."));
        assertTrue(mdx.contains("<PatchouliTable size=\"small\" data={{"));
        assertTrue(mdx.contains("\"legend\": [{ \"text\": \"Can be Crafted\""));
        assertTrue(mdx.contains("\"fill\": \"0xff42f2\""));
    }

    @Test
    void imagePageProducesPatchouliImageWithTitleAndCenteredText() throws Exception {
        TextureRenderer textures = new TextureRenderer(null, null, null) {
            @Override
            public String convertImage(String image) {
                return "assets/images/tfg/gui/dog_variants.png";
            }
        };
        MdxPageRenderer withImages = new MdxPageRenderer(
                null,
                textures,
                new MdxRecipeEmitter(null, EmiRecipeIndex.load(Path.of("missing-emi")), Map.of()),
                new MdxLinkContext("en_us", "/modern/field-guide"),
                EntityRenderResolver.fromMeta(Map.of()));

        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/image_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }

        PageImage page = (PageImage) entry.getPages().get(0);
        withImages.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.indexOf("## Dog Variants") < mdx.indexOf("<PatchouliImage"), "title before image");
        assertTrue(mdx.contains("<PatchouliImage images={["));
        assertTrue(mdx.contains("\"/modern/field-guide/assets/images/tfg/gui/dog_variants.png\""));
        assertTrue(mdx.contains("border={true}"));
        assertTrue(mdx.indexOf("<PatchouliImage") < mdx.indexOf("patchouli-center"), "image before centered text");
        assertTrue(mdx.contains("Dog variants by wolf type."));
        assertFalse(mdx.contains("!["), "no markdown image syntax");
    }

    @Test
    void imageCarouselEmitsMultipleUrlsInPatchouliImage() throws Exception {
        TextureRenderer textures = new TextureRenderer(null, null, null) {
            @Override
            public String convertImage(String image) {
                if (image.contains("work_bar_numbers")) {
                    return "assets/images/tfg/gui/work_bar_numbers.png";
                }
                return "assets/images/tfg/gui/target_work.png";
            }
        };
        MdxPageRenderer withImages = new MdxPageRenderer(
                null,
                textures,
                new MdxRecipeEmitter(null, EmiRecipeIndex.load(Path.of("missing-emi")), Map.of()),
                new MdxLinkContext("en_us", "/modern/field-guide"),
                EntityRenderResolver.fromMeta(Map.of()));

        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/image_carousel_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }

        PageImage page = (PageImage) entry.getPages().get(0);
        withImages.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("<PatchouliImage images={["));
        assertTrue(mdx.contains("\"/modern/field-guide/assets/images/tfg/gui/work_bar_numbers.png\""));
        assertTrue(mdx.contains("\"/modern/field-guide/assets/images/tfg/gui/target_work.png\""));
        assertFalse(mdx.contains("border="));
    }

    @Test
    void relationsPageProducesPatchouliRelations() throws Exception {
        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/relations_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }

        PageRelations page = (PageRelations) entry.getPages().get(0);
        renderer.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("<PatchouliRelations title=\"Further Reading\""));
        assertTrue(mdx.contains("\"tfc:getting_started/size_and_weight\""));
        assertTrue(mdx.contains("Optional footer text."));
        assertFalse(mdx.contains("<UnsupportedPage"));
    }

    @Test
    void questPageProducesPatchouliQuest() throws Exception {
        BookEntry entry;
        try (InputStream in = getClass().getResourceAsStream("/entries/quest_snippet.json")) {
            entry = JsonUtils.readFile(in, BookEntry.class);
        }

        PageQuest page = (PageQuest) entry.getPages().get(0);
        renderer.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("<PatchouliQuest title=\"Iron Age\" trigger=\"minecraft:story/iron_tools\" />"));
        assertTrue(mdx.contains("Obtain iron tools."));
        assertFalse(mdx.contains("<UnsupportedPage"));
    }

    @Test
    void multiblockWithGlbUsesPatchouliMultiblockComponent() {
        TextureRenderer textures = new TextureRenderer(null, null, null) {
            @Override
            public String generateMultiblockGLB(PageMultiblock page) {
                return "assets/generated/test.glb";
            }
        };
        MdxPageRenderer withGlb = new MdxPageRenderer(
                null,
                textures,
                new MdxRecipeEmitter(null, EmiRecipeIndex.load(Path.of("missing-emi")), Map.of()),
                new MdxLinkContext("en_us", "/modern/field-guide"),
                EntityRenderResolver.fromMeta(Map.of()));

        BookEntry entry = new BookEntry();
        entry.setId("mechanics/blast_furnace");
        entry.setRelId("blast_furnace");
        PageMultiblock page = new PageMultiblock();
        page.setType("patchouli:multiblock");
        page.setMultiblockId("tfc:blast_furnace");

        withGlb.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("<PatchouliMultiblock glb=\"/modern/field-guide/assets/generated/test.glb\" />"));
        assertFalse(mdx.contains("MultiblockGlbViewer"));
    }

    @Test
    void textPageEscapesAngleBracketPlaceholders() {
        BookEntry entry = new BookEntry();
        PageText page = new PageText();
        page.setType("patchouli:text");
        page.setText(
                "Scheme $(bold)sns:prevented_in_item_containers$(), template $(bold)prevented_in_<registry_name>$(), example $(bold)sns:prevented_in_straw_basket$().");

        renderer.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("**`sns:prevented_in_item_containers`**"));
        assertTrue(mdx.contains("**`prevented_in_<registry_name>`**"));
        assertTrue(mdx.contains("**`sns:prevented_in_straw_basket`**"));
        assertFalse(mdx.contains("**prevented_in_<registry_name>**"));
    }

    @Test
    void veinIndexMultiblockWithoutGlbUsesFallbackNotUnsupported() {
        BookEntry entry = new BookEntry();
        entry.setId("tfg_ores/earth_vein_index");
        entry.setRelId("earth_vein_index");
        PageMultiblock page = new PageMultiblock();
        page.setType("patchouli:multiblock");
        page.setMultiblockId("gtceu:earth_vein");

        renderer.renderPage(entry, page);

        String mdx = String.join("", entry.getBuffer());
        assertTrue(mdx.contains("<PatchouliMultiblock fallback={{ \"multiblockId\": \"gtceu:earth_vein\" }} />"));
        assertFalse(mdx.contains("<UnsupportedPage"));
    }
}
