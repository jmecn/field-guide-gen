package team.terrafirmgreg.fieldguide.mdx.render;

import lombok.extern.slf4j.Slf4j;
import team.terrafirmgreg.fieldguide.asset.ItemImageResult;
import team.terrafirmgreg.fieldguide.data.patchouli.BookEntry;
import team.terrafirmgreg.fieldguide.data.patchouli.BookPage;
import team.terrafirmgreg.fieldguide.data.patchouli.page.*;
import team.terrafirmgreg.fieldguide.data.tfc.page.*;
import team.terrafirmgreg.fieldguide.export.EntityRenderResolver;
import team.terrafirmgreg.fieldguide.export.IconRef;
import team.terrafirmgreg.fieldguide.localization.I18n;
import team.terrafirmgreg.fieldguide.localization.LocalizationManager;
import team.terrafirmgreg.fieldguide.render.AbstractPageRenderer;
import team.terrafirmgreg.fieldguide.render.TextureRenderer;
import team.terrafirmgreg.fieldguide.mdx.emit.MdxRecipeEmitter;
import team.terrafirmgreg.fieldguide.mdx.emit.PatchouliImageEmitter;
import team.terrafirmgreg.fieldguide.mdx.emit.PatchouliTableEmitter;
import team.terrafirmgreg.fieldguide.mdx.MdxLinkContext;
import team.terrafirmgreg.fieldguide.mdx.MdxTextFormatter;

import java.util.List;

/** MDX implementation of {@link team.terrafirmgreg.fieldguide.render.PageRenderer} (parallel to {@link team.terrafirmgreg.fieldguide.render.HtmlPageRenderer}). */
@Slf4j
public class MdxPageRenderer extends AbstractPageRenderer {

    private final MdxRecipeEmitter recipes;
    private final MdxLinkContext linkContext;
    private final PatchouliTableEmitter tables = new PatchouliTableEmitter();
    private final PatchouliImageEmitter images;

    public MdxPageRenderer(
            LocalizationManager localizationManager,
            TextureRenderer textureRenderer,
            MdxRecipeEmitter recipes,
            MdxLinkContext linkContext,
            EntityRenderResolver entityRenders) {
        super(localizationManager, textureRenderer, entityRenders);
        this.recipes = recipes;
        this.linkContext = linkContext;
        this.images = new PatchouliImageEmitter(textureRenderer, this::assetUrl);
    }

    @Override
    protected void emitPageAnchor(BookEntry entry, String anchor) {
        entry.getBuffer().add("<a id=\"" + escapeAttr(anchor) + "\" />\n\n");
    }

    @Override
    protected void emitEmptyPage(List<String> buffer) {
        buffer.add("---\n\n");
    }

    @Override
    protected void formatText(BookEntry entry, List<String> buffer, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        MdxTextFormatter.formatText(buffer, text, localizationManager, bookMacros, linkContext);
        buffer.add("\n\n");
        entry.addSearchContent(MdxTextFormatter.searchStrip(text));
    }

    @Override
    protected void formatTitle(BookEntry entry, List<String> buffer, String title) {
        if (title == null || title.isBlank()) {
            return;
        }
        String stripped = MdxTextFormatter.stripVanillaFormatting(title);
        buffer.add("## " + stripped + "\n\n");
        entry.addSearchContent(stripped);
    }

    @Override
    protected void formatCenteredText(BookEntry entry, List<String> buffer, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        buffer.add("<div className=\"patchouli-center\">\n\n");
        formatText(entry, buffer, text);
        buffer.add("</div>\n\n");
    }

    @Override
    protected void renderPageLink(BookEntry entry, List<String> buffer, PageLink pageLink) {
        formatText(entry, buffer, pageLink.getText());
        emitExternalLink(buffer, pageLink.getLinkText(), pageLink.getUrl());
    }

    @Override
    protected void renderImagePage(BookEntry entry, List<String> buffer, PageImage pageImage) {
        images.emit(buffer, pageImage);
    }

    @Override
    protected void emitRecipe(List<String> buffer, String recipeId) {
        recipes.emitRecipe(buffer, recipeId);
    }

    @Override
    protected void renderSpotlightPage(BookEntry entry, List<String> buffer, PageSpotlight page) {
        List<PageSpotlightItem> items = page.getItem();
        if (items == null || items.isEmpty()) {
            log.warn("Spotlight page missing item: {}", page);
            return;
        }
        String title = page.getTitle() == null ? "" : MdxTextFormatter.stripVanillaFormatting(page.getTitle());
        if (!title.isBlank()) {
            entry.addSearchContent(title);
        }
        if (textureRenderer == null) {
            emitSpotlightComponent(buffer, title, items, entry, false);
            return;
        }
        try {
            emitSpotlightComponent(buffer, title, items, entry, true);
        } catch (Exception e) {
            log.error("Failed to resolve spotlight items for page: {}", page, e);
            emitSpotlightFallback(entry, buffer, page, items);
        }
    }

    private void emitSpotlightComponent(
            List<String> buffer,
            String title,
            List<PageSpotlightItem> items,
            BookEntry entry,
            boolean resolveIcons) {
        StringBuilder props = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                props.append(", ");
            }
            props.append(buildSpotlightItemProp(items.get(i), entry, resolveIcons));
        }
        props.append(']');
        buffer.add(String.format(
                "<PatchouliSpotlight title=\"%s\" items={%s} />\n\n",
                escapeAttr(title),
                props));
    }

    private String buildSpotlightItemProp(PageSpotlightItem item, BookEntry entry, boolean resolveIcons) {
        boolean isTag = "tag".equals(item.getType());
        String kind = isTag ? "tag" : "item";
        String id = item.getText();
        StringBuilder prop = new StringBuilder();
        prop.append("{ \"kind\": \"").append(kind).append("\", \"id\": \"").append(escapeAttr(id)).append("\"");
        if (resolveIcons) {
            String lookupId = isTag ? "#" + id : id;
            ItemImageResult icon = textureRenderer.getItemImage(lookupId, false);
            appendSpotlightIconProps(prop, icon, entry);
        }
        prop.append(" }");
        return prop.toString();
    }

    private void appendSpotlightIconProps(StringBuilder prop, ItemImageResult icon, BookEntry entry) {
        if (icon.getName() != null && !icon.getName().isBlank()) {
            prop.append(", \"name\": \"").append(escapeAttr(icon.getName())).append("\"");
            entry.addSearchContent(icon.getName());
        }
        if (icon.isEmiTag()) {
            prop.append(", \"emiTagId\": \"").append(escapeAttr(icon.getEmiTagId())).append("\"");
            return;
        }
        if (icon.isCarousel()) {
            prop.append(", \"icons\": [");
            List<IconRef> refs = icon.getAtlasIcons();
            for (int i = 0; i < refs.size(); i++) {
                if (i > 0) {
                    prop.append(", ");
                }
                appendAtlasIconProp(prop, refs.get(i));
            }
            prop.append(']');
            return;
        }
        if (icon.isAtlas()) {
            IconRef ref = icon.primaryAtlas();
            prop.append(", \"icon\": \"").append(escapeAttr(assetUrl(ref.relativeAtlasPath()))).append("\"");
            prop.append(", \"iconStyle\": \"").append(escapeAttr(ref.toImgStyle())).append("\"");
            return;
        }
        String path = icon.previewPath();
        if (path != null && !path.isBlank()) {
            prop.append(", \"icon\": \"").append(escapeAttr(assetUrl(path))).append("\"");
        }
    }

    private void appendAtlasIconProp(StringBuilder prop, IconRef ref) {
        prop.append("{ \"src\": \"").append(escapeAttr(assetUrl(ref.relativeAtlasPath()))).append("\"");
        prop.append(", \"style\": \"").append(escapeAttr(ref.toImgStyle())).append("\" }");
    }

    private void emitSpotlightFallback(
            BookEntry entry,
            List<String> buffer,
            PageSpotlight page,
            List<PageSpotlightItem> items) {
        formatTitle(entry, buffer, page.getTitle());
        StringBuilder codes = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                codes.append(", ");
            }
            PageSpotlightItem item = items.get(i);
            if ("tag".equals(item.getType())) {
                codes.append('#').append(item.getText());
            } else {
                codes.append(item.getText());
            }
        }
        String label = localizationManager != null
                ? localizationManager.translate(items.size() > 1 ? I18n.ITEMS : I18n.ITEM)
                : (items.size() > 1 ? "Items" : "Item");
        String tooltip = localizationManager != null
                ? localizationManager.translate(I18n.ITEM_ONLY_IN_GAME)
                : "Item preview only available in game";
        buffer.add(String.format(
                "<Muted tooltip=\"%s\">%s: `%s`</Muted>\n\n",
                escapeAttr(tooltip),
                escapeAttr(label),
                codes.toString().replace("`", "\\`")));
    }

    @Override
    protected void renderEntityPage(List<String> buffer, PageEntity page) {
        entityRenders.resolve(page).ifPresentOrElse(
                record -> buffer.add(String.format(
                        "<PatchouliEntity src=\"%s\" width={%d} height={%d} alt=\"%s\" />\n\n",
                        assetUrl(record.path()),
                        record.width(),
                        record.height(),
                        escapeAttr(entityAltText(page)))),
                () -> {
                    String entityId = page.getEntityId() != null ? page.getEntityId() : "unknown";
                    String tooltip = localizationManager.translate(I18n.ENTITY_ONLY_IN_GAME);
                    String label = localizationManager.translate(I18n.ENTITY);
                    buffer.add(String.format(
                            "<Muted tooltip=\"%s\">%s: `%s`</Muted>\n\n",
                            escapeAttr(tooltip),
                            escapeAttr(label),
                            entityId.replace("`", "\\`")));
                });
    }

    @Override
    protected void renderMultiblockPage(List<String> buffer, PageMultiblock page) {
        try {
            String glbPath = textureRenderer.generateMultiblockGLB(page);
            if (glbPath != null && glbPath.endsWith(".glb")) {
                buffer.add(String.format(
                        "<MultiblockGlbViewer src=\"%s\" />\n\n",
                        assetUrl(glbPath)));
                return;
            }
        } catch (Exception e) {
            log.error("Failed to generate multiblock GLB", e);
        }
        emitUnsupported(buffer, page.getType());
    }

    @Override
    protected void renderMultiMultiblockPage(List<String> buffer, PageMultiMultiblock page) {
        try {
            List<String> glbPaths = textureRenderer.generateMultiMultiblockGLB(page);
            if (glbPaths != null && !glbPaths.isEmpty()) {
                StringBuilder srcs = new StringBuilder("[");
                for (int i = 0; i < glbPaths.size(); i++) {
                    if (i > 0) {
                        srcs.append(", ");
                    }
                    srcs.append("\"").append(assetUrl(glbPaths.get(i))).append("\"");
                }
                srcs.append(']');
                buffer.add(String.format("<MultiblockGlbViewer srcs={%s} />\n\n", srcs));
                return;
            }
        } catch (Exception e) {
            log.error("Failed to generate multi-multiblock GLB", e);
        }
        emitUnsupported(buffer, page.getType());
    }

    @Override
    protected void renderTablePage(BookEntry entry, List<String> buffer, PageTable pageTable) {
        formatTitle(entry, buffer, pageTable.getTitle());
        formatText(entry, buffer, pageTable.getText());
        tables.emit(buffer, pageTable);
    }

    @Override
    protected void onUnrecognizedPage(BookEntry entry, List<String> buffer, BookPage page) {
        emitUnsupported(buffer, page.getType());
    }

    private String assetUrl(String relativePath) {
        return linkContext.siteBasePath() + "/" + relativePath.replaceFirst("^/+", "");
    }

    private void emitExternalLink(List<String> buffer, String linkText, String url) {
        if (url == null || url.isBlank() || linkText == null || linkText.isBlank()) {
            return;
        }
        String label = MdxTextFormatter.stripVanillaFormatting(linkText);
        buffer.add("[" + label + " ↪](" + url + ")\n\n");
    }

    private void emitUnsupported(List<String> buffer, String type) {
        buffer.add(String.format("<UnsupportedPage type=\"%s\" />\n\n", escapeAttr(type)));
    }

    private static String escapeAttr(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;");
    }
}
