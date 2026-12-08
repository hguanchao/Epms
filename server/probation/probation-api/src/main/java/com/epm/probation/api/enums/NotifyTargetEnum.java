package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 环节完成通知对象
 *
 * <p>可复选，落库为逗号分隔的码值串（{@code ep_template_node.notify_targets}）。
 * 与执行人类型分开建模：通知对象包含被评估人，但被评估人不一定是执行人【需求 4.2】。
 */
@Getter
@AllArgsConstructor
public enum NotifyTargetEnum implements CodeEnum<Integer> {

    /**
     * 被评估人
     */
    EMPLOYEE(1, "被评估人"),

    /**
     * 领航员
     */
    NAVIGATOR(2, "领航员"),

    /**
     * 直属上级
     */
    DIRECT_LEADER(3, "直属上级"),

    /**
     * HRBP
     */
    HRBP(4, "HRBP");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static NotifyTargetEnum of(Integer code) {
        return EnumUtil.of(NotifyTargetEnum.class, code);
    }

    /**
     * 解析逗号分隔的码值串
     *
     * @param codes 如 {@code "1,3"}，允许为空
     * @return 枚举列表；无法识别的码值被忽略，避免历史脏数据让整条模板读不出来
     */
    public static List<NotifyTargetEnum> parse(String codes) {
        if (codes == null || codes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(codes.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(item -> {
                    try {
                        return of(Integer.valueOf(item));
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 校验码值串是否全部合法
     *
     * <p>落库前调用：历史脏数据用 {@link #parse(String)} 宽容处理，
     * 新提交的数据必须严格，否则前端勾选项与落库值会悄悄对不上。
     *
     * @param codes 逗号分隔的码值串
     * @return true 表示每个码值都能对应到枚举
     */
    public static boolean isValid(String codes) {
        if (codes == null || codes.isBlank()) {
            return true;
        }
        return Arrays.stream(codes.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .allMatch(item -> {
                    try {
                        return of(Integer.valueOf(item)) != null;
                    } catch (NumberFormatException e) {
                        return false;
                    }
                });
    }
}
