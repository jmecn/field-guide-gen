package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.List;

public final class UnderlineNode implements InlineNode {

    private final List<InlineNode> children;

    public UnderlineNode(List<InlineNode> children) {
        this.children = children;
    }

    public List<InlineNode> getChildren() {
        return children;
    }
}
