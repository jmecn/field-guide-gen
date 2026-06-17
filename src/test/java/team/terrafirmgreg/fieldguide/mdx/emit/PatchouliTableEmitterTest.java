package team.terrafirmgreg.fieldguide.mdx.emit;

import org.junit.jupiter.api.Test;
import team.terrafirmgreg.fieldguide.data.tfc.page.PageTable;
import team.terrafirmgreg.fieldguide.data.tfc.page.PageTableLegend;
import team.terrafirmgreg.fieldguide.data.tfc.page.PageTableString;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PatchouliTableEmitterTest {

    private final PatchouliTableEmitter emitter = new PatchouliTableEmitter();

    @Test
    void emitsPatchouliTableWithStringsAndColumns() {
        PageTable page = new PageTable();
        page.setType("tfc:table");
        page.setColumns(1);
        page.setStrings(List.of(
                cell("Variant", true, null),
                cell("Climate", true, null),
                cell("Pale", false, null),
                cell("Cold Desert", false, null)));

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertTrue(mdx.contains("<PatchouliTable data={{"));
        assertTrue(mdx.contains("\"columns\": 1"));
        assertTrue(mdx.contains("\"text\": \"Variant\", \"bold\": true"));
        assertTrue(mdx.contains("\"text\": \"Pale\""));
        assertFalse(mdx.contains("size=\"small\""));
    }

    @Test
    void tableSmallAddsSizeAttribute() {
        PageTable page = new PageTable();
        page.setType("tfc:table_small");
        page.setColumns(2);
        page.setStrings(List.of(
                cell("", false, null),
                cell("C", false, null),
                cell("T", false, null),
                cell(null, false, "0xff42f2"),
                cell("Silica", false, null),
                cell(null, false, "0x3d42a8")));

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertTrue(mdx.contains("<PatchouliTable size=\"small\" data={{"));
        assertTrue(mdx.contains("\"fill\": \"0xff42f2\""));
    }

    @Test
    void includesLegendWhenPresent() {
        PageTable page = new PageTable();
        page.setType("tfc:table");
        page.setColumns(1);
        page.setStrings(List.of(
                cell("A", true, null),
                cell("B", true, null),
                cell("1", false, null),
                cell("2", false, null)));
        PageTableLegend legend = new PageTableLegend();
        legend.setText("High temp");
        legend.setColor("2:FF0000");
        page.setLegend(List.of(legend));

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        String mdx = String.join("", buffer);
        assertTrue(mdx.contains("\"legend\": [{ \"text\": \"High temp\", \"color\": \"2:FF0000\" }]"));
    }

    @Test
    void skipsRenderWhenOnlyHeaderRow() {
        PageTable page = new PageTable();
        page.setType("tfc:table");
        page.setColumns(1);
        page.setStrings(List.of(
                cell("A", true, null),
                cell("B", true, null)));

        List<String> buffer = new ArrayList<>();
        emitter.emit(buffer, page);

        assertTrue(buffer.isEmpty());
    }

    private static PageTableString cell(String text, boolean bold, String fill) {
        PageTableString cell = new PageTableString();
        cell.setText(text);
        cell.setBold(bold);
        cell.setFill(fill);
        return cell;
    }
}
