package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.domain.NoticeContentBuilder.NoticeMail;
import com.epm.probation.biz.domain.NoticeContentBuilder.WarningKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 通知邮件内容测试
 */
class NoticeContentBuilderTest {

    @Test
    @DisplayName("祝贺信包含姓名、部门与生效日期")
    void congratulation_containsProfileAndDate() {
        Employee employee = employee();
        NoticeMail mail = NoticeContentBuilder.congratulation(employee, LocalDate.of(2026, 12, 1));

        assertTrue(mail.subject().contains("张伟"));
        assertTrue(mail.html().contains("研发中心"));
        assertTrue(mail.html().contains("2026 年 12 月 1 日"));
        assertTrue(mail.html().contains("恭喜转正"));
    }

    @Test
    @DisplayName("员工姓名中的标签被转义，避免邮件客户端解析成 HTML")
    void congratulation_htmlEscaped() {
        Employee employee = employee();
        employee.setEmpName("<script>alert(1)</script>");

        NoticeMail mail = NoticeContentBuilder.congratulation(employee, LocalDate.now());

        assertFalse(mail.html().contains("<script>"));
        assertTrue(mail.html().contains("&lt;script&gt;"));
    }

    @Test
    @DisplayName("即将到期与已到期使用不同主题和提示")
    void warning_titlesDiffer() {
        Employee employee = employee();
        NoticeMail soon = NoticeContentBuilder.warning(employee, WarningKind.DUE_SOON, 3);
        NoticeMail overdue = NoticeContentBuilder.warning(employee, WarningKind.OVERDUE, 5);

        assertTrue(soon.subject().contains("剩余 3 天"));
        assertTrue(soon.html().contains("3 天后结束"));
        assertTrue(overdue.subject().contains("请尽快发起转正"));
        assertTrue(overdue.html().contains("已结束 5 天"));
    }

    @Test
    @DisplayName("HRBP 告警主题带类型与员工姓名，详情标签被转义")
    void hrbpAlert_containsTypeAndEscaped() {
        Employee employee = employee();

        NoticeMail mail = NoticeContentBuilder.hrbpAlert(
                employee, "王HR", HrbpAlertType.LAUNCH_FAILED, "网关返回 <500>");

        assertTrue(mail.subject().contains("转正自动发起失败"));
        assertTrue(mail.subject().contains("张伟"));
        assertTrue(mail.html().contains("王HR"));
        assertTrue(mail.html().contains("&lt;500&gt;"));
        assertFalse(mail.html().contains("<500>"));
    }

    @Test
    @DisplayName("催办纯文本转成列表，首行摘要不重复进正文")
    void urge_textToList() {
        String content = "您有 2 项试用期事项待处理：\n- 张伟 - 目标确认（截止 2026-12-01）\n- 陈晓雨 - 结果确认（截止 2026-11-28）";

        NoticeMail mail = NoticeContentBuilder.urge("李四", content);

        assertTrue(mail.subject().contains("李四"));
        assertTrue(mail.html().contains("有 2 项事项"));
        assertTrue(mail.html().contains("张伟 - 目标确认"));
        assertTrue(mail.html().contains("陈晓雨 - 结果确认"));
        assertFalse(mail.html().contains("您有 2 项试用期事项待处理"));
    }

    @Test
    @DisplayName("催办内容里的标签被转义")
    void urge_htmlEscaped() {
        NoticeMail mail = NoticeContentBuilder.urge("<b>李四</b>", "您有 1 项试用期事项待处理：\n- <script>x</script>");

        assertFalse(mail.html().contains("<script>"));
        assertTrue(mail.html().contains("&lt;script&gt;"));
        assertTrue(mail.html().contains("&lt;b&gt;"));
    }

    private Employee employee() {
        Employee employee = new Employee();
        employee.setDataId("A001_E10086");
        employee.setEmpId("E10086");
        employee.setEmpName("张伟");
        employee.setDeptName("研发中心");
        employee.setPositionName("高级工程师");
        employee.setEmail("zhangwei@example.com");
        employee.setExpectedRegularDate(LocalDate.of(2026, 12, 1));
        return employee;
    }
}
