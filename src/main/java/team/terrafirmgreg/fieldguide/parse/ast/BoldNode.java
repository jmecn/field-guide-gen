package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.List;

public final class BoldNode implements InlineNode {

    private final List<InlineNode> children;

    public BoldNode(List<InlineNode> children) {
        this.children = children;
    }

    public List<InlineNode> getChildren() {
        return children;
    }
}
