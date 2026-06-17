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
}
