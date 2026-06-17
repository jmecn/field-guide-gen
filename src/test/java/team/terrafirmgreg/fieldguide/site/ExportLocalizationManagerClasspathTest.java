package team.terrafirmgreg.fieldguide.site;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import team.terrafirmgreg.fieldguide.export.LangCatalog;
import team.terrafirmgreg.fieldguide.localization.I18n;
import team.terrafirmgreg.fieldguide.localization.Language;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ExportLocalizationManagerClasspathTest {

    @Test
    void bundledSiteLangProvidesKeybindLabels(@TempDir Path exportRoot) throws Exception {
        Files.createDirectories(exportRoot.resolve("lang"));
        Files.writeString(exportRoot.resolve("lang/en_us.json"), "{}");

        ExportLocalizationManager l10n = new ExportLocalizationManager(LangCatalog.load(exportRoot));
        l10n.switchLanguage(Language.EN_US);

        assertEquals("Shift", l10n.getKeybindings().get("key.sneak"));
        assertEquals("Shift", l10n.translate(I18n.KEY_SNEAK));
    }
}
