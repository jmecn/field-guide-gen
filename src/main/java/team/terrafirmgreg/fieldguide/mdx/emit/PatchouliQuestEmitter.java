package team.terrafirmgreg.fieldguide.mdx.emit;

import team.terrafirmgreg.fieldguide.data.patchouli.page.PageQuest;

import java.util.List;

/** Emits {@code <PatchouliQuest />} from {@link PageQuest}. */
public final class PatchouliQuestEmitter {

    private PatchouliQuestEmitter() {}

    public static void emit(List<String> buffer, PageQuest page) {
        String title = page.getTitle();
        String trigger = page.getTrigger();
        if ((title == null || title.isBlank()) && (trigger == null || trigger.isBlank())) {
            return;
        }

        StringBuilder out = new StringBuilder("<PatchouliQuest");
        if (title != null && !title.isBlank()) {
            out.append(" title=\"").append(escapeAttr(title)).append('"');
        }
        if (trigger != null && !trigger.isBlank()) {
            out.append(" trigger=\"").append(escapeAttr(trigger)).append('"');
        }
        out.append(" />\n\n");
        buffer.add(out.toString());
    }

    private static String escapeAttr(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
