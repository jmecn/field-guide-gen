package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.List;

public final class TooltipNode implements InlineNode {

    private final String title;
    private final List<InlineNode> children;

    public TooltipNode(String title, List<InlineNode> children) {
        this.title = title;
        this.children = children;
    }

    public String getTitle() {
        return title;
    }

    public List<InlineNode> getChildren() {
        return children;
    }
}
