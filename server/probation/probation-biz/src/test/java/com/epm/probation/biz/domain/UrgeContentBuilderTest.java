package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.UrgeCandidate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 催办文案测试
 */
class UrgeContentBuilderTest {

    @Test
    @DisplayName("按接收人汇总条数并列出每个环节与截止日")
    void build_multipleNodes_allListed() {
        String content = UrgeContentBuilder.build(List.of(
                candidate("张三", 1, LocalDate.of(2026, 12, 1)),
                candidate("李四", 2, LocalDate.of(2026, 12, 5))));

        assertTrue(content.startsWith("您有 2 项试用期事项待处理："));
        assertTrue(content.contains("张三 - 目标确认（截止 2026-12-01）"));
        assertTrue(content.contains("李四 - 结果确认（截止 2026-12-05）"));
    }

    @Test
    @DisplayName("超长文案按通知列宽截断")
    void build_tooLong_truncated() {
        List<UrgeCandidate> items = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            items.add(candidate("很长的员工姓名用于撑爆通知内容列宽" + i, 2, LocalDate.of(2026, 12, 1)));
        }

        String content = UrgeContentBuilder.build(items);

        assertTrue(content.length() <= 2000);
        assertTrue(content.endsWith("…"));
    }

    private UrgeCandidate candidate(String name, int nodeType, LocalDate endDate) {
        UrgeCandidate candidate = new UrgeCandidate();
        candidate.setEmpName(name);
        candidate.setNodeType(nodeType);
        candidate.setEndDate(endDate);
        return candidate;
    }
}
