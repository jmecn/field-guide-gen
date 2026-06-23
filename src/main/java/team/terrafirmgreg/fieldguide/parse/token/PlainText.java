package team.terrafirmgreg.fieldguide.parse.token;

public final class PlainText implements ITextToken {

    private final String value;

    public PlainText(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
