package team.terrafirmgreg.fieldguide.parse.ast;

public final class KeyBindNode implements InlineNode {

    private final String id;

    public KeyBindNode(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
