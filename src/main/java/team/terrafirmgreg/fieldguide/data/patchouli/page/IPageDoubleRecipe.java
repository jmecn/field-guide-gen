package team.terrafirmgreg.fieldguide.data.patchouli.page;

import lombok.Data;

import java.util.List;

@Data
public class IPageDoubleRecipe extends IPageWithText {
    private String recipeType;

    private String recipe;
    private String recipe2;
    private String title;
    private List<String> recipes;
}