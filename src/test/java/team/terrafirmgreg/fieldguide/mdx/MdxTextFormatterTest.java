package team.terrafirmgreg.fieldguide.mdx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MdxTextFormatterTest {

    @Test
    void internalLinkBecomesMarkdown() {
        MdxLinkContext ctx = new MdxLinkContext("en_us", "/modern/field-guide");
        String out = MdxTextFormatter.formatToMdx(
                "$(l:getting_started/food_and_water#basics)Basics$()",
                null,
                null,
                ctx);
        assertTrue(out.contains("[Basics](/modern/field-guide/en_us/getting_started/food_and_water#basics)"));
    }

    @Test
    void externalLinkIncludesArrowInMarkdown() {
        String out = MdxTextFormatter.formatToMdx(
                "$(l:https://example.com)Wiki$()",
                null,
                null,
                new MdxLinkContext("en_us", "/modern/field-guide"));
        assertTrue(out.contains("[Wiki ↪](https://example.com)"));
    }

    @Test
    void closeLinkEndsMarkdownWithoutHtmlAnchor() {
        String out = MdxTextFormatter.formatToMdx(
                "$(l:getting_started/pottery#jug)jug$()",
                null,
                null,
                new MdxLinkContext("en_us", "/modern/field-guide"));
        assertFalse(out.contains("</a>"));
        assertTrue(out.contains("[jug](/modern/field-guide/en_us/getting_started/pottery#jug)"));
    }

    @Test
    void keybindBecomesComponent() {
        String out = MdxTextFormatter.formatToMdx("Press $(k:key.sneak)", null, null, null);
        assertTrue(out.contains("<KeyBind id=\"key.sneak\" />"));
    }

    @Test
    void shorthandKeybindAddsKeyPrefix() {
        String out = MdxTextFormatter.formatToMdx("Press $(k:sneak)", null, null, null);
        assertTrue(out.contains("<KeyBind id=\"key.sneak\" />"));
    }

    @Test
    void consecutiveListItemsEachOnOwnLine() {
        String out = MdxTextFormatter.formatToMdx(
                "$(li)One$()$(li)Two$()$(li)Three$()",
                null,
                null,
                null);
        assertEquals("- One\n- Two\n- Three", out);
    }

    @Test
    void nestedListItemsIndentAndBreakLines() {
        String out = MdxTextFormatter.formatToMdx(
                "$(li)Parent$()$(li2)Child$()$(li)Next$()",
                null,
                null,
                null);
        assertEquals("- Parent\n  - Child\n- Next", out);
    }

    @Test
    void boldInsideColorUsesStrongNotMarkdownAsterisks() {
        String out = MdxTextFormatter.formatToMdx("$(#490)$(bold)Steel$()$()", null, null, null);
        assertTrue(out.contains("<Color hex=\"#449900\"><strong>Steel</strong></Color>"));
        assertFalse(out.contains("**"));
    }

    @Test
    void lineBreakClosesColorBeforeNewParagraph() {
        String source = "A food tooltip may look like:$(br2)$(bold)Orange$()$(br)  $(2)$(bold)Expires on: July 6$()$(br)  $(8)Nutrition:$(br)  - Saturation: 2%$(br)  - Water: 10%$(br)$(a)  - Fruit: 0.5";
        String out = MdxTextFormatter.formatToMdx(source, null, null, null);
        assertTrue(out.contains("<Color hex=\"#555555\">Nutrition:</Color>"));
        assertTrue(out.contains("<Color hex=\"#55FF55\">  - Fruit: 0.5</Color>"));
        assertFalse(out.contains("</Color></Color>"));
    }

    @Test
    void angleBracketPlaceholderInBoldIsEscapedForMdx() {
        String source = "The naming scheme is $(bold)prevented_in_<registry_name>$() for example.";
        String out = MdxTextFormatter.formatToMdx(source, null, null, null);
        assertTrue(out.contains("**`prevented_in_<registry_name>`**"));
        assertFalse(out.contains("**prevented_in_<registry_name>**"));
    }

    @Test
    void itemContainerTagNamesUseInlineCode() {
        String source = "Tag $(bold)sns:prevented_in_item_containers$(). Example $(bold)sns:prevented_in_straw_basket$().";
        String out = MdxTextFormatter.formatToMdx(source, null, null, null);
        assertTrue(out.contains("**`sns:prevented_in_item_containers`**"));
        assertTrue(out.contains("**`sns:prevented_in_straw_basket`**"));
    }

    @Test
    void repeatedBoldAfterResetCoalescesIntoOneMarkdownSpan() {
        String source = "In $(bold)$(#ff0fb7)TerraFirma$()$()$(bold)$(#595959)Greg$()$() the nutrition screen";
        String out = MdxTextFormatter.formatToMdx(source, null, null, null);
        assertTrue(out.contains(
                "**<Color hex=\"#ff0fb7\">TerraFirma</Color><Color hex=\"#595959\">Greg</Color>**"));
        assertFalse(out.contains("****"));
    }

    @Test
    void nestedListBoldHeadingDoesNotLeaveStrayAsterisks() {
        String source = "$(li)$(bold)Average >55% ↴$()$()$(italic)$(li2)Increase passive health regen by 50%.$()$()";
        String out = MdxTextFormatter.formatToMdx(source, null, null, null);
        assertEquals("- **Average >55% ↴**\n  - Increase passive health regen by 50%.", out);
        assertFalse(out.contains("****"));
    }
}
