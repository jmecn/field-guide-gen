package team.terrafirmgreg.fieldguide.parse;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.parse.ast.PatchouliAstPrinter;
import team.terrafirmgreg.fieldguide.parse.token.FormatCommand;
import team.terrafirmgreg.fieldguide.parse.token.ITextToken;
import team.terrafirmgreg.fieldguide.parse.token.PlainText;
import team.terrafirmgreg.fieldguide.parse.token.SectionSign;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class PatchouliTextParserTest {

    private final PatchouliTextParser parser = new PatchouliTextParser();

    @Nested
    class MacroExpansion {

        @Test
        void expandsDefaultMacros() {
            assertEquals("$(br)", parser.expandMacros("<br>"));
            assertEquals("$(#b0b)", parser.expandMacros("$(item)"));
        }
    }

    @Nested
    class Tokenize {

        @Test
        void plainTextAndDollarWithoutOpenParen() {
            List<ITextToken> tokens = parser.tokenize(parser.expandMacros("prevented_in_<registry_name> and $foo"));
            assertEquals(1, tokens.size());
            assertInstanceOf(PlainText.class, tokens.get(0));
            assertEquals("prevented_in_<registry_name> and $foo", ((PlainText) tokens.get(0)).getValue());
        }

        @Test
        void commandsAndSectionSign() {
            List<ITextToken> tokens = parser.tokenize(parser.expandMacros("A$(bold)B§lC$(br)D"));
            assertEquals(7, tokens.size());
            assertEquals("A", text(tokens, 0));
            assertEquals("bold", command(tokens, 1));
            assertEquals("B", text(tokens, 2));
            assertInstanceOf(SectionSign.class, tokens.get(3));
            assertEquals('l', ((SectionSign) tokens.get(3)).getCode());
            assertEquals("C", text(tokens, 4));
            assertEquals("br", command(tokens, 5));
            assertEquals("D", text(tokens, 6));
        }

        @Test
        void emptyCommandResets() {
            assertEquals("", command(parser.tokenize("$()"), 0));
        }

        private static String text(List<ITextToken> tokens, int index) {
            return ((PlainText) tokens.get(index)).getValue();
        }

        private static String command(List<ITextToken> tokens, int index) {
            return ((FormatCommand) tokens.get(index)).getBody();
        }
    }

    @Nested
    class ParseAst {

        @Test
        void emptyDocument() {
            assertAst("", "Document");
        }

        @Test
        void plainTextWithAngleBracketPlaceholder() {
            assertAst(
                    "prevented_in_<registry_name> and sns:tfg:some_id",
                    """
                    Document
                      └─ Paragraph
                         └─ Text("prevented_in_<registry_name> and sns:tfg:some_id")""");
        }

        @Test
        void boldAndLineBreak() {
            assertAst(
                    "Hello $(bold)world$(/bold)$(br)Next",
                    """
                    Document
                      ├─ Paragraph
                      │  ├─ Text("Hello ")
                      │  └─ Bold
                      │     ├─ Text("world")
                      │     └─ UnknownCommand("$(/bold)")
                      ├─ LineBreak(count=1)
                      └─ Paragraph
                         └─ Text("Next")""");
        }

        @Test
        void linkCommand() {
            assertAst(
                    "See $(l:entries/foo)here$(/l)",
                    """
                    Document
                      └─ Paragraph
                         ├─ Text("See ")
                         └─ Link(href="entries/foo", external=false)
                            └─ Text("here")""");
        }

        private void assertAst(String raw, String expected) {
            assertEquals(expected, PatchouliAstPrinter.format(parser.parse(raw)));
        }
    }
}
