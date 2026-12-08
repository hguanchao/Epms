package com.epm.probation.biz.domain;

import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.UrgeCandidate;
import com.epm.probation.api.enums.NodeTypeEnum;

import java.util.List;

/**
 * 催办文案生成（纯函数）
 *
 * <p>按接收人汇总为一条，覆盖其全部进行中/已超期环节；文案可能被截断以适配通知表列宽。
 */
public final class UrgeContentBuilder {

    /**
     * 通知内容列宽
     */
    private static final int CONTENT_MAX = 2000;

    private UrgeContentBuilder() {
    }

    /**
     * 生成催办文案
     *
     * @param candidates 同一接收人的待办环节
     * @return 文案
     */
    public static String build(List<UrgeCandidate> candidates) {
        StringBuilder text = new StringBuilder("您有 " + candidates.size() + " 项试用期事项待处理：");
        for (UrgeCandidate item : candidates) {
            NodeTypeEnum type = NodeTypeEnum.of(item.getNodeType());
            String nodeName = type == null ? "环节" : type.getDesc();
            text.append("\n· ").append(StrUtil.isBlank(item.getEmpName()) ? item.getDataId() : item.getEmpName())
                    .append(" - ").append(nodeName);
            if (item.getEndDate() != null) {
                text.append("（截止 ").append(item.getEndDate()).append("）");
            }
        }
        if (text.length() > CONTENT_MAX) {
            return text.substring(0, CONTENT_MAX - 1) + "…";
        }
        return text.toString();
    }
}
