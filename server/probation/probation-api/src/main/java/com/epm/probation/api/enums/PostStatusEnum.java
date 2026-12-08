package com.epm.probation.api.enums;

import com.epm.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 岗位状态
 *
 * <p>报文与库表都存中文原值（{@code ep_employee.post_status varchar}），所以这里的「值」
 * 就是中文本身，不再转码——基座加一个新岗位状态时，本枚举查不到，业务按「非试用/非正式」
 * 走默认分支，不会因为不认识的取值报错。
 *
 * <p>两处语义相反，别混用：{@link #isPassedPost} 判「已经转正」，{@link #isProbationPost}
 * 判「还在试用」。
 */
@Getter
@AllArgsConstructor
public enum PostStatusEnum {

    /**
     * 试用期员工
     */
    TRIAL("试用期员工"),

    /**
     * 考核期实习生
     */
    INTERN_TRIAL("考核期实习生"),

    /**
     * 正式员工
     */
    REGULAR("正式员工"),

    /**
     * 已过考核期实习生
     */
    INTERN_PASSED("已过考核期实习生");

    private final String desc;

    /**
     * 按中文取值查找枚举
     *
     * @param desc 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static PostStatusEnum of(String desc) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.getDesc(), desc))
                .findFirst()
                .orElse(null);
    }

    /**
     * 是否仍处于试用/考核期
     *
     * @param desc 岗位状态
     * @return 是否试用期员工或考核期实习生
     */
    public static boolean isProbationPost(String desc) {
        return ObjUtil.equals(TRIAL.desc, desc) || ObjUtil.equals(INTERN_TRIAL.desc, desc);
    }

    /**
     * 是否已完成转正
     *
     * <p>状态判断的第一优先级：转正后离职必须判「已通过」，不能因为同一报文带离职就判未通过。
     *
     * @param desc 岗位状态
     * @return 是否正式员工或已过考核期实习生
     */
    public static boolean isPassedPost(String desc) {
        return ObjUtil.equals(REGULAR.desc, desc) || ObjUtil.equals(INTERN_PASSED.desc, desc);
    }
}
