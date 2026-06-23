package team.terrafirmgreg.fieldguide.parse.ast;

import java.util.List;

public final class PatchouliAstPrinter {

    private PatchouliAstPrinter() {}

    public static String format(PatchouliDocument document) {
        StringBuilder out = new StringBuilder();
        out.append("Document");
        List<BlockNode> blocks = document.getBlocks();
        if (blocks.isEmpty()) {
            return out.toString();
        }
        out.append('\n');
        for (int i = 0; i < blocks.size(); i++) {
            printBlock(blocks.get(i), "  ", i == blocks.size() - 1, out);
        }
        return out.toString().stripTrailing();
    }

    private static void printBlock(BlockNode block, String indent, boolean last, StringBuilder out) {
        String branch = last ? "└─ " : "├─ ";
        if (block instanceof ParagraphNode) {
            out.append(indent).append(branch).append("Paragraph\n");
            printInlines(((ParagraphNode) block).getInlines(), indent + (last ? "   " : "│  "), out);
        } else if (block instanceof ListItemNode listItem) {
            out.append(indent).append(branch).append("ListItem(level=").append(listItem.getLevel())
                    .append(", ordered=").append(listItem.isOrdered()).append(")\n");
            printInlines(listItem.getInlines(), indent + (last ? "   " : "│  "), out);
        } else if (block instanceof LineBreakNode) {
            out.append(indent).append(branch).append("LineBreak(count=")
                    .append(((LineBreakNode) block).getCount()).append(")\n");
        }
    }

    private static void printInlines(List<InlineNode> inlines, String indent, StringBuilder out) {
        for (int i = 0; i < inlines.size(); i++) {
            printInline(inlines.get(i), indent, i == inlines.size() - 1, out);
        }
    }

    private static void printInline(InlineNode inline, String indent, boolean last, StringBuilder out) {
        String branch = last ? "└─ " : "├─ ";
        String childIndent = indent + (last ? "   " : "│  ");
        if (inline instanceof TextNode) {
            out.append(indent).append(branch).append("Text(")
                    .append(quote(((TextNode) inline).getValue())).append(")\n");
        } else if (inline instanceof BoldNode) {
            out.append(indent).append(branch).append("Bold\n");
            printInlines(((BoldNode) inline).getChildren(), childIndent, out);
        } else if (inline instanceof ItalicNode) {
            out.append(indent).append(branch).append("Italic\n");
            printInlines(((ItalicNode) inline).getChildren(), childIndent, out);
        } else if (inline instanceof UnderlineNode) {
            out.append(indent).append(branch).append("Underline\n");
            printInlines(((UnderlineNode) inline).getChildren(), childIndent, out);
        } else if (inline instanceof StrikeNode) {
            out.append(indent).append(branch).append("Strike\n");
            printInlines(((StrikeNode) inline).getChildren(), childIndent, out);
        } else if (inline instanceof ObfuscatedNode) {
            out.append(indent).append(branch).append("Obfuscated\n");
            printInlines(((ObfuscatedNode) inline).getChildren(), childIndent, out);
        } else if (inline instanceof ColorNode color) {
            out.append(indent).append(branch).append("Color(");
            if (color.getHex() != null) {
                out.append("hex=").append(quote(color.getHex()));
            } else {
                out.append("variant=").append(quote(color.getVariant()));
            }
            out.append(")\n");
            printInlines(color.getChildren(), childIndent, out);
        } else if (inline instanceof LinkNode link) {
            out.append(indent).append(branch).append("Link(href=")
                    .append(quote(link.getHref())).append(", external=").append(link.isExternal()).append(")\n");
            printInlines(link.getChildren(), childIndent, out);
        } else if (inline instanceof TooltipNode tooltip) {
            out.append(indent).append(branch).append("Tooltip(title=")
                    .append(quote(tooltip.getTitle())).append(")\n");
            printInlines(tooltip.getChildren(), childIndent, out);
        } else if (inline instanceof CommandNode) {
            out.append(indent).append(branch).append("Command(")
                    .append(quote(((CommandNode) inline).getCommand())).append(")\n");
        } else if (inline instanceof KeyBindNode) {
            out.append(indent).append(branch).append("KeyBind(id=")
                    .append(quote(((KeyBindNode) inline).getId())).append(")\n");
        } else if (inline instanceof PlayerNameNode) {
            out.append(indent).append(branch).append("PlayerName\n");
        } else if (inline instanceof UnknownCommandNode) {
            out.append(indent).append(branch).append("UnknownCommand(")
                    .append(quote(((UnknownCommandNode) inline).getSource())).append(")\n");
        }
    }

    private static String quote(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
