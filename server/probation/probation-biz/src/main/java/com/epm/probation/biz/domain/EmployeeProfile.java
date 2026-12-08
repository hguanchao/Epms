package com.epm.probation.biz.domain;

import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AdminTypeEnum;
import com.epm.probation.api.enums.DeptCategoryEnum;
import com.epm.probation.api.enums.TraineeTypeEnum;

/**
 * 匹配用的员工画像
 *
 * <p>员工侧存的是展示值（部门类别「门店」、职等「L3」、管培生「一类」），
 * 方案侧存的是码值（{@code ep_scheme_scope.scope_values} 存 1~13、1~14）。
 * 两边直接比较永远不相等，必须先在这里归一化成码值。
 *
 * <p>转换不出来就是 null，调用方按「该项不满足」处理：宁可匹配异常让人工指定，
 * 也不能用猜的把人塞进错误的方案。
 *
 * @param deptPath         部门物化路径
 * @param deptCategoryCode 部门类别码值
 * @param positionId       岗位ID
 * @param jobLevelCode     职等码值（L3 → 3）
 * @param adminTypeCode    行政人员类别码值
 * @param traineeTypeCode  管培生类型码值
 */
public record EmployeeProfile(String deptPath,
                              Integer deptCategoryCode,
                              String positionId,
                              Integer jobLevelCode,
                              Integer adminTypeCode,
                              Integer traineeTypeCode) {

    /**
     * 由员工主档构造画像
     *
     * @param employee 员工主档
     * @return 员工画像
     */
    public static EmployeeProfile of(Employee employee) {
        return new EmployeeProfile(
                employee.getDeptPath(),
                deptCategoryCode(employee.getDeptCategory()),
                employee.getPositionId(),
                jobLevelCode(employee.getJobLevel()),
                adminTypeCode(employee.getAdminStaffType()),
                traineeTypeCode(employee.getTraineeType()));
    }

    /**
     * 部门类别转码值
     *
     * @param deptCategory 部门类别中文
     * @return 码值，无法识别返回 null
     */
    private static Integer deptCategoryCode(String deptCategory) {
        DeptCategoryEnum category = DeptCategoryEnum.ofDesc(deptCategory);
        return category == null ? null : category.getCode();
    }

    /**
     * 职等转码值
     *
     * <p>基座推送的是「L3」这类展示值，方案里存的是 3；只取数字部分，
     * 前缀写法变了（L3 / 3 / 三级）也能兼容。
     *
     * @param jobLevel 职等
     * @return 码值，无数字返回 null
     */
    private static Integer jobLevelCode(String jobLevel) {
        if (StrUtil.isBlank(jobLevel)) {
            return null;
        }
        String digits = jobLevel.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? null : Integer.valueOf(digits);
    }

    /**
     * 行政人员类别转码值
     *
     * @param adminStaffType 行政人员类别
     * @return 码值，无法识别返回 null
     */
    private static Integer adminTypeCode(String adminStaffType) {
        AdminTypeEnum adminType = AdminTypeEnum.ofDesc(adminStaffType);
        return adminType == null ? null : adminType.getCode();
    }

    /**
     * 管培生类型转码值
     *
     * <p>员工侧可能是「一类」，枚举描述是「一类管培生」，按前缀匹配。
     *
     * @param traineeType 管培生类型
     * @return 码值，无法识别返回 null
     */
    private static Integer traineeTypeCode(String traineeType) {
        TraineeTypeEnum type = TraineeTypeEnum.ofDescPrefix(traineeType);
        return type == null ? null : type.getCode();
    }
}
