package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.List;

public final class ColorNode implements InlineNode {

    private final String hex;
    private final String variant;
    private final List<InlineNode> children;

    private ColorNode(String hex, String variant, List<InlineNode> children) {
        this.hex = hex;
        this.variant = variant;
        this.children = children;
    }

    public static ColorNode hex(String hex, List<InlineNode> children) {
        return new ColorNode(hex, null, children);
    }

    public static ColorNode variant(String variant, List<InlineNode> children) {
        return new ColorNode(null, variant, children);
    }

    public String getHex() {
        return hex;
    }

    public String getVariant() {
        return variant;
    }

    public List<InlineNode> getChildren() {
        return children;
    }
}
