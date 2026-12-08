package com.epm.probation.biz.domain;

import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.SchemeMatchCandidate;
import com.epm.probation.api.enums.ScopeTypeEnum;
import com.epm.probation.api.vo.SchemeScopeVO;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 方案匹配规则
 *
 * <p>口径来自需求 4.3.6：不同类型的条件之间「且」、同一类型内「或」、留空不限制；
 * 部门必填，剔除部门在部门范围内做减法。候选由调用方按「优先级降序、创建时间倒序」排好，
 * 这里按顺序取第一个命中的即止——顺序错会让高优先级方案失效。
 */
public final class SchemeMatcher {

    private SchemeMatcher() {
    }

    /**
     * 按顺序匹配第一个命中的方案
     *
     * @param candidates   已排序的候选（优先级降序、创建时间倒序）
     * @param profile      员工画像
     * @param deptPathById 方案引用的部门ID到物化路径的映射
     * @return 命中的方案；全部不命中返回 null
     */
    public static SchemeMatchCandidate match(List<SchemeMatchCandidate> candidates,
                                             EmployeeProfile profile,
                                             Map<String, String> deptPathById) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        for (SchemeMatchCandidate candidate : candidates) {
            if (scopeMatch(profile, candidate.getScopes(), deptPathById)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * 判断员工是否命中方案的适用人群
     *
     * @param profile      员工画像
     * @param scopes       适用人群条件
     * @param deptPathById 部门ID到物化路径的映射
     * @return 是否命中
     */
    public static boolean scopeMatch(EmployeeProfile profile, List<SchemeScopeVO> scopes,
                                     Map<String, String> deptPathById) {
        Map<ScopeTypeEnum, List<String>> grouped = group(scopes);
        // 部门必填：没配部门视为数据异常，按不命中处理，不放开成「不限」
        if (!deptHit(profile.deptPath(), grouped.get(ScopeTypeEnum.DEPT), deptPathById)) {
            return false;
        }
        if (deptHit(profile.deptPath(), grouped.get(ScopeTypeEnum.EXCLUDE_DEPT), deptPathById)) {
            return false;
        }
        return valueHit(profile.deptCategoryCode(), grouped.get(ScopeTypeEnum.DEPT_CATEGORY))
                && valueHit(profile.positionId(), grouped.get(ScopeTypeEnum.POST))
                && valueHit(profile.jobLevelCode(), grouped.get(ScopeTypeEnum.JOB_LEVEL))
                && valueHit(profile.adminTypeCode(), grouped.get(ScopeTypeEnum.ADMIN_TYPE))
                && valueHit(profile.traineeTypeCode(), grouped.get(ScopeTypeEnum.TRAINEE_TYPE));
    }

    /**
     * 部门条件命中判断：员工路径以任一选中部门的路径为前缀即算命中（含子部门）
     *
     * @param deptPath     员工部门物化路径
     * @param deptIds      条件里的部门ID
     * @param deptPathById 部门ID到物化路径的映射
     * @return 是否命中
     */
    private static boolean deptHit(String deptPath, List<String> deptIds, Map<String, String> deptPathById) {
        if (deptIds == null || deptIds.isEmpty() || StrUtil.isBlank(deptPath)) {
            return false;
        }
        for (String deptId : deptIds) {
            String scopePath = deptPathById.get(deptId);
            if (StrUtil.isBlank(scopePath)) {
                // 组织副本缺失，无法确认归属；宁可不匹配也不能错配
                continue;
            }
            if (normalize(deptPath).startsWith(normalize(scopePath))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 取值条件命中判断
     *
     * @param actual   员工侧归一化后的取值
     * @param expected 条件取值，为空表示不限制
     * @return 是否命中
     */
    private static boolean valueHit(Object actual, List<String> expected) {
        if (expected == null || expected.isEmpty()) {
            return true;
        }
        return actual != null && expected.contains(String.valueOf(actual));
    }

    /**
     * 路径补尾斜杠
     *
     * <p>不补的话 {@code /1/12} 会把 {@code /1/120/} 也当前缀命中，串到隔壁部门。
     *
     * @param path 物化路径
     * @return 以 / 结尾的路径
     */
    private static String normalize(String path) {
        return path.endsWith("/") ? path : path + "/";
    }

    /**
     * 按条件类型归并取值
     *
     * @param scopes 适用人群条件
     * @return 类型到取值的映射
     */
    private static Map<ScopeTypeEnum, List<String>> group(List<SchemeScopeVO> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return Map.of();
        }
        Map<ScopeTypeEnum, List<String>> grouped = new EnumMap<>(ScopeTypeEnum.class);
        for (SchemeScopeVO scope : scopes) {
            if (scope.getScopeType() == null || scope.getValues() == null) {
                continue;
            }
            grouped.computeIfAbsent(scope.getScopeType(), key -> new ArrayList<>()).addAll(scope.getValues());
        }
        return grouped;
    }
}
