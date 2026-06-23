package team.terrafirmgreg.fieldguide.parse.ast;

public final class LineBreakNode implements BlockNode {

    private final int count;

    public LineBreakNode(int count) {
        if (count != 1 && count != 2) {
            throw new IllegalArgumentException("line break count must be 1 or 2: " + count);
        }
        this.count = count;
    }

    public int getCount() {
        return count;
    }
}
