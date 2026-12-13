package com.apocollis.aqtweaks.harvest;

import java.util.List;

/** Pure formatting of one report table as markdown or tab separated text (no Minecraft types). */
public final class ReportTable {

    private final String title;
    private final String[] headers;
    private final List<String[]> rows;

    public ReportTable(String title, String[] headers, List<String[]> rows) {
        this.title = title;
        this.headers = headers;
        this.rows = rows;
    }

    public int size() {
        return rows.size();
    }

    public String markdown() {
        StringBuilder sb = new StringBuilder();
        sb.append("## ").append(title).append(" (").append(rows.size()).append(")\n\n");
        sb.append(markdownRow(headers));
        String[] sep = new String[headers.length];
        java.util.Arrays.fill(sep, "---");
        sb.append(markdownRow(sep));
        for (String[] row : rows) {
            sb.append(markdownRow(row));
        }
        sb.append('\n');
        return sb.toString();
    }

    public String tsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(title).append('\n');
        sb.append(String.join("\t", headers)).append('\n');
        for (String[] row : rows) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < row.length; i++) {
                if (i > 0) {
                    line.append('\t');
                }
                line.append(clean(row[i]));
            }
            sb.append(line).append('\n');
        }
        sb.append('\n');
        return sb.toString();
    }

    private static String markdownRow(String[] cells) {
        StringBuilder sb = new StringBuilder("|");
        for (String cell : cells) {
            sb.append(' ').append(clean(cell).replace("|", "\\|")).append(" |");
        }
        return sb.append('\n').toString();
    }

    private static String clean(String cell) {
        return cell == null ? "" : cell.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }
}
