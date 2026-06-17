package team.terrafirmgreg.fieldguide.mdx.emit;

import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageImage;
import team.terrafirmgreg.fieldguide.render.TextureRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PatchouliImageEmitterTest {

    private static final Map<String, String> PATHS = Map.of(
            "tfg:textures/gui/a.png", "assets/images/tfg/gui/a.png",
            "tfg:textures/gui/b.png", "assets/images/tfg/gui/b.png");

    private final TextureRenderer textures = new TextureRenderer(null, null, null) {
        @Override
        public String convertImage(String image) {
            String path = PATHS.get(image);
            if (path == null) {
                throw new IllegalArgumentException("unknown: " + image);
            }
            return path;
        }
    };

    private final PatchouliImageEmitter emitter =
            new PatchouliImageEmitter(textures, p -> "/modern/field-guide/" + p);

    @Test
    void singleImageEmitsPatchouliImage() {
        PageImage page = imagePage(List.of("tfg:textures/gui/a.png"), true);

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertTrue(mdx.contains("<PatchouliImage images={["));
        assertTrue(mdx.contains("\"/modern/field-guide/assets/images/tfg/gui/a.png\""));
        assertTrue(mdx.contains("border={true}"));
        assertFalse(mdx.contains("!["), "no markdown image");
    }

    @Test
    void multipleImagesEmitSinglePatchouliImageForCarousel() {
        PageImage page = imagePage(
                List.of("tfg:textures/gui/a.png", "tfg:textures/gui/b.png"),
                false);

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertTrue(mdx.contains("<PatchouliImage images={["));
        assertTrue(mdx.contains("\"/modern/field-guide/assets/images/tfg/gui/a.png\""));
        assertTrue(mdx.contains("\"/modern/field-guide/assets/images/tfg/gui/b.png\""));
        assertFalse(mdx.contains("border="));
    }

    @Test
    void skipsFailedImagesAndEmitsRemaining() {
        PageImage page = imagePage(
                List.of("missing:textures/x.png", "tfg:textures/gui/a.png"),
                false);

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertTrue(mdx.contains("<PatchouliImage images={["));
        assertTrue(mdx.contains("\"/modern/field-guide/assets/images/tfg/gui/a.png\""));
        assertFalse(mdx.contains("missing:textures"));
    }

    @Test
    void unsupportedWhenAllImagesFail() {
        PageImage page = imagePage(List.of("missing:textures/x.png"), false);

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        assertEquals(1, buffer.size());
        assertTrue(buffer.get(0).contains("<UnsupportedPage type=\"patchouli:image\""));
    }

    @Test
    void unsupportedWhenTextureRendererMissing() {
        PatchouliImageEmitter noTextures = new PatchouliImageEmitter(null, p -> p);
        PageImage page = imagePage(List.of("tfg:textures/gui/a.png"), false);

        List<String> buffer = new ArrayList<>();
        noTextures.emit(buffer, page);

        assertTrue(buffer.get(0).contains("<UnsupportedPage"));
    }

    private static PageImage imagePage(List<String> images, boolean border) {
        PageImage page = new PageImage();
        page.setType("patchouli:image");
        page.setImages(images);
        page.setBorder(border);
        return page;
    }
}
