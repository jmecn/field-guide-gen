package team.terrafirmgreg.fieldguide.mdx.emit;

import team.terrafirmgreg.fieldguide.mdx.MdxLinkContext;
import team.terrafirmgreg.fieldguide.parse.ast.BlockNode;
import team.terrafirmgreg.fieldguide.parse.ast.BoldNode;
import team.terrafirmgreg.fieldguide.parse.ast.ColorNode;
import team.terrafirmgreg.fieldguide.parse.ast.CommandNode;
import team.terrafirmgreg.fieldguide.parse.ast.InlineNode;
import team.terrafirmgreg.fieldguide.parse.ast.ItalicNode;
import team.terrafirmgreg.fieldguide.parse.ast.KeyBindNode;
import team.terrafirmgreg.fieldguide.parse.ast.LineBreakNode;
import team.terrafirmgreg.fieldguide.parse.ast.LinkNode;
import team.terrafirmgreg.fieldguide.parse.ast.ListItemNode;
import team.terrafirmgreg.fieldguide.parse.ast.ObfuscatedNode;
import team.terrafirmgreg.fieldguide.parse.ast.ParagraphNode;
import team.terrafirmgreg.fieldguide.parse.ast.PatchouliDocument;
import team.terrafirmgreg.fieldguide.parse.ast.PlayerNameNode;
import team.terrafirmgreg.fieldguide.parse.ast.StrikeNode;
import team.terrafirmgreg.fieldguide.parse.ast.TextNode;
import team.terrafirmgreg.fieldguide.parse.ast.TooltipNode;
import team.terrafirmgreg.fieldguide.parse.ast.UnderlineNode;
import team.terrafirmgreg.fieldguide.parse.ast.UnknownCommandNode;
import team.terrafirmgreg.fieldguide.render.ListHelper;

import java.util.List;

/**
 * AST → Fumadocs-safe MDX (Markdown paragraphs/lists + inline JSX).
 */
public final class MdxTextEmitter {

    private final StringBuilder buffer = new StringBuilder();
    private final MdxLinkContext linkContext;
    private String root = "p";

    private MdxTextEmitter(MdxLinkContext linkContext) {
        this.linkContext = linkContext != null
                ? linkContext
                : new MdxLinkContext("en_us", MdxLinkContext.DEFAULT_SITE_BASE);
    }

    public static String emit(PatchouliDocument document, MdxLinkContext linkContext) {
        if (document == null || document.getBlocks().isEmpty()) {
            return "";
        }
        MdxTextEmitter emitter = new MdxTextEmitter(linkContext);
        emitter.emitBlocks(document.getBlocks());
        emitter.transitionRoot("");
        return emitter.buffer.toString();
    }

    private void emitBlocks(List<BlockNode> blocks) {
        BlockNode previous = null;
        for (BlockNode block : blocks) {
            if (block instanceof ParagraphNode paragraph) {
                emitParagraph(paragraph, previous);
            } else if (block instanceof ListItemNode listItem) {
                emitListItem(listItem);
            } else if (block instanceof LineBreakNode lineBreak) {
                emitLineBreak(lineBreak.getCount());
            }
            previous = block;
        }
    }

    private void emitParagraph(ParagraphNode paragraph, BlockNode previous) {
        if (paragraph.getInlines().isEmpty()) {
            return;
        }
        if (previous instanceof ListItemNode) {
            transitionRoot("p");
        }
        emitInlines(paragraph.getInlines(), false);
        root = "p";
    }

    private void emitListItem(ListItemNode listItem) {
        String listRoot = listRootKey(listItem.getLevel());
        if (listItem.isOrdered()) {
            transitionRoot("ol");
        } else {
            transitionRoot(listRoot);
        }
        emitInlines(listItem.getInlines(), false);
        if (listItem.isOrdered()) {
            root = "ol";
        } else {
            root = listRoot;
        }
    }

    private void emitLineBreak(int count) {
        if (inListRoot()) {
            buffer.append("\n".repeat(count));
            return;
        }
        for (int i = 0; i < count; i++) {
            transitionRoot("p");
        }
    }

    private void emitInlines(List<InlineNode> inlines, boolean insideColor) {
        int index = 0;
        while (index < inlines.size()) {
            InlineNode inline = inlines.get(index);
            if (isEmptyStyled(inline)) {
                index++;
                continue;
            }
            if (!insideColor && inline instanceof BoldNode) {
                index = emitCoalescedStyleRun(inlines, index, BoldNode.class, "**", "**", false);
            } else if (!insideColor && inline instanceof ItalicNode) {
                index = emitCoalescedStyleRun(inlines, index, ItalicNode.class, "*", "*", false);
            } else if (!insideColor && inline instanceof StrikeNode) {
                index = emitCoalescedStyleRun(inlines, index, StrikeNode.class, "~~", "~~", false);
            } else {
                emitInline(inline, insideColor);
                index++;
            }
        }
    }

    /**
     * Patchouli often repeats openers after {@code $()} resets, e.g.
     * {@code $(bold)$(#f)A$()$(bold)$(#7)B$()} → sibling {@link BoldNode}s.
     * Emit one markdown delimiter pair for the whole run.
     */
    private int emitCoalescedStyleRun(
            List<InlineNode> inlines,
            int start,
            Class<? extends InlineNode> nodeType,
            String open,
            String close,
            boolean insideColor) {
        int index = start;
        int contentStart = buffer.length();
        buffer.append(open);
        while (index < inlines.size() && nodeType.isInstance(inlines.get(index))) {
            InlineNode styled = inlines.get(index);
            if (!isEmptyStyled(styled)) {
                emitStyledChildren(styled, insideColor);
            }
            index++;
        }
        if (buffer.length() == contentStart + open.length()) {
            buffer.setLength(contentStart);
        } else {
            buffer.append(close);
        }
        return index;
    }

    private void emitStyledChildren(InlineNode styled, boolean insideColor) {
        if (styled instanceof BoldNode bold) {
            emitInlines(bold.getChildren(), insideColor);
        } else if (styled instanceof ItalicNode italic) {
            emitInlines(italic.getChildren(), insideColor);
        } else if (styled instanceof StrikeNode strike) {
            emitInlines(strike.getChildren(), insideColor);
        } else {
            throw new IllegalArgumentException("unsupported styled node: " + styled.getClass());
        }
    }

    private void emitInline(InlineNode inline, boolean insideColor) {
        if (inline instanceof TextNode text) {
            buffer.append(text.getValue());
            return;
        }
        if (inline instanceof BoldNode bold) {
            if (insideColor) {
                buffer.append("<strong>");
                emitInlines(bold.getChildren(), true);
                buffer.append("</strong>");
            } else {
                buffer.append("**");
                emitInlines(bold.getChildren(), false);
                buffer.append("**");
            }
            return;
        }
        if (inline instanceof ItalicNode italic) {
            buffer.append("*");
            emitInlines(italic.getChildren(), insideColor);
            buffer.append("*");
            return;
        }
        if (inline instanceof UnderlineNode underline) {
            buffer.append("<u>");
            emitInlines(underline.getChildren(), insideColor);
            buffer.append("</u>");
            return;
        }
        if (inline instanceof StrikeNode strike) {
            buffer.append("~~");
            emitInlines(strike.getChildren(), insideColor);
            buffer.append("~~");
            return;
        }
        if (inline instanceof ObfuscatedNode obfuscated) {
            buffer.append("$(obf)");
            emitInlines(obfuscated.getChildren(), insideColor);
            return;
        }
        if (inline instanceof ColorNode color) {
            if (color.getHex() != null) {
                buffer.append("<Color hex=\"").append(color.getHex()).append("\">");
            } else {
                buffer.append("<Color variant=\"").append(color.getVariant()).append("\">");
            }
            emitInlines(color.getChildren(), true);
            buffer.append("</Color>");
            return;
        }
        if (inline instanceof LinkNode link) {
            buffer.append("[");
            emitInlines(link.getChildren(), insideColor);
            if (link.isExternal()) {
                buffer.append(" ↪](").append(link.getHref()).append(")");
            } else {
                buffer.append("](").append(linkContext.entryHref(link.getHref())).append(")");
            }
            return;
        }
        if (inline instanceof TooltipNode tooltip) {
            buffer.append("<Tooltip title=\"").append(escapeAttr(tooltip.getTitle())).append("\">");
            emitInlines(tooltip.getChildren(), insideColor);
            buffer.append("</Tooltip>");
            return;
        }
        if (inline instanceof CommandNode command) {
            String cmd = command.getCommand();
            buffer.append('`').append(cmd.replace("`", "\\`")).append('`');
            return;
        }
        if (inline instanceof KeyBindNode keyBind) {
            buffer.append("<KeyBind id=\"").append(escapeAttr(keyBind.getId())).append("\" />");
            return;
        }
        if (inline instanceof PlayerNameNode) {
            buffer.append("Player");
            return;
        }
        if (inline instanceof UnknownCommandNode unknown) {
            buffer.append(unknown.getSource());
            return;
        }
        throw new IllegalArgumentException("unsupported inline node: " + inline.getClass());
    }

    private boolean inListRoot() {
        return root.startsWith("li") || "ol".equals(root);
    }

    private void transitionRoot(String newRoot) {
        if (root.equals(newRoot)) {
            if ("p".equals(root)) {
                buffer.append("\n\n");
            } else if ("ol".equals(root)) {
                buffer.append("\n1. ");
            } else if (root.startsWith("li")) {
                buffer.append("\n").append(markdownListPrefix(listLevelFromRoot(root)));
            }
            return;
        }

        String out = transitionMarkdown(root, newRoot);
        if (!out.isEmpty()) {
            buffer.append(out);
        }
        root = newRoot;
    }

    private static String transitionMarkdown(String from, String to) {
        if ("p".equals(from)) {
            if ("".equals(to)) {
                return "";
            }
            if ("p".equals(to)) {
                return "\n\n";
            }
            if ("ol".equals(to)) {
                return "\n\n1. ";
            }
            if (ListHelper.isListFormat(to)) {
                return "\n\n" + markdownListPrefix(ListHelper.extractListLevel(to));
            }
        }

        if ("ol".equals(from)) {
            if ("".equals(to)) {
                return "\n";
            }
            if ("p".equals(to)) {
                return "\n\n";
            }
            if ("ol".equals(to)) {
                return "\n1. ";
            }
        }

        if (from.startsWith("li")) {
            if ("".equals(to)) {
                return "\n";
            }
            if ("p".equals(to)) {
                return "\n\n";
            }
            if (ListHelper.isListFormat(to)) {
                return "\n" + markdownListPrefix(ListHelper.extractListLevel(to));
            }
            if ("ol".equals(to)) {
                return "\n\n1. ";
            }
        }

        return "";
    }

    private static String listRootKey(int level) {
        return level == 1 ? "li" : "li" + level;
    }

    private static int listLevelFromRoot(String rootName) {
        if ("li".equals(rootName)) {
            return 1;
        }
        if (rootName.startsWith("li") && rootName.length() > 2) {
            return Character.digit(rootName.charAt(2), 10);
        }
        return 1;
    }

    private static String markdownListPrefix(int level) {
        return "  ".repeat(Math.max(0, level - 1)) + "- ";
    }

    private static boolean isEmptyStyled(InlineNode inline) {
        if (inline instanceof BoldNode bold) {
            return bold.getChildren().isEmpty();
        }
        if (inline instanceof ItalicNode italic) {
            return italic.getChildren().isEmpty();
        }
        if (inline instanceof StrikeNode strike) {
            return strike.getChildren().isEmpty();
        }
        if (inline instanceof UnderlineNode underline) {
            return underline.getChildren().isEmpty();
        }
        if (inline instanceof ObfuscatedNode obfuscated) {
            return obfuscated.getChildren().isEmpty();
        }
        return false;
    }

    private static String escapeAttr(String value) {
        return value
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;");
    }
}
