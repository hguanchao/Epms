package com.epm.probation.biz.domain;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 导出 CSV 生成（纯函数）
 *
 * <p>带 UTF-8 BOM，Excel 直接打开不乱码；单元格前缀 {@code = + - @} 前面补单引号，
 * 防止公式注入；空值统一输出空串。
 */
public final class ExportCsvWriter {

    private ExportCsvWriter() {
    }

    /**
     * 生成 CSV 内容
     *
     * @param headers 表头
     * @param rows    数据行
     * @return 带 BOM 的字节数组
     */
    public static byte[] write(List<String> headers, List<List<Object>> rows) {
        StringBuilder out = new StringBuilder();
        appendRow(out, headers);
        for (List<Object> row : rows) {
            appendRow(out, row.stream().map(ExportCsvWriter::text).toList());
        }
        byte[] body = out.toString().getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[body.length + 3];
        result[0] = (byte) 0xEF;
        result[1] = (byte) 0xBB;
        result[2] = (byte) 0xBF;
        System.arraycopy(body, 0, result, 3, body.length);
        return result;
    }

    /**
     * 单值转文本
     *
     * @param value 单元格取值
     * @return 文本，空值输出空串
     */
    public static String text(Object value) {
        return switch (value) {
            case null -> "";
            // 数值本身可能是负数，不能被当成公式加引号；只有文本才做前缀防护
            case Number number -> String.valueOf(number);
            default -> escapeFormula(String.valueOf(value));
        };
    }

    /**
     * 公式前缀防护
     *
     * <p>CSV 被 Excel 打开时，以 {@code = + - @} 开头的单元格会被当作公式执行。
     *
     * @param text 原始文本
     * @return 处理后的文本
     */
    private static String escapeFormula(String text) {
        if (text.isEmpty()) {
            return text;
        }
        return switch (text.charAt(0)) {
            case '=', '+', '-', '@' -> "'" + text;
            default -> text;
        };
    }

    private static void appendRow(StringBuilder out, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            String cell = cells.get(i) == null ? "" : cells.get(i);
            if (cell.indexOf('"') >= 0 || cell.indexOf(',') >= 0 || cell.indexOf('\n') >= 0) {
                out.append('"').append(cell.replace("\"", "\"\"")).append('"');
            } else {
                out.append(cell);
            }
        }
        out.append('\r').append('\n');
    }
}
