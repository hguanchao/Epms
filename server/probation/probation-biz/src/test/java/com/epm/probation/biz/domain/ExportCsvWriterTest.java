package com.epm.probation.biz.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 导出 CSV 生成测试
 */
class ExportCsvWriterTest {

    @Test
    @DisplayName("输出带UTF-8 BOM，Excel直接打开不乱码")
    void write_bomPrefixed() {
        byte[] bytes = ExportCsvWriter.write(List.of("姓名"), List.of(List.of("张三")));

        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        String text = new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("姓名\r\n"));
    }

    @Test
    @DisplayName("含逗号与引号的单元格被正确转义")
    void write_quotedCell_escaped() {
        byte[] bytes = ExportCsvWriter.write(List.of("A", "B"),
                List.of(List.of("a,b", "说\"你好\"")));
        String text = new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);

        assertTrue(text.contains("\"a,b\""));
        assertTrue(text.contains("\"说\"\"你好\"\"\""));
    }

    @Test
    @DisplayName("公式前缀补单引号，空值输出空串")
    void write_formulaAndNull_sanitized() {
        assertEquals("'=SUM(A1)", ExportCsvWriter.text("=SUM(A1)"));
        assertEquals("'+cmd", ExportCsvWriter.text("+cmd"));
        assertEquals("'@x", ExportCsvWriter.text("@x"));
        assertEquals("'-cmd", ExportCsvWriter.text("-cmd"));
        assertEquals("-5", ExportCsvWriter.text(Integer.valueOf(-5)));
        assertEquals("", ExportCsvWriter.text(null));
        assertEquals("", ExportCsvWriter.text(""));
    }
}
