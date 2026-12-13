package com.apocollis.aqtweaks.harvest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReportTableTest {

    private static ReportTable table() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"minecraft:iron_pickaxe", "pickaxe=2"});
        rows.add(new String[] {"a|b", "x\ty"});
        return new ReportTable("Tools", new String[] {"Id", "Levels"}, rows);
    }

    @Test
    void markdownHasHeaderSeparatorAndEscapedPipes() {
        String md = table().markdown();
        assertTrue(md.startsWith("## Tools (2)\n"));
        assertTrue(md.contains("| Id | Levels |\n| --- | --- |\n"));
        assertTrue(md.contains("| a\\|b | x y |"));
    }

    @Test
    void tsvKeepsOneLinePerRow() {
        String tsv = table().tsv();
        assertEquals(4, tsv.split("\n").length);
        assertTrue(tsv.contains("minecraft:iron_pickaxe\tpickaxe=2\n"));
        assertTrue(tsv.contains("a|b\tx y\n"));
    }
}
