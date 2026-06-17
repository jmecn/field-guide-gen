package team.terrafirmgreg.fieldguide.gson;

import com.google.gson.*;
import team.terrafirmgreg.fieldguide.data.patchouli.BookPage;
import team.terrafirmgreg.fieldguide.data.patchouli.page.*;
import team.terrafirmgreg.fieldguide.data.tfc.page.*;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class LexiconPageAdapter implements JsonDeserializer<BookPage> {

	public final Map<String, Class<? extends BookPage>> pageTypes;

	public final Gson gson;

	private static final Map<String, String> RECIPE_TYPES_BY_PAGE = Map.ofEntries(
			Map.entry("patchouli:crafting", "crafting"),
			Map.entry("patchouli:smelting", "smelting"),
			Map.entry("patchouli:blasting", "blasting"),
			Map.entry("patchouli:smoking", "smoking"),
			Map.entry("patchouli:campfire", "campfire_cooking"),
			Map.entry("patchouli:smithing", "smithing"),
			Map.entry("patchouli:stonecutting", "stonecutting"),
			Map.entry("tfc:instant_barrel_recipe", "tfc:barrel"),
			Map.entry("tfc:sealed_barrel_recipe", "tfc:barrel"),
			Map.entry("tfc:heat_recipe", "tfc:heating"),
			Map.entry("tfc:quern_recipe", "tfc:quern"),
			Map.entry("tfc:loom_recipe", "tfc:loom"),
			Map.entry("tfc:anvil_recipe", "tfc:anvil"),
			Map.entry("tfc:welding_recipe", "tfc:welding"),
			Map.entry("tfc:drying_recipe", "tfc:drying"),
			Map.entry("tfc:glassworking_recipe", "tfc:glassworking"),
			Map.entry("tfc:rock_knapping_recipe", "tfc:rock_knapping"),
			Map.entry("tfc:knapping_recipe", "tfc:knapping"));

	public LexiconPageAdapter() {
		gson = new GsonBuilder()
				.create();

		this.pageTypes = new HashMap<>();
		pageTypes.put("patchouli:text", PageText.class);
		pageTypes.put("patchouli:image", PageImage.class);
		pageTypes.put("patchouli:spotlight", PageSpotlight.class);
		pageTypes.put("patchouli:empty", PageEmpty.class);
		pageTypes.put("patchouli:entity", PageEntity.class);
		pageTypes.put("patchouli:multiblock", PageMultiblock.class);
		pageTypes.put("patchouli:link", PageLink.class);
		pageTypes.put("patchouli:relations", PageRelations.class);
		pageTypes.put("patchouli:quest", PageQuest.class);

		pageTypes.put("tfc:multimultiblock", PageMultiMultiblock.class);
		pageTypes.put("tfc:table", PageTable.class);
		pageTypes.put("tfc:table_small", PageTable.class);
		pageTypes.put("tfc:sns/better_anvil_recipe", PageBetterAnvil.class);
	}

	@Override
	public BookPage deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
		
		if (json instanceof JsonPrimitive prim && prim.isString()) {
			PageText out = new PageText();
			out.setText(prim.getAsString());
			return out;
		}

		JsonObject obj = json.getAsJsonObject();
		String type = obj.get("type").getAsString();
		boolean flag = false;
		if (type.indexOf(':') < 0) {
			type = "patchouli:" + type;
			flag = true;
		}

		String recipeType = RECIPE_TYPES_BY_PAGE.get(type);
		BookPage page;
		if (recipeType != null) {
			IPageDoubleRecipe recipePage = gson.fromJson(json, IPageDoubleRecipe.class);
			recipePage.setRecipeType(recipeType);
			page = recipePage;
		} else {
			Class<? extends BookPage> clazz = pageTypes.get(type);
			if (clazz == null) {
				clazz = PageTemplate.class;
			}
			page = gson.fromJson(json, clazz);
		}

		if (flag) {
			page.setType(type);
		}

		page.setJsonObject(obj);
		return page;
	}

}
