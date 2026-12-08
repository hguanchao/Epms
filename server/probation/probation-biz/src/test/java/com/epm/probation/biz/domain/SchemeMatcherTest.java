package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.SchemeMatchCandidate;
import com.epm.probation.api.enums.ScopeTypeEnum;
import com.epm.probation.api.vo.SchemeScopeVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 方案匹配规则测试
 *
 * <p>两个错法都会造成批量错配：条件之间写成「或」、部门前缀没补尾斜杠。
 * 后者会让 {@code /1/12} 命中 {@code /1/120/} 的人，且只在特定部门ID下才复现。
 */
class SchemeMatcherTest {

    private static final Map<String, String> DEPT_PATH = Map.of(
            "D12", "/1/12/",
            "D120", "/1/120/",
            "D1203", "/1/12/1203/",
            "D99", "/9/");

    private static final EmployeeProfile PROFILE =
            new EmployeeProfile("/1/12/1203/", 10, "P0301", 3, 2, 1);

    @Test
    @DisplayName("部门命中含子部门：选中 /1/12/ 覆盖 /1/12/1203/")
    void scopeMatch_deptPrefix_hitsChild() {
        assertTrue(SchemeMatcher.scopeMatch(PROFILE, List.of(scope(ScopeTypeEnum.DEPT, "D12")), DEPT_PATH));
    }

    @Test
    @DisplayName("部门前缀不误伤：/1/12/ 不命中 /1/120/ 的人")
    void scopeMatch_deptPrefix_doesNotLeakSibling() {
        EmployeeProfile sibling = new EmployeeProfile("/1/120/", 10, "P0301", 3, 2, 1);

        assertFalse(SchemeMatcher.scopeMatch(sibling, List.of(scope(ScopeTypeEnum.DEPT, "D12")), DEPT_PATH));
    }

    @Test
    @DisplayName("剔除部门命中时不匹配")
    void scopeMatch_excludeDept_rejected() {
        List<SchemeScopeVO> scopes = List.of(
                scope(ScopeTypeEnum.DEPT, "D12"),
                scope(ScopeTypeEnum.EXCLUDE_DEPT, "D1203"));

        assertFalse(SchemeMatcher.scopeMatch(PROFILE, scopes, DEPT_PATH));
    }

    @Test
    @DisplayName("部门条件为空时不匹配：部门必填，空值按数据异常处理")
    void scopeMatch_blankDept_rejected() {
        assertFalse(SchemeMatcher.scopeMatch(PROFILE, List.of(), DEPT_PATH));
        assertFalse(SchemeMatcher.scopeMatch(PROFILE,
                List.of(scope(ScopeTypeEnum.DEPT_CATEGORY, "10")), DEPT_PATH));
    }

    @Test
    @DisplayName("部门ID在组织副本里查不到时不匹配，不猜归属")
    void scopeMatch_unknownDept_rejected() {
        assertFalse(SchemeMatcher.scopeMatch(PROFILE, List.of(scope(ScopeTypeEnum.DEPT, "D404")), DEPT_PATH));
    }

    @Test
    @DisplayName("部门类别同类型多值为或：门店或片区都行")
    void scopeMatch_deptCategory_anyOf() {
        List<SchemeScopeVO> scopes = List.of(
                scope(ScopeTypeEnum.DEPT, "D12"),
                scope(ScopeTypeEnum.DEPT_CATEGORY, "9", "10"));

        assertTrue(SchemeMatcher.scopeMatch(PROFILE, scopes, DEPT_PATH));
    }

    @Test
    @DisplayName("不同条件之间为且：职等不满足整体不匹配")
    void scopeMatch_multiConditions_and() {
        List<SchemeScopeVO> scopes = List.of(
                scope(ScopeTypeEnum.DEPT, "D12"),
                scope(ScopeTypeEnum.DEPT_CATEGORY, "10"),
                scope(ScopeTypeEnum.JOB_LEVEL, "5"));

        assertFalse(SchemeMatcher.scopeMatch(PROFILE, scopes, DEPT_PATH));
    }

    @Test
    @DisplayName("岗位、职等、行政类别、管培生类型全部满足时匹配")
    void scopeMatch_allConditionsHit() {
        List<SchemeScopeVO> scopes = List.of(
                scope(ScopeTypeEnum.DEPT, "D12"),
                scope(ScopeTypeEnum.POST, "P0301"),
                scope(ScopeTypeEnum.JOB_LEVEL, "3"),
                scope(ScopeTypeEnum.ADMIN_TYPE, "2"),
                scope(ScopeTypeEnum.TRAINEE_TYPE, "1"));

        assertTrue(SchemeMatcher.scopeMatch(PROFILE, scopes, DEPT_PATH));
    }

    @Test
    @DisplayName("员工侧取值无法识别时，条件有要求即不匹配")
    void scopeMatch_unrecognizedProfile_rejected() {
        EmployeeProfile unknown = new EmployeeProfile("/1/12/1203/", null, "P0301", null, null, null);
        List<SchemeScopeVO> scopes = List.of(
                scope(ScopeTypeEnum.DEPT, "D12"),
                scope(ScopeTypeEnum.DEPT_CATEGORY, "10"));

        assertFalse(SchemeMatcher.scopeMatch(unknown, scopes, DEPT_PATH));
    }

    @Test
    @DisplayName("按候选顺序取第一个命中，高优先级优先")
    void match_returnsFirstHit() {
        SchemeMatchCandidate high = candidate(1L, List.of(
                scope(ScopeTypeEnum.DEPT, "D99")));
        SchemeMatchCandidate low = candidate(2L, List.of(
                scope(ScopeTypeEnum.DEPT, "D12")));

        SchemeMatchCandidate hit = SchemeMatcher.match(List.of(high, low), PROFILE, DEPT_PATH);

        assertEquals(2L, hit.getSchemeId());
    }

    @Test
    @DisplayName("候选为空时返回 null，不抛异常")
    void match_emptyCandidates_returnsNull() {
        assertNull(SchemeMatcher.match(List.of(), PROFILE, DEPT_PATH));
        assertNull(SchemeMatcher.match(null, PROFILE, DEPT_PATH));
    }

    /**
     * 构造适用人群条件
     *
     * @param type   条件类型
     * @param values 取值
     * @return 条件
     */
    private SchemeScopeVO scope(ScopeTypeEnum type, String... values) {
        SchemeScopeVO scope = new SchemeScopeVO();
        scope.setScopeType(type);
        scope.setValues(List.of(values));
        return scope;
    }

    /**
     * 构造候选方案
     *
     * @param schemeId 方案id
     * @param scopes   适用人群
     * @return 候选
     */
    private SchemeMatchCandidate candidate(Long schemeId, List<SchemeScopeVO> scopes) {
        SchemeMatchCandidate candidate = new SchemeMatchCandidate();
        candidate.setSchemeId(schemeId);
        candidate.setScopes(scopes);
        return candidate;
    }
}
