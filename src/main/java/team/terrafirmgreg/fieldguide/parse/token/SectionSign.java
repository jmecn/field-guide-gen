package team.terrafirmgreg.fieldguide.parse.token;

public final class SectionSign implements ITextToken {

    private final char code;

    public SectionSign(char code) {
        this.code = code;
    }

    public char getCode() {
        return code;
    }
}
