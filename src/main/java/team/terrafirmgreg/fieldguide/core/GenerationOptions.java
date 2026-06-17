package team.terrafirmgreg.fieldguide.core;

import java.nio.file.Path;
import java.util.List;

public record GenerationOptions(
        Path exportDir,
        Path outputDir,
        List<String> localeCodes,
        Path emiDirOverride) {

    public GenerationOptions {
        exportDir = exportDir.toAbsolutePath().normalize();
        outputDir = outputDir.toAbsolutePath().normalize();
        localeCodes = localeCodes == null ? List.of() : List.copyOf(localeCodes);
    }
}
