package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 转正流程状态（单据级）
 *
 * <p>取值与需求 7.4 一一对应。该状态由发起结果与基座回传共同驱动，
 * 系统内部只能置「待发起 / 发起失败 / 已删除」，其余状态必须等回传。
 *
 * <p>注意「已删除」不是物理删除：它表示基座单据被作废，仍需参与考核数据更新
 * （3.4(2) 的更新范围包含该状态）。
 */
@Getter
@AllArgsConstructor
public enum FlowStatusEnum implements CodeEnum<Integer> {

    PENDING_LAUNCH(1, "待发起"),

    LAUNCH_FAILED(2, "发起失败"),

    PENDING_SUBMIT(3, "待提交"),

    APPROVING(4, "审批中"),

    PENDING_EFFECT(5, "待生效"),

    EFFECTIVE(6, "已生效"),

    EFFECT_FAILED(7, "生效失败"),

    DELETED(8, "已删除");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static FlowStatusEnum of(Integer code) {
        return EnumUtil.of(FlowStatusEnum.class, code);
    }

    /**
     * 是否为审批类状态
     *
     * <p>审批类状态一旦出现，未完成的环节必须终止（4.3.2）；「已删除」不算审批类，
     * 它回到可更新、可重新发起的状态。
     *
     * @param code 状态取值
     * @return true 表示已进入基座流程
     */
    public static boolean isApprovalStage(Integer code) {
        FlowStatusEnum status = of(code);
        return status == PENDING_SUBMIT || status == APPROVING || status == PENDING_EFFECT
                || status == EFFECTIVE || status == EFFECT_FAILED;
    }

    /**
     * 按基座回传的状态名解析
     *
     * <p>设计 5.3.2 列举的状态名与需求 7.4 的枚举名有两处不一致：
     * {@code PENDING_APPROVAL} 实为审批中、{@code EFFECTED} 实为已生效。
     * 这里兼容两种叫法，未知状态返回 null——不能猜成某个状态写进去。
     *
     * @param name 状态名
     * @return 对应枚举；未知取值返回 null
     */
    public static FlowStatusEnum ofName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String key = name.trim().toUpperCase();
        if ("PENDING_APPROVAL".equals(key)) {
            return APPROVING;
        }
        if ("EFFECTED".equals(key)) {
            return EFFECTIVE;
        }
        return Arrays.stream(values())
                .filter(item -> item.name().equals(key))
                .findFirst()
                .orElse(null);
    }
}
