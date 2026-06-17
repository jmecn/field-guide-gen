package team.terrafirmgreg.fieldguide.mdx.emit;

import lombok.extern.slf4j.Slf4j;
import team.terrafirmgreg.fieldguide.localization.I18n;
import team.terrafirmgreg.fieldguide.localization.LocalizationManager;
import team.terrafirmgreg.fieldguide.site.emi.EmiRecipeIndex;

import java.util.List;
import java.util.Map;

/** Resolves handbook recipe ids to {@code <EmiRecipe />} or {@code <RecipeFallback />}. */
@Slf4j
public class MdxRecipeEmitter {

    private final LocalizationManager localizationManager;
    private final EmiRecipeIndex emiRecipes;
    private final Map<String, String> recipeMountIds;

    public MdxRecipeEmitter(
            LocalizationManager localizationManager,
            EmiRecipeIndex emiRecipes,
            Map<String, String> recipeMountIds) {
        this.localizationManager = localizationManager;
        this.emiRecipes = emiRecipes;
        this.recipeMountIds = recipeMountIds == null ? Map.of() : Map.copyOf(recipeMountIds);
    }

    public void emitRecipe(List<String> buffer, String recipeId) {
        if (recipeId == null || recipeId.isBlank()) {
            return;
        }
        String mountId = recipeMountIds.getOrDefault(recipeId, recipeId);
        if (emiRecipes != null && !emiRecipes.isEmpty() && !emiRecipes.contains(mountId)) {
            String tmrvFallback = tmrvRecipeId(recipeId);
            if (tmrvFallback != null && emiRecipes.contains(tmrvFallback)) {
                mountId = tmrvFallback;
            }
        }
        if (emiRecipes != null && !emiRecipes.isEmpty() && !emiRecipes.contains(mountId)) {
            log.debug("Recipe not in EMI export, using fallback: {} (mount={})", recipeId, mountId);
            buffer.add(String.format("<RecipeFallback recipeId=\"%s\" />\n\n", escapeAttr(recipeId)));
            return;
        }
        buffer.add(String.format("<EmiRecipe recipeId=\"%s\" />\n\n", escapeAttr(mountId)));
    }

    public void emitMutedRecipeHint(List<String> buffer, String recipeId) {
        String label = localizationManager.translate(I18n.RECIPE);
        String tooltip = localizationManager.translate(I18n.RECIPE_ONLY_IN_GAME);
        buffer.add(String.format(
                "<Muted tooltip=\"%s\">%s: `%s`</Muted>\n\n",
                escapeAttr(tooltip),
                escapeAttr(label),
                recipeId.replace("`", "\\`")));
    }

    private static String tmrvRecipeId(String handbookRecipeId) {
        if (handbookRecipeId == null || handbookRecipeId.isBlank() || handbookRecipeId.indexOf(':') <= 0) {
            return null;
        }
        return "toomanyrecipeviewers:/" + handbookRecipeId.replace(':', '/');
    }

    private static String escapeAttr(String value) {
        return value
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;");
    }
}
