package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.ArrayList;
import java.util.List;

public final class ListItemNode implements BlockNode {

    private final int level;
    private final boolean ordered;
    private final List<InlineNode> inlines;

    public ListItemNode(int level, boolean ordered, List<InlineNode> inlines) {
        if (level < 1 || level > 9) {
            throw new IllegalArgumentException("list level must be 1..9: " + level);
        }
        this.level = level;
        this.ordered = ordered;
        this.inlines = List.copyOf(inlines);
    }

    public int getLevel() {
        return level;
    }

    public boolean isOrdered() {
        return ordered;
    }

    public List<InlineNode> getInlines() {
        return inlines;
    }

    public static ListItemNode copyOf(int level, boolean ordered, List<InlineNode> inlines) {
        return new ListItemNode(level, ordered, new ArrayList<>(inlines));
    }
}
