package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.List;

public final class LinkNode implements InlineNode {

    private final String href;
    private final boolean external;
    private final List<InlineNode> children;

    public LinkNode(String href, boolean external, List<InlineNode> children) {
        this.href = href;
        this.external = external;
        this.children = children;
    }

    public String getHref() {
        return href;
    }

    public boolean isExternal() {
        return external;
    }

    public List<InlineNode> getChildren() {
        return children;
    }
}
