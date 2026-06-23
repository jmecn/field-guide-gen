package team.terrafirmgreg.fieldguide.parse.token;

public final class FormatCommand implements ITextToken {

    private final String body;

    public FormatCommand(String body) {
        this.body = body;
    }

    public String getBody() {
        return body;
    }
}
