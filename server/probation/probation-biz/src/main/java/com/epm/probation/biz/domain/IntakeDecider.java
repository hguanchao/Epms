package com.epm.probation.biz.domain;

import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.entity.Org;
import com.epm.probation.api.enums.ChangeEventEnum;
import com.epm.probation.api.enums.DeptCategoryEnum;
import com.epm.probation.api.enums.EmploymentTypeEnum;
import com.epm.probation.api.enums.PostStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任职推送的判定规则
 *
 * <p>三个判定都来自需求 3.3，且都属于「口径一改就影响所有员工」的规则，所以抽成纯函数：
 * 单测可以直接覆盖边界，不用起 Spring、连数据库。
 *
 * <p>判定顺序不能调整：{@link #decideStatus} 必须先判「已转正」再判「离职」，
 * 否则同一条「转正后离职」的报文会被判成未通过。
 */
public final class IntakeDecider {

    private IntakeDecider() {
    }

    /**
     * 是否纳入试用期管理（条件 A 或 条件 B）
     *
     * <p>条件 A：部门类别 ∈ {门店, 机动小组} 且 用工类型 ∈ {合同工, 实习人员}
     * 且 岗位状态 ∈ {试用期员工, 考核期实习生}；
     * 条件 B：部门类别 ∉ {门店, 机动小组} 且 用工类型 = 合同工 且 岗位状态 = 试用期员工。
     *
     * <p>部门类别为空时两个条件都不成立：无法判断就不纳入，避免把总部未知部门的人错建进来。
     *
     * @param deptCategory   部门类别
     * @param employmentType 用工类型
     * @param postStatus     岗位状态
     * @return 是否纳入
     */
    public static boolean shouldIntake(String deptCategory, String employmentType, String postStatus) {
        if (StrUtil.isBlank(deptCategory)) {
            return false;
        }
        boolean storeDept = isStoreDept(deptCategory);
        boolean probationPost = PostStatusEnum.isProbationPost(postStatus);
        if (!probationPost) {
            return false;
        }
        boolean intern = EmploymentTypeEnum.isIntern(employmentType);
        boolean contract = EmploymentTypeEnum.isContract(employmentType);
        boolean conditionA = storeDept && (contract || intern);
        // 条件 B 只认合同工，实习生不在此列
        boolean conditionB = !storeDept && contract;
        return conditionA || conditionB;
    }

    /**
     * 推送后的试用期状态
     *
     * <p>顺序固定：已转正 → 离职 → 保持试用中。转正后离职的报文必须判「已通过」，
     * 这是需求 3.3 边界 1 的明确要求。
     *
     * @param postStatus  岗位状态
     * @param changeEvent 变动事件
     * @return 试用期状态
     */
    public static ProbationStatusEnum decideStatus(String postStatus, String changeEvent) {
        if (PostStatusEnum.isPassedPost(postStatus)) {
            return ProbationStatusEnum.PASSED;
        }
        if (ChangeEventEnum.isLeave(changeEvent)) {
            return ProbationStatusEnum.FAILED;
        }
        return ProbationStatusEnum.PROBATION;
    }

    /**
     * 沿部门路径向上找 HRBP
     *
     * <p>从最深的部门往回走，取第一个配了 HRBP 的部门；自身也在候选内（部门自己配了就用自己）。
     * 全部没有则返回 null，调用方留空并记录，不阻断建档【设计 4.1.2(7)】。
     *
     * @param deptPath 物化路径，形如 /1/12/1203/
     * @param orgs     路径上的部门（可含路径外的，按 deptId 取用）
     * @return 命中的部门，未命中返回 null
     */
    public static Org pickHrbp(String deptPath, List<Org> orgs) {
        if (StrUtil.isBlank(deptPath) || !CollUtil.isNotEmpty(orgs)) {
            return null;
        }
        Map<String, Org> byDeptId = new HashMap<>(orgs.size());
        orgs.forEach(org -> byDeptId.put(org.getDeptId(), org));
        String[] segments = deptPath.split("/");
        // split 后首尾是空串，从后往前跳过空段
        for (int i = segments.length - 1; i >= 0; i--) {
            String deptId = segments[i];
            if (StrUtil.isBlank(deptId)) {
                continue;
            }
            Org hit = byDeptId.get(deptId);
            if (hit != null && StrUtil.isNotBlank(hit.getHrbpId())) {
                return hit;
            }
        }
        return null;
    }

    /**
     * 部门路径上涉及的全部部门ID
     *
     * @param deptPath 物化路径
     * @return 部门ID列表，从根到自身
     */
    public static List<String> pathDeptIds(String deptPath) {
        if (StrUtil.isBlank(deptPath)) {
            return List.of();
        }
        return Arrays.stream(deptPath.split("/"))
                .filter(StrUtil::isNotBlank)
                .toList();
    }

    /**
     * 是否门店类部门（方案匹配与试用期条件共用口径）
     *
     * @param deptCategory 部门类别
     * @return 是否门店或机动小组
     */
    private static boolean isStoreDept(String deptCategory) {
        return ObjUtil.equals(DeptCategoryEnum.STORE.getDesc(), deptCategory)
                || ObjUtil.equals(DeptCategoryEnum.MOBILE_GROUP.getDesc(), deptCategory);
    }
}
