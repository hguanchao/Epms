package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

/**
 * 环节状态（环节级）
 *
 * <p>取值与需求 7.3 对应。终态只有「已完成 / 已终止」两种，其余状态都还能被
 * 00:00 自动确认任务扫描到（4.3.4）。
 */
@Getter
@AllArgsConstructor
public enum NodeStatusEnum implements CodeEnum<Integer> {

    PENDING(1, "待开始"),

    IN_PROGRESS(2, "进行中"),

    OVERDUE(3, "已超期"),

    COMPLETED(4, "已完成"),

    TERMINATED(5, "已终止");

    /**
     * 终态集合，用于「未完成环节」的批量筛选与状态推进前置判断
     */
    public static final Set<NodeStatusEnum> FINAL_STATUSES = Set.of(COMPLETED, TERMINATED);

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static NodeStatusEnum of(Integer code) {
        return EnumUtil.of(NodeStatusEnum.class, code);
    }

    /**
     * 是否终态
     *
     * @param code 状态取值
     * @return true 表示已完成或已终止，不再参与自动确认
     */
    public static boolean isFinal(Integer code) {
        // 先取枚举再比较，避免 Set.of 对 null 抛 NPE
        NodeStatusEnum status = of(code);
        return status != null && FINAL_STATUSES.contains(status);
    }
}
