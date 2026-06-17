package team.terrafirmgreg.fieldguide.mdx.emit;

import lombok.extern.slf4j.Slf4j;
import team.terrafirmgreg.fieldguide.data.tfc.page.PageTable;
import team.terrafirmgreg.fieldguide.data.tfc.page.PageTableLegend;
import team.terrafirmgreg.fieldguide.data.tfc.page.PageTableString;

import java.util.ArrayList;
import java.util.List;

/** Emits {@code <PatchouliTable data={{...}} />} from {@link PageTable} (mirrors Html {@code formatTable}). */
@Slf4j
public class PatchouliTableEmitter {

    public void emit(List<String> buffer, PageTable page) {
        try {
            emitTable(buffer, page);
        } catch (Exception e) {
            log.error("Table formatting failed for page '{}': {}",
                    page.getTitle() != null ? page.getTitle() : "Unknown", e.getMessage(), e);
            buffer.add(String.format(
                    "<UnsupportedPage type=\"%s\" reason=\"table-format-error\" />\n\n",
                    escapeAttr(page.getType())));
        }
    }

    private void emitTable(List<String> buffer, PageTable data) {
        List<PageTableString> strings = data.getStrings();
        if (strings == null || strings.isEmpty()) {
            log.warn("Table page has no strings: {}", data.getTitle());
            return;
        }
        Integer configuredColumns = data.getColumns();
        if (configuredColumns == null) {
            log.warn("Table page missing columns: {}", data.getTitle());
            return;
        }
        int totalColumns = configuredColumns + 1;

        if (strings.size() < totalColumns) {
            log.warn("Table data incomplete: expected at least {} elements, got {}. Padding.",
                    totalColumns, strings.size());
            strings = new ArrayList<>(strings);
            while (strings.size() < totalColumns) {
                strings.add(new PageTableString());
            }
        }

        if (strings.size() % totalColumns != 0) {
            log.warn("Table data does not divide columns: {} elements with {} columns. Trimming.",
                    strings.size(), totalColumns);
            int maxRows = strings.size() / totalColumns;
            if (maxRows < 2) {
                log.error("Table has too few rows ({}) for display", maxRows);
                buffer.add(String.format(
                        "<UnsupportedPage type=\"%s\" reason=\"table-too-few-rows\" />\n\n",
                        escapeAttr(data.getType())));
                return;
            }
            strings = new ArrayList<>(strings.subList(0, maxRows * totalColumns));
        }

        int rows = strings.size() / totalColumns;
        if (rows <= 1) {
            log.warn("Table has only {} row(s), skipping render", rows);
            return;
        }

        StringBuilder dataProp = new StringBuilder();
        dataProp.append("\"strings\": [");
        for (int i = 0; i < strings.size(); i++) {
            if (i > 0) {
                dataProp.append(", ");
            }
            dataProp.append(serializeCell(strings.get(i)));
        }
        dataProp.append("], \"columns\": ").append(configuredColumns);

        List<PageTableLegend> legend = data.getLegend();
        if (legend != null && !legend.isEmpty()) {
            dataProp.append(", \"legend\": [");
            for (int i = 0; i < legend.size(); i++) {
                if (i > 0) {
                    dataProp.append(", ");
                }
                dataProp.append(serializeLegend(legend.get(i)));
            }
            dataProp.append(']');
        }

        String sizeAttr = "tfc:table_small".equals(data.getType()) ? " size=\"small\"" : "";
        buffer.add(String.format("<PatchouliTable%s data={{%s}} />\n\n", sizeAttr, dataProp));
    }

    private static String serializeCell(PageTableString cell) {
        if (cell.getFill() != null && !cell.getFill().isBlank()) {
            return String.format("{ \"fill\": \"%s\" }", escapeAttr(cell.getFill()));
        }
        String text = cell.getText() == null ? "" : cell.getText();
        if (cell.isBold()) {
            return String.format("{ \"text\": \"%s\", \"bold\": true }", escapeAttr(text));
        }
        return String.format("{ \"text\": \"%s\" }", escapeAttr(text));
    }

    private static String serializeLegend(PageTableLegend item) {
        String text = item.getText() == null ? "" : item.getText();
        String color = item.getColor() == null ? "" : item.getColor();
        return String.format(
                "{ \"text\": \"%s\", \"color\": \"%s\" }",
                escapeAttr(text),
                escapeAttr(color));
    }

    private static String escapeAttr(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
