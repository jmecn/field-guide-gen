package team.terrafirmgreg.fieldguide.parse;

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
import team.terrafirmgreg.fieldguide.parse.token.FormatCommand;
import team.terrafirmgreg.fieldguide.parse.token.ITextToken;
import team.terrafirmgreg.fieldguide.parse.token.PlainText;
import team.terrafirmgreg.fieldguide.parse.token.SectionSign;
import team.terrafirmgreg.fieldguide.render.ListHelper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Patchouli body-text compiler: macro expand → tokenize → AST (docs §0).
 */
public final class PatchouliTextParser {

    private static final int BLOCK_NONE = 0;
    private static final int BLOCK_PARAGRAPH = 1;
    private static final int BLOCK_LIST_ITEM = 2;

    /** Patchouli {@code Book.DEFAULT_MACROS}. */
    private static final Map<String, String> DEFAULT_MACROS = Map.of(
            "$(list", "$(li",
            "/$", "$()",
            "<br>", "$(br)",
            "$(item)", "$(#b0b)",
            "$(thing)", "$(#490)"
    );

    private static final Pattern FORMATTING = Pattern.compile("(\\$\\(([^)]*)\\))|§(.)");

    private static final Map<String, String> VANILLA_COLORS = Map.ofEntries(
            Map.entry("0", "#000000"),
            Map.entry("1", "#0000AA"),
            Map.entry("2", "#00AA00"),
            Map.entry("3", "#00AAAA"),
            Map.entry("4", "#AA0000"),
            Map.entry("5", "#AA00AA"),
            Map.entry("6", "#FFAA00"),
            Map.entry("7", "#AAAAAA"),
            Map.entry("8", "#555555"),
            Map.entry("9", "#5555FF"),
            Map.entry("a", "#55FF55"),
            Map.entry("b", "#55FFFF"),
            Map.entry("c", "#FF5555"),
            Map.entry("d", "#FF55FF"),
            Map.entry("e", "#FFFF55"),
            Map.entry("f", "#FFFFFF")
    );

    private final Map<String, String> macros;

    /** Active only during {@link #buildAst}; cleared before return. */
    private List<BlockNode> blocks;
    private Deque<List<InlineNode>> styleStack;
    private int blockKind = BLOCK_NONE;
    private int blockListLevel = 1;
    private boolean blockOrdered;
    private final List<InlineNode> blockInlines = new ArrayList<>();
    private String root = "p";
    private boolean orderedList;
    private List<ITextToken> tokens;
    private int tokenIndex;

    public PatchouliTextParser() {
        this(null);
    }

    public PatchouliTextParser(Map<String, String> bookMacros) {
        this.macros = mergeMacros(bookMacros);
    }

    public String expandMacros(String raw) {
        if (raw == null) {
            return "";
        }
        String actualText = raw;
        for (int i = 0; i < 10; i++) {
            String newText = actualText;
            for (Map.Entry<String, String> entry : macros.entrySet()) {
                newText = newText.replace(entry.getKey(), entry.getValue());
            }
            if (newText.equals(actualText)) {
                break;
            }
            actualText = newText;
        }
        return actualText;
    }

    public List<ITextToken> tokenize(String expanded) {
        if (expanded == null || expanded.isEmpty()) {
            return List.of();
        }
        List<ITextToken> out = new ArrayList<>();
        int cursor = 0;
        Matcher matcher = FORMATTING.matcher(expanded);
        while (matcher.find()) {
            if (matcher.start() > cursor) {
                out.add(new PlainText(expanded.substring(cursor, matcher.start())));
            }
            String commandBody = matcher.group(2);
            if (commandBody != null) {
                out.add(new FormatCommand(commandBody));
            } else {
                out.add(new SectionSign(matcher.group(3).charAt(0)));
            }
            cursor = matcher.end();
        }
        if (cursor < expanded.length()) {
            out.add(new PlainText(expanded.substring(cursor)));
        }
        return out;
    }

    public PatchouliDocument parse(String raw) {
        return buildAst(tokenize(expandMacros(raw)));
    }

    /** Parse text that has already been macro-expanded (and optionally preprocessed). */
    public PatchouliDocument parseExpanded(String expanded) {
        return buildAst(tokenize(expanded));
    }

    private static Map<String, String> mergeMacros(Map<String, String> bookMacros) {
        Map<String, String> merged = new LinkedHashMap<>(DEFAULT_MACROS);
        if (bookMacros != null) {
            merged.putAll(bookMacros);
        }
        return merged;
    }

    private PatchouliDocument buildAst(List<ITextToken> tokenList) {
        blocks = new ArrayList<>();
        styleStack = new ArrayDeque<>();
        clearBlock();
        root = "p";
        orderedList = false;
        tokens = tokenList;
        tokenIndex = 0;
        try {
            while (tokenIndex < tokens.size()) {
                processToken(tokens.get(tokenIndex++));
            }
            resetFormatting();
            flushBlock(false);
            return new PatchouliDocument(freezeBlocks(blocks));
        } finally {
            blocks = null;
            styleStack = null;
            tokens = null;
        }
    }

    private void clearBlock() {
        blockKind = BLOCK_NONE;
        blockListLevel = 1;
        blockOrdered = false;
        blockInlines.clear();
    }

    private void beginParagraph() {
        blockKind = BLOCK_PARAGRAPH;
    }

    private void beginListItem(int level) {
        blockKind = BLOCK_LIST_ITEM;
        blockListLevel = level;
        blockOrdered = orderedList;
    }

    private boolean blockIsEmpty() {
        return blockKind == BLOCK_NONE;
    }

    private BlockNode blockToNode() {
        if (blockKind == BLOCK_PARAGRAPH) {
            return ParagraphNode.copyOf(blockInlines);
        }
        if (blockKind == BLOCK_LIST_ITEM) {
            return ListItemNode.copyOf(blockListLevel, blockOrdered, blockInlines);
        }
        throw new IllegalStateException("empty block");
    }

    private void processToken(ITextToken token) {
        if (token instanceof PlainText) {
            appendText(((PlainText) token).getValue());
        } else if (token instanceof SectionSign) {
            applySectionSign(((SectionSign) token).getCode());
        } else if (token instanceof FormatCommand) {
            dispatchBody(((FormatCommand) token).getBody());
        }
    }

    private void dispatchBody(String body) {
        if (body.isEmpty() || body.equals("reset") || body.equals("clear")) {
            resetFormatting();
        } else if (body.equals("bold") || body.equals("l")) {
            openBold();
        } else if (body.equals("italic") || body.equals("italics") || body.equals("o")) {
            openItalic();
        } else if (body.equals("underline") || body.equals("n")) {
            openUnderline();
        } else if (body.equals("strike") || body.equals("m")) {
            openStrike();
        } else if (body.equals("k") || body.equals("obf")) {
            openObfuscated();
        } else if (body.equals("nocolor")) {
            closeColor();
        } else if (body.equals("br")) {
            lineBreak(1);
        } else if (body.equals("br2") || body.equals("2br") || body.equals("p")) {
            lineBreak(2);
        } else if (body.equals("ol")) {
            transitionRoot("ol");
            orderedList = true;
        } else if (ListHelper.isListFormat(body)) {
            resetFormatting();
            startListItem(ListHelper.extractListLevel(body));
        } else if (body.startsWith("l:http")) {
            openLink(body.substring(2), true);
        } else if (body.startsWith("l:")) {
            openLink(body.substring(2), false);
        } else if (body.equals("/l")) {
            closeLink();
        } else if (body.startsWith("t:") || body.startsWith("tooltip:")) {
            openTooltip(body.substring(body.indexOf(':') + 1));
        } else if (body.equals("/t")) {
            closeTooltip();
        } else if (body.startsWith("c:") || body.startsWith("command:")) {
            appendCommand(body.substring(body.indexOf(':') + 1));
        } else if (body.equals("/c")) {
            // Patchouli popStyle; command is emitted as a single inline leaf.
        } else if (body.equals("playername")) {
            currentInlines().add(new PlayerNameNode());
        } else if (body.startsWith("#")) {
            openColor(normalizeHexColor(body), null);
        } else if (body.equals("d")) {
            String variant = resolveDColorVariant();
            if (variant != null) {
                openColor(null, variant);
            } else {
                openColor("#FF55FF", null);
            }
        } else if (VANILLA_COLORS.containsKey(body)) {
            openColor(VANILLA_COLORS.get(body), null);
        } else if (body.equals("item")) {
            openColor(null, "item");
        } else if (body.equals("thing")) {
            openColor(null, "thing");
        } else if (body.startsWith("k:")) {
            appendKeybind(body.substring(2));
        } else {
            currentInlines().add(new UnknownCommandNode("$(" + body + ")"));
        }
    }

    private String resolveDColorVariant() {
        StringBuilder ahead = new StringBuilder();
        for (int i = tokenIndex; i < tokens.size() && ahead.length() < 20; i++) {
            ITextToken next = tokens.get(i);
            if (next instanceof PlainText) {
                ahead.append(((PlainText) next).getValue());
            } else {
                break;
            }
        }
        String lower = ahead.toString().toLowerCase();
        if (lower.contains("white") || lower.contains("brilliant")) {
            return "minecraft-white";
        }
        return null;
    }

    private void applySectionSign(char code) {
        switch (code) {
            case 'k':
                openObfuscated();
                break;
            case 'l':
                openBold();
                break;
            case 'm':
                openStrike();
                break;
            case 'n':
                openUnderline();
                break;
            case 'o':
                openItalic();
                break;
            case 'r':
                resetFormatting();
                break;
            default:
                String hex = VANILLA_COLORS.get(String.valueOf(code));
                if (hex != null) {
                    openColor(hex, null);
                } else if (code == 'd') {
                    String variant = resolveDColorVariant();
                    if (variant != null) {
                        openColor(null, variant);
                    } else {
                        openColor("#FF55FF", null);
                    }
                }
                break;
        }
    }

    private void appendText(String text) {
        if (text.isEmpty()) {
            return;
        }
        ensureBlock();
        List<InlineNode> target = currentInlines();
        if (!target.isEmpty()) {
            InlineNode last = target.get(target.size() - 1);
            if (last instanceof TextNode) {
                target.set(target.size() - 1, new TextNode(((TextNode) last).getValue() + text));
                return;
            }
        }
        target.add(new TextNode(text));
    }

    private void appendCommand(String command) {
        ensureBlock();
        String cmd = command.startsWith("/") ? command : "/" + command;
        currentInlines().add(new CommandNode(cmd));
    }

    private void appendKeybind(String id) {
        ensureBlock();
        currentInlines().add(new KeyBindNode(resolveKeybindKey(id)));
    }

    private void openBold() {
        openStyle(new BoldNode(new ArrayList<>()));
    }

    private void openItalic() {
        openStyle(new ItalicNode(new ArrayList<>()));
    }

    private void openUnderline() {
        openStyle(new UnderlineNode(new ArrayList<>()));
    }

    private void openStrike() {
        openStyle(new StrikeNode(new ArrayList<>()));
    }

    private void openObfuscated() {
        openStyle(new ObfuscatedNode(new ArrayList<>()));
    }

    private void openColor(String hex, String variant) {
        List<InlineNode> children = new ArrayList<>();
        if (hex != null) {
            currentInlines().add(ColorNode.hex(hex, children));
        } else {
            currentInlines().add(ColorNode.variant(variant, children));
        }
        styleStack.addLast(children);
    }

    private void openLink(String href, boolean external) {
        List<InlineNode> children = new ArrayList<>();
        currentInlines().add(new LinkNode(href, external, children));
        styleStack.addLast(children);
    }

    private void openTooltip(String title) {
        List<InlineNode> children = new ArrayList<>();
        currentInlines().add(new TooltipNode(title, children));
        styleStack.addLast(children);
    }

    private void openStyle(InlineNode styled) {
        ensureBlock();
        currentInlines().add(styled);
        styleStack.addLast(getChildren(styled));
    }

    private List<InlineNode> getChildren(InlineNode styled) {
        if (styled instanceof BoldNode) {
            return ((BoldNode) styled).getChildren();
        }
        if (styled instanceof ItalicNode) {
            return ((ItalicNode) styled).getChildren();
        }
        if (styled instanceof UnderlineNode) {
            return ((UnderlineNode) styled).getChildren();
        }
        if (styled instanceof StrikeNode) {
            return ((StrikeNode) styled).getChildren();
        }
        if (styled instanceof ObfuscatedNode) {
            return ((ObfuscatedNode) styled).getChildren();
        }
        throw new IllegalArgumentException("unsupported styled node: " + styled.getClass());
    }

    private void closeColor() {
        if (!styleStack.isEmpty()) {
            styleStack.removeLast();
        }
    }

    private void closeLink() {
        if (!styleStack.isEmpty()) {
            styleStack.removeLast();
        }
    }

    private void closeTooltip() {
        if (!styleStack.isEmpty()) {
            styleStack.removeLast();
        }
    }

    private void resetFormatting() {
        styleStack.clear();
    }

    private void lineBreak(int count) {
        if (inListRoot()) {
            appendText("\n".repeat(count));
            return;
        }
        resetFormatting();
        flushBlock(false);
        blocks.add(new LineBreakNode(count));
        clearBlock();
        root = "p";
    }

    private void startListItem(int level) {
        flushBlock(false);
        beginListItem(level);
        root = listRootKey(level);
    }

    private void transitionRoot(String newRoot) {
        if (root.equals(newRoot)) {
            if ("p".equals(root)) {
                lineBreak(2);
            } else if ("ol".equals(root)) {
                startListItem(1);
            } else if (root.startsWith("li")) {
                startListItem(listLevelFromRoot(root));
            }
            return;
        }
        if ("ol".equals(newRoot)) {
            flushBlock(false);
            root = "ol";
            orderedList = true;
            clearBlock();
            return;
        }
        if (ListHelper.isListFormat(newRoot)) {
            startListItem(ListHelper.extractListLevel(newRoot));
            return;
        }
        if ("p".equals(newRoot)) {
            flushBlock(false);
            beginParagraph();
            root = "p";
        }
    }

    private void ensureBlock() {
        if (blockIsEmpty()) {
            if ("ol".equals(root)) {
                beginListItem(1);
            } else {
                beginParagraph();
            }
        }
    }

    private void flushBlock(boolean allowEmptyParagraph) {
        if (blockIsEmpty()) {
            return;
        }
        if (!allowEmptyParagraph && blockInlines.isEmpty()) {
            clearBlock();
            return;
        }
        blocks.add(blockToNode());
        clearBlock();
    }

    private List<BlockNode> freezeBlocks(List<BlockNode> raw) {
        List<BlockNode> out = new ArrayList<>(raw.size());
        for (BlockNode block : raw) {
            out.add(freezeBlock(block));
        }
        return out;
    }

    private BlockNode freezeBlock(BlockNode block) {
        if (block instanceof ParagraphNode) {
            return new ParagraphNode(freezeInlines(((ParagraphNode) block).getInlines()));
        }
        if (block instanceof ListItemNode) {
            ListItemNode listItem = (ListItemNode) block;
            return new ListItemNode(
                    listItem.getLevel(), listItem.isOrdered(), freezeInlines(listItem.getInlines()));
        }
        return block;
    }

    private List<InlineNode> freezeInlines(List<InlineNode> inlines) {
        List<InlineNode> out = new ArrayList<>(inlines.size());
        for (InlineNode inline : inlines) {
            out.add(freezeInline(inline));
        }
        return out;
    }

    private InlineNode freezeInline(InlineNode inline) {
        if (inline instanceof TextNode) {
            return inline;
        }
        if (inline instanceof BoldNode) {
            return new BoldNode(freezeInlines(((BoldNode) inline).getChildren()));
        }
        if (inline instanceof ItalicNode) {
            return new ItalicNode(freezeInlines(((ItalicNode) inline).getChildren()));
        }
        if (inline instanceof UnderlineNode) {
            return new UnderlineNode(freezeInlines(((UnderlineNode) inline).getChildren()));
        }
        if (inline instanceof StrikeNode) {
            return new StrikeNode(freezeInlines(((StrikeNode) inline).getChildren()));
        }
        if (inline instanceof ObfuscatedNode) {
            return new ObfuscatedNode(freezeInlines(((ObfuscatedNode) inline).getChildren()));
        }
        if (inline instanceof ColorNode) {
            ColorNode color = (ColorNode) inline;
            if (color.getHex() != null) {
                return ColorNode.hex(color.getHex(), freezeInlines(color.getChildren()));
            }
            return ColorNode.variant(color.getVariant(), freezeInlines(color.getChildren()));
        }
        if (inline instanceof LinkNode) {
            LinkNode link = (LinkNode) inline;
            return new LinkNode(link.getHref(), link.isExternal(), freezeInlines(link.getChildren()));
        }
        if (inline instanceof TooltipNode) {
            TooltipNode tooltip = (TooltipNode) inline;
            return new TooltipNode(tooltip.getTitle(), freezeInlines(tooltip.getChildren()));
        }
        if (inline instanceof CommandNode) {
            return inline;
        }
        if (inline instanceof KeyBindNode) {
            return inline;
        }
        if (inline instanceof PlayerNameNode) {
            return inline;
        }
        if (inline instanceof UnknownCommandNode) {
            return inline;
        }
        throw new IllegalArgumentException("unknown inline node: " + inline.getClass());
    }

    private static String normalizeHexColor(String key) {
        if (!key.startsWith("#")) {
            return key;
        }
        String parse = key.substring(1);
        if (parse.length() == 3) {
            parse = "" + parse.charAt(0) + parse.charAt(0)
                    + parse.charAt(1) + parse.charAt(1)
                    + parse.charAt(2) + parse.charAt(2);
            return "#" + parse;
        }
        return key;
    }

    private static String resolveKeybindKey(String keybindKey) {
        if (keybindKey.startsWith("key.")) {
            return keybindKey;
        }
        return "key." + keybindKey;
    }

    private List<InlineNode> currentInlines() {
        if (!styleStack.isEmpty()) {
            return styleStack.peekLast();
        }
        ensureBlock();
        return blockInlines;
    }

    private boolean inListRoot() {
        return root.startsWith("li") || "ol".equals(root);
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
}
