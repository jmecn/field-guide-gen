package team.terrafirmgreg.fieldguide.parse.ast;

public final class TextNode implements InlineNode {

    private final String value;

    public TextNode(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
