package team.terrafirmgreg.fieldguide.parse.ast;

public final class CommandNode implements InlineNode {

    private final String command;

    public CommandNode(String command) {
        this.command = command;
    }

    public String getCommand() {
        return command;
    }
}
