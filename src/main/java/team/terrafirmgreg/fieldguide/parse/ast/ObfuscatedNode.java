package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.List;

public final class ObfuscatedNode implements InlineNode {

    private final List<InlineNode> children;

    public ObfuscatedNode(List<InlineNode> children) {
        this.children = children;
    }

    public List<InlineNode> getChildren() {
        return children;
    }
}
