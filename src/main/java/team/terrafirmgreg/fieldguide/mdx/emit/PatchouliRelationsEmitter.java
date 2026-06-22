package team.terrafirmgreg.fieldguide.mdx.emit;

import team.terrafirmgreg.fieldguide.data.patchouli.page.PageRelations;

import java.util.List;

/** Emits {@code <PatchouliRelations />} from {@link PageRelations}. */
public final class PatchouliRelationsEmitter {

    private PatchouliRelationsEmitter() {}

    public static void emit(List<String> buffer, PageRelations page) {
        List<String> entries = page.getEntries();
        if (entries == null || entries.isEmpty()) {
            return;
        }

        StringBuilder out = new StringBuilder("<PatchouliRelations");
        String title = page.getTitle();
        if (title != null && !title.isBlank()) {
            out.append(" title=\"").append(escapeAttr(title)).append('"');
        }
        out.append("\n  entries={");
        out.append(serializeEntries(entries));
        out.append("}\n/>\n\n");
        buffer.add(out.toString());
    }

    private static String serializeEntries(List<String> entries) {
        StringBuilder props = new StringBuilder("[");
        for (int i = 0; i < entries.size(); i++) {
            if (i > 0) {
                props.append(", ");
            }
            props.append('"').append(escapeAttr(entries.get(i))).append('"');
        }
        props.append(']');
        return props.toString();
    }

    private static String escapeAttr(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
