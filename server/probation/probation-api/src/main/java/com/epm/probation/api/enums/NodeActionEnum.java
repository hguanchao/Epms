package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 流程记录动作
 *
 * <p>只记人工动作、终止与延期触发的退回：自动确认由定时任务完成，不进时间轴【设计 4.3.4、D-09】。
 * 「流程退回」只有延期转正把结果确认退回「待开始」时产生，管理侧独立按钮已删除。
 */
@Getter
@AllArgsConstructor
public enum NodeActionEnum implements CodeEnum<Integer> {

    MANUAL_CONFIRM(1, "人工确认"),

    AUTO_CONFIRM(2, "自动确认"),

    TERMINATE(3, "终止"),

    FLOW_RETURN(4, "流程退回");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 动作取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static NodeActionEnum of(Integer code) {
        return EnumUtil.of(NodeActionEnum.class, code);
    }
}
