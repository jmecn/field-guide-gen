package team.terrafirmgreg.fieldguide.mdx.emit;

import lombok.extern.slf4j.Slf4j;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageImage;
import team.terrafirmgreg.fieldguide.render.TextureRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Emits {@code <PatchouliImage images={[...]} />} from {@link PageImage} (single or carousel). */
@Slf4j
public class PatchouliImageEmitter {

    private final TextureRenderer textureRenderer;
    private final Function<String, String> assetUrl;

    public PatchouliImageEmitter(TextureRenderer textureRenderer, Function<String, String> assetUrl) {
        this.textureRenderer = textureRenderer;
        this.assetUrl = assetUrl;
    }

    public void emit(List<String> buffer, PageImage page) {
        List<String> images = page.getImages();
        if (images == null || images.isEmpty()) {
            return;
        }
        if (textureRenderer == null) {
            log.warn("TextureRenderer missing; cannot resolve image page");
            emitUnsupported(buffer, page.getType());
            return;
        }

        List<String> resolved = new ArrayList<>();
        for (String image : images) {
            try {
                resolved.add(assetUrl.apply(textureRenderer.convertImage(image)));
            } catch (Exception e) {
                log.error("Failed to convert image: {}", image, e);
            }
        }

        if (resolved.isEmpty()) {
            emitUnsupported(buffer, page.getType());
            return;
        }

        StringBuilder imagesProp = new StringBuilder("[");
        for (int i = 0; i < resolved.size(); i++) {
            if (i > 0) {
                imagesProp.append(", ");
            }
            imagesProp.append('"').append(escapeAttr(resolved.get(i))).append('"');
        }
        imagesProp.append(']');

        String borderAttr = Boolean.TRUE.equals(page.getBorder()) ? " border={true}" : "";
        buffer.add(String.format("<PatchouliImage images={%s}%s />\n\n", imagesProp, borderAttr));
    }

    private static void emitUnsupported(List<String> buffer, String type) {
        buffer.add(String.format("<UnsupportedPage type=\"%s\" />\n\n", escapeAttr(type)));
    }

    private static String escapeAttr(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
