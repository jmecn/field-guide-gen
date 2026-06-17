package team.terrafirmgreg.fieldguide.core;

import team.terrafirmgreg.fieldguide.export.ExportBundle;
import team.terrafirmgreg.fieldguide.export.ExportModelLoader;
import team.terrafirmgreg.fieldguide.export.EntityRenderResolver;
import team.terrafirmgreg.fieldguide.render.TextureRenderer;
import team.terrafirmgreg.fieldguide.site.ExportLocalizationManager;
import team.terrafirmgreg.fieldguide.site.emi.EmiRecipeIndex;

import java.nio.file.Path;
import java.util.Map;

public final class RenderEnvironment {

    private final ExportBundle bundle;
    private final ExportLocalizationManager localization;
    private final TextureRenderer textureRenderer;
    private final EntityRenderResolver entityRenders;
    private final EmiRecipeIndex emiRecipes;
    private final Map<String, String> recipeMountIds;
    private final Map<String, String> entryOgImages;
    private final Path exportDir;
    private final Path outputDir;
    private final Path assetOutputDir;

    public RenderEnvironment(
            ExportBundle bundle,
            ExportLocalizationManager localization,
            TextureRenderer textureRenderer,
            EntityRenderResolver entityRenders,
            EmiRecipeIndex emiRecipes,
            Map<String, String> recipeMountIds,
            Map<String, String> entryOgImages,
            Path exportDir,
            Path outputDir,
            Path assetOutputDir) {
        this.bundle = bundle;
        this.localization = localization;
        this.textureRenderer = textureRenderer;
        this.entityRenders = entityRenders;
        this.emiRecipes = emiRecipes;
        this.recipeMountIds = recipeMountIds;
        this.entryOgImages = entryOgImages;
        this.exportDir = exportDir;
        this.outputDir = outputDir;
        this.assetOutputDir = assetOutputDir;
    }

    public static RenderEnvironment open(ExportBundle bundle, GenerationOptions options, Path assetOutputDir) {
        ExportModelLoader models = bundle.getAssets().getModels();
        models.setOutputDir(assetOutputDir);
        ExportLocalizationManager l10n = new ExportLocalizationManager(bundle.getLangs());
        var blockstateRefs = new team.terrafirmgreg.fieldguide.export.BlockstateRefResolver(
                bundle.getAssets(), bundle.getTagMembers());
        var multiblockResolver = new team.terrafirmgreg.fieldguide.export.MultiblockRenderResolver(
                bundle.getMultiblocks(), blockstateRefs);
        TextureRenderer textures = new TextureRenderer(models, l10n, bundle.getIcons(), multiblockResolver);
        return new RenderEnvironment(
                bundle,
                l10n,
                textures,
                EntityRenderResolver.fromMeta(bundle.getMeta()),
                EmiRecipeIndex.load(BookGenerationRunner.resolveEmiRoot(options)),
                bundle.getRecipeMountIds(),
                bundle.getEntryOgImages(),
                options.exportDir(),
                options.outputDir(),
                assetOutputDir);
    }

    public ExportBundle bundle() {
        return bundle;
    }

    public ExportLocalizationManager localization() {
        return localization;
    }

    public TextureRenderer textureRenderer() {
        return textureRenderer;
    }

    public EntityRenderResolver entityRenders() {
        return entityRenders;
    }

    public EmiRecipeIndex emiRecipes() {
        return emiRecipes;
    }

    public Map<String, String> recipeMountIds() {
        return recipeMountIds;
    }

    public Map<String, String> entryOgImages() {
        return entryOgImages;
    }

    public Path exportDir() {
        return exportDir;
    }

    public Path outputDir() {
        return outputDir;
    }

    public Path assetOutputDir() {
        return assetOutputDir;
    }
}
