package team.terrafirmgreg.fieldguide.parse.ast;

public final class UnknownCommandNode implements InlineNode {

    private final String source;

    public UnknownCommandNode(String source) {
        this.source = source;
    }

    public String getSource() {
        return source;
    }
}
