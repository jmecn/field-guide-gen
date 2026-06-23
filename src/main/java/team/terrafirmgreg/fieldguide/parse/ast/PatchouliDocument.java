package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PatchouliDocument {

    private final List<BlockNode> blocks;

    public PatchouliDocument(List<BlockNode> blocks) {
        this.blocks = Collections.unmodifiableList(new ArrayList<>(blocks));
    }

    public List<BlockNode> getBlocks() {
        return blocks;
    }
}
