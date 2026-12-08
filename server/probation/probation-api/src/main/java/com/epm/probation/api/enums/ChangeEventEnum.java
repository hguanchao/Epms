package com.epm.probation.api.enums;

import com.epm.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 任职变动事件
 *
 * <p>报文允许为空（空表示常规变更）。只有「离职」参与状态判断，其余事件一律按普通变更刷新字段，
 * 未知事件同样如此——基座新增事件类型不应该让推送失败。
 */
@Getter
@AllArgsConstructor
public enum ChangeEventEnum {

    /**
     * 入职
     */
    ENTRY("入职"),

    /**
     * 离职
     */
    LEAVE("离职"),

    /**
     * 调动
     */
    TRANSFER("调动"),

    /**
     * 转正
     */
    REGULAR("转正");

    private final String desc;

    /**
     * 按中文取值查找枚举
     *
     * @param desc 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static ChangeEventEnum of(String desc) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.getDesc(), desc))
                .findFirst()
                .orElse(null);
    }

    /**
     * 是否离职
     *
     * @param desc 变动事件
     * @return 是否离职
     */
    public static boolean isLeave(String desc) {
        return ObjUtil.equals(LEAVE.desc, desc);
    }
}
