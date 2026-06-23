package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.ArrayList;
import java.util.List;

public final class ParagraphNode implements BlockNode {

    private final List<InlineNode> inlines;

    public ParagraphNode(List<InlineNode> inlines) {
        this.inlines = List.copyOf(inlines);
    }

    public List<InlineNode> getInlines() {
        return inlines;
    }

    public static ParagraphNode copyOf(List<InlineNode> inlines) {
        return new ParagraphNode(new ArrayList<>(inlines));
    }
}
