package team.terrafirmgreg.fieldguide.export;

import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.data.patchouli.page.PageMultiblockData;
import team.terrafirmgreg.fieldguide.render.TextureRenderer;
import team.terrafirmgreg.fieldguide.site.ExportLocalizationManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class MultipartBlockStateLayersTest {

    private static final Path GUIDE_EXPORT = Path.of(
            System.getProperty("user.home"),
            "HMCL/.minecraft/versions/tfg-0.12.9/export/tfg-0.12.9/guide-export");

    private static final String[][] LAVACADO_PATTERN = {
            {"     ", "  L  ", "     ", "     ", "     "},
            {"  L  ", " L1L ", "  L  ", "     ", "     "},
            {"  L  ", " L1L ", "  L  ", "     ", "     "},
            {"  L  ", " L3L ", " L2L ", "  L  ", "     "},
            {"     ", "     ", "  0  ", "     ", "     "},
            {"     ", "     ", "  1  ", "     ", "     "},
    };

    private static final Map<String, String> LAVACADO_MAPPING = Map.of(
            "0", "tfg:fruit_trees/lavacado_branch[down=true,up=true]",
            "1", "tfg:fruit_trees/lavacado_branch[down=true,up=true]",
            "2", "tfg:fruit_trees/lavacado_branch[down=true,west=true]",
            "3", "tfg:fruit_trees/lavacado_branch[east=true,up=true]",
            "L", "tfg:fruit_trees/lavacado_leaves[lifecycle=dormant]");

    private static final Map<String, String> MAGMANGO_MAPPING = Map.of(
            "0", "tfg:fruit_trees/magmango_branch[down=true,up=true]",
            "1", "tfg:fruit_trees/magmango_branch[down=true,up=true]",
            "2", "tfg:fruit_trees/magmango_branch[down=true,west=true]",
            "3", "tfg:fruit_trees/magmango_branch[east=true,up=true]",
            "L", "tfg:fruit_trees/magmango_leaves[lifecycle=dormant]");

    @Test
    void lavacadoBranchRendersAllMultipartLayers() {
        assumeTrue(Files.isDirectory(GUIDE_EXPORT), "guide-export not available");

        ExportModelLoader loader = new ExportModelLoader(GUIDE_EXPORT, TagMemberIndex.load(GUIDE_EXPORT));
        List<BlockStateLayer> vertical = loader.resolveBlockStateLayers(
                "tfg:fruit_trees/lavacado_branch[down=true,up=true]");
        assertEquals(3, vertical.size(), "core + down + up");
        assertTrue(vertical.stream().anyMatch(layer -> layer.model().getInherits().stream()
                .anyMatch(id -> id.contains("lavacado_branch_core"))));
        assertTrue(vertical.stream().anyMatch(layer -> layer.model().getInherits().stream()
                .anyMatch(id -> id.contains("lavacado_branch_up"))));
        assertTrue(vertical.stream().anyMatch(layer -> layer.model().getInherits().stream()
                .anyMatch(id -> id.contains("lavacado_branch_down"))));

        List<BlockStateLayer> corner = loader.resolveBlockStateLayers(
                "tfg:fruit_trees/lavacado_branch[down=true,west=true]");
        assertEquals(3, corner.size(), "core + down + west side");
        assertTrue(corner.stream().anyMatch(layer -> layer.rotY() == 0));
    }

    @Test
    void exportBeneathWildFruitTreeGlbs() throws Exception {
        assumeTrue(Files.isDirectory(GUIDE_EXPORT), "guide-export not available");

        Path assetOutput = Path.of("../patchouli-web/public").toAbsolutePath().normalize();
        assumeTrue(Files.isDirectory(assetOutput), "patchouli-web/public not available");

        ExportBundle bundle = ExportBundle.open(GUIDE_EXPORT);
        ExportModelLoader models = bundle.getAssets().getModels();
        models.setOutputDir(assetOutput);
        BlockstateRefResolver blockstates = new BlockstateRefResolver(bundle.getAssets(), bundle.getTagMembers());
        MultiblockRenderResolver multiblocks = new MultiblockRenderResolver(bundle.getMultiblocks(), blockstates);
        TextureRenderer textures = new TextureRenderer(
                models, new ExportLocalizationManager(bundle.getLangs()), bundle.getIcons(), multiblocks);

        PageMultiblockData lavacado = new PageMultiblockData();
        lavacado.setPattern(LAVACADO_PATTERN);
        lavacado.setMapping(blockstates.resolveMapping(LAVACADO_MAPPING));
        String lavacadoGlb = textures.generateMultiblockGLB(lavacado);
        assertEquals("assets/generated/block_cd035c57.glb", lavacadoGlb);
        assertTrue(Files.size(assetOutput.resolve(lavacadoGlb)) > 40_000);

        PageMultiblockData magmango = new PageMultiblockData();
        magmango.setPattern(LAVACADO_PATTERN);
        magmango.setMapping(blockstates.resolveMapping(MAGMANGO_MAPPING));
        String magmangoGlb = textures.generateMultiblockGLB(magmango);
        assertEquals("assets/generated/block_44e7fdd.glb", magmangoGlb);
        assertTrue(Files.size(assetOutput.resolve(magmangoGlb)) > 40_000);
    }
}
