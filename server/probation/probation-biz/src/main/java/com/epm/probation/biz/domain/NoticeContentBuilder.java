package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Employee;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 通知邮件内容构建（纯函数）
 *
 * <p>邮件客户端普遍剥离外链样式与深色背景，这里用 table + inline style 的浅色版式，
 * 只用品牌强调色做点缀，保证 Foxmail / Outlook / 手机邮箱都能正常渲染。
 */
public final class NoticeContentBuilder {

    /**
     * 预警类型
     */
    public enum WarningKind {
        /**
         * 即将到期（剩余 N 天）
         */
        DUE_SOON("DUE", "试用期即将到期提醒"),
        /**
         * 已到期但尚未发起转正
         */
        OVERDUE("OVERDUE", "试用期已到期，请尽快发起转正");

        private final String code;

        private final String title;

        WarningKind(String code, String title) {
            this.code = code;
            this.title = title;
        }

        public String getCode() {
            return code;
        }

        public String getTitle() {
            return title;
        }
    }

    /**
     * 邮件内容
     *
     * @param subject 主题
     * @param html    正文
     */
    public record NoticeMail(String subject, String html) {
    }

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy 年 M 月 d 日");

    /**
     * HRBP 告警邮件
     *
     * @param employee 员工
     * @param hrbpName HRBP 姓名
     * @param type     告警类型
     * @param detail   告警详情（阻断原因/缺失项）
     * @return 邮件内容
     */
    public static NoticeMail hrbpAlert(Employee employee, String hrbpName,
                                       HrbpAlertType type, String detail) {
        String subject = "【需关注】" + type.getDesc() + " | " + safe(employee.getEmpName());
        String detailText = detail == null || detail.isBlank() ? "请在 EPMS 中查看详情。" : detail;
        String html = wrap(
                "需关注",
                safe(hrbpName) + "，有一条试用期数据需要你处理",
                table(
                        row("员工", safe(employee.getEmpName()) + "（" + safe(employee.getEmpId()) + "）"),
                        row("部门", safe(employee.getDeptName())),
                        row("岗位", safe(employee.getPositionName())),
                        row("预计转正日期", employee.getExpectedRegularDate() == null
                                ? "—" : employee.getExpectedRegularDate().format(DATE_FORMAT)),
                        row("告警类型", type.getDesc()))
                        + "<p style=\"margin:22px 0 0;font-size:13px;line-height:1.9;color:#444;\">"
                        + safe(truncate(detailText)) + "</p>"
                        + "<p style=\"margin:10px 0 0;font-size:12px;line-height:1.8;color:#888;\">"
                        + "同类告警每天最多一封；处理完成后无需回复本邮件。</p>");
        return new NoticeMail(subject, html);
    }

    /**
     * 催办邮件：把 UrgeContentBuilder 的纯文本按行转成列表
     *
     * <p>文本首行是「您有 N 项试用期事项待处理：」的摘要，后面每行一个环节；
     * 主题用固定文案，正文列出全部待办，便于邮件客户端预览。
     *
     * @param receiverName 接收人姓名
     * @param content      网关拿到的纯文本内容
     * @return 邮件内容
     */
    public static NoticeMail urge(String receiverName, String content) {
        String name = safe(receiverName);
        String[] lines = content == null ? new String[0] : content.split("\\R");
        StringBuilder list = new StringBuilder();
        int count = 0;
        for (String line : lines) {
            String text = line.trim();
            if (text.isEmpty() || text.startsWith("您有")) {
                continue;
            }
            String item = text.startsWith("-") ? text.substring(1).trim() : text;
            if (item.isEmpty()) {
                continue;
            }
            list.append("<li style=\"margin:8px 0;font-size:13px;color:#0a0a0e;\">")
                    .append(safe(item)).append("</li>");
            count++;
        }
        String html = wrap(
                "待办催办",
                name + "，有 " + count + " 项事项待你处理",
                (count == 0
                        ? "<p style=\"margin:0;font-size:13px;color:#8b8b96;\">当前没有待办事项。</p>"
                        : "<ul style=\"margin:0;padding-left:20px;\">" + list + "</ul>")
                        + "<p style=\"margin:22px 0 0;font-size:13px;line-height:1.9;color:#444;\">"
                        + "请尽快登录 EPMS 完成确认，逾期系统将自动确认。</p>");
        return new NoticeMail("试用期事项待办提醒 | " + name, html);
    }

    private NoticeContentBuilder() {
    }

    /**
     * 转正祝贺信
     *
     * @param employee 员工
     * @param passDate 通过日期
     * @return 邮件内容
     */
    public static NoticeMail congratulation(Employee employee, LocalDate passDate) {
        String subject = "转正祝贺 | " + safe(employee.getEmpName());
        String html = wrap(
                "恭喜转正",
                safe(employee.getEmpName()) + "，欢迎正式加入",
                table(
                        row("部门", safe(employee.getDeptName())),
                        row("岗位", safe(employee.getPositionName())),
                        row("生效日期", passDate == null ? "—" : passDate.format(DATE_FORMAT)))
                        + "<p style=\"margin:22px 0 0;font-size:14px;line-height:1.9;color:#444;\">"
                        + "感谢你在试用期的投入与成长。从今天起，你的每一次判断与交付都算数。"
                        + "愿你在新的阶段继续把事做成，也把路走宽。</p>");
        return new NoticeMail(subject, html);
    }

    /**
     * 到期预警邮件
     *
     * @param employee   员工
     * @param kind       预警类型
     * @param remainDays 剩余天数（即将到期为正数，已到期为负数的绝对值）
     * @return 邮件内容
     */
    public static NoticeMail warning(Employee employee, WarningKind kind, long remainDays) {
        String subject = kind == WarningKind.DUE_SOON
                ? "试用期即将到期（剩余 " + remainDays + " 天）| " + safe(employee.getEmpName())
                : "试用期已到期，请尽快发起转正 | " + safe(employee.getEmpName());
        String hint = kind == WarningKind.DUE_SOON
                ? "你的试用期将在 " + remainDays + " 天后结束，请提前完成目标确认与结果确认。"
                : "你的试用期已结束 " + remainDays + " 天，转正流程尚未发起，请联系领航员或 HRBP 尽快处理。";
        String html = wrap(
                kind.getTitle(),
                safe(employee.getEmpName()) + "，有一条待办需要你处理",
                table(
                        row("部门", safe(employee.getDeptName())),
                        row("岗位", safe(employee.getPositionName())),
                        row("预计转正日期", employee.getExpectedRegularDate() == null
                                ? "—" : employee.getExpectedRegularDate().format(DATE_FORMAT)))
                        + "<p style=\"margin:22px 0 0;font-size:14px;line-height:1.9;color:#444;\">"
                        + hint + "</p>"
                        + "<p style=\"margin:10px 0 0;font-size:12px;line-height:1.8;color:#888;\">"
                        + "此邮件由系统自动发送，同类提醒每天最多一封。</p>");
        return new NoticeMail(subject, html);
    }

    private static String wrap(String title, String subtitle, String body) {
        return "<div style=\"margin:0;padding:28px 12px;background:#f4f4ef;font-family:'Helvetica Neue',Arial,'Microsoft YaHei',sans-serif;\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:560px;margin:0 auto;background:#ffffff;border:1px solid #e6e6df;\">"
                + "<tr><td style=\"padding:22px 28px;border-bottom:3px solid #d8ff3e;\">"
                + "<span style=\"font-size:15px;font-weight:700;letter-spacing:4px;color:#0a0a0e;\">EPMS</span>"
                + "<span style=\"font-size:11px;color:#8b8b96;letter-spacing:2px;margin-left:10px;\">PROBATION OPS</span>"
                + "</td></tr>"
                + "<tr><td style=\"padding:30px 28px 8px;\">"
                + "<h1 style=\"margin:0;font-size:24px;line-height:1.4;color:#0a0a0e;\">" + title + "</h1>"
                + "<p style=\"margin:8px 0 0;font-size:13px;color:#8b8b96;\">" + subtitle + "</p>"
                + "</td></tr>"
                + "<tr><td style=\"padding:18px 28px 30px;\">" + body + "</td></tr>"
                + "<tr><td style=\"padding:14px 28px;background:#fafaf5;border-top:1px solid #e6e6df;font-size:11px;color:#8b8b96;\">"
                + "EPMS 试用期管理系统 · 请勿直接回复本邮件"
                + "</td></tr></table></div>";
    }

    private static String table(String... rows) {
        StringBuilder builder = new StringBuilder(
                "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"border-collapse:collapse;\">");
        for (String row : rows) {
            builder.append(row);
        }
        return builder.append("</table>").toString();
    }

    private static String row(String label, String value) {
        return "<tr>"
                + "<td style=\"padding:9px 0;border-bottom:1px solid #efefe8;font-size:12px;color:#8b8b96;width:120px;\">"
                + label + "</td>"
                + "<td style=\"padding:9px 0;border-bottom:1px solid #efefe8;font-size:13px;color:#0a0a0e;\">"
                + value + "</td></tr>";
    }

    private static String safe(String text) {
        if (text == null || text.isBlank()) {
            return "—";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String truncate(String text) {
        return text.length() <= 400 ? text : text.substring(0, 400) + "…";
    }
}
