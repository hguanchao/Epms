package com.epm.probation.biz.adapter;

import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.biz.domain.NoticeContentBuilder;
import com.epm.probation.biz.domain.NoticeContentBuilder.NoticeMail;
import com.epm.probation.biz.service.IStaffService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 催办消息组装器
 *
 * <p>接收人是环节执行人（正式员工），邮箱取自员工副本 {@code ep_staff.email}；
 * 与祝贺信/预警取试用期档案 {@code ep_employee.email} 不同。
 */
@Slf4j
@Component
@AllArgsConstructor
public class MailNotifyComposer implements INotifyComposer {

    private final IStaffService staffService;

    @Override
    public ComposeResult compose(String receiverId, String receiverName, String content) {
        Staff staff = staffService.findByEmpId(receiverId);
        String email = staff == null ? null : staff.getEmail();
        String name = StrUtil.isNotBlank(receiverName)
                ? receiverName : (staff == null ? receiverId : staff.getEmpName());
        if (StrUtil.isBlank(email)) {
            log.warn("催办消息缺少收件邮箱 receiverId={}, receiverName={}", receiverId, name);
            return ComposeResult.fail("收件人未维护邮箱");
        }
        NoticeMail mail = NoticeContentBuilder.urge(name, content);
        return new ComposeResult(
                NotifyMessage.mail(receiverId, name, email, mail.subject(), mail.html()), null);
    }
}
