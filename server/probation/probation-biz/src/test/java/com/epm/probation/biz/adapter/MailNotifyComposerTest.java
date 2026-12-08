package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.biz.service.IStaffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * 催办消息组装器测试
 */
class MailNotifyComposerTest {

    private IStaffService staffService;

    private MailNotifyComposer composer;

    @BeforeEach
    void setUp() {
        staffService = Mockito.mock(IStaffService.class);
        composer = new MailNotifyComposer(staffService);
    }

    @Test
    @DisplayName("执行人未维护邮箱时返回失败原因，不产生消息")
    void compose_noEmail_fail() {
        Staff staff = new Staff();
        staff.setEmpId("E20001");
        staff.setEmpName("李四");
        when(staffService.findByEmpId("E20001")).thenReturn(staff);

        INotifyComposer.ComposeResult result =
                composer.compose("E20001", "李四", "您有 1 项试用期事项待处理：\n- 张伟 - 目标确认");

        assertFalse(result.ok());
        assertNull(result.message());
        assertEquals("收件人未维护邮箱", result.failReason());
    }

    @Test
    @DisplayName("有邮箱时组装出完整邮件消息")
    void compose_withEmail_ok() {
        Staff staff = new Staff();
        staff.setEmpId("E20001");
        staff.setEmpName("李四");
        staff.setEmail("lisi@example.com");
        when(staffService.findByEmpId("E20001")).thenReturn(staff);

        INotifyComposer.ComposeResult result =
                composer.compose("E20001", "李四", "您有 2 项试用期事项待处理：\n- 张伟 - 目标确认\n- 陈晓雨 - 结果确认");

        assertTrue(result.ok());
        NotifyMessage message = result.message();
        assertEquals("MAIL", message.channel());
        assertEquals("lisi@example.com", message.to());
        assertTrue(message.subject().contains("李四"));
        assertTrue(message.html().contains("张伟 - 目标确认"));
        assertTrue(message.html().contains("陈晓雨 - 结果确认"));
    }
}
