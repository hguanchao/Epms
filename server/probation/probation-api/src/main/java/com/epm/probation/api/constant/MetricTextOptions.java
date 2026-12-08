package com.epm.probation.api.constant;

import java.util.List;

/**
 * 文本类考核数据的预设候选值
 *
 * <p>口径字典没有独立的枚举字段（QD-22），本期按常见口径给出通用候选集，
 * 展示时始终允许输入候选外的值——上游口径值不能被前端下拉限制丢掉。
 */
public final class MetricTextOptions {

    /**
     * 候选值，顺序即页面展示顺序
     */
    public static final List<String> OPTIONS = List.of(
            "不考核", "通过", "未通过", "未参与", "正考通过", "重修通过");

    private MetricTextOptions() {
    }
}
