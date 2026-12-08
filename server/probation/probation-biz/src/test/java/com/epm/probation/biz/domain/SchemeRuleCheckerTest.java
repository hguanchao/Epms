package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.SchemeDTO;
import com.epm.probation.api.dto.SchemeNodeTimeDTO;
import com.epm.probation.api.dto.SchemeScopeDTO;
import com.epm.probation.api.dto.SchemeStandardCondDTO;
import com.epm.probation.api.dto.SchemeStandardDTO;
import com.epm.probation.api.dto.SchemeValueMapDTO;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.NavigatorModeEnum;
import com.epm.probation.api.enums.NavigatorTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.enums.ScopeTypeEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 方案保存期校验的单元测试
 *
 * <p>方案是配置层聚合根，跨字段约束最多。这里逐条覆盖，重点放在
 * 「配错也能保存、但运行期才炸」的规则：时间方向、申请日晚于截止、事项联动。
 */
class SchemeRuleCheckerTest {

    private static final Map<String, String> FIELDS = Map.of("probation_score", "试用期评估得分");

    @Test
    @DisplayName("完整方案_校验通过")
    void 完整方案_校验通过() {
        assertTrue(SchemeRuleChecker.check(valid(), FIELDS).isEmpty(),
                SchemeRuleChecker.check(valid(), FIELDS).toString());
    }

    @Test
    @DisplayName("实习生缺通过考核期月数_拒绝")
    void 实习生缺通过考核期月数_拒绝() {
        SchemeDTO dto = valid();
        dto.setSchemeType(SchemeTypeEnum.INTERN);
        dto.setPassMonths(null);
        assertError(dto, "通过考核期");
    }

    @Test
    @DisplayName("自动匹配选HRBP_拒绝")
    void 自动匹配选HRBP_拒绝() {
        SchemeDTO dto = valid();
        dto.setNavigatorType(NavigatorTypeEnum.HRBP);
        assertError(dto, "自动匹配的领航员");
    }

    @Test
    @DisplayName("人工分配选指定人员_本期禁用")
    void 人工分配选指定人员_本期禁用() {
        SchemeDTO dto = valid();
        dto.setNavigatorMode(NavigatorModeEnum.MANUAL);
        dto.setNavigatorType(NavigatorTypeEnum.SPECIFIED);
        dto.setNavigatorId("E1001");
        assertError(dto, "人工分配本期不支持指定人员");
    }

    @Test
    @DisplayName("自动匹配指定人员但未选人_拒绝")
    void 自动匹配指定人员但未选人_拒绝() {
        SchemeDTO dto = valid();
        dto.setNavigatorType(NavigatorTypeEnum.SPECIFIED);
        dto.setNavigatorId(" ");
        assertError(dto, "必须指定具体人员");
    }

    @Test
    @DisplayName("适用人群缺部门_拒绝")
    void 适用人群缺部门_拒绝() {
        SchemeDTO dto = valid();
        dto.setScopes(List.of(scope(ScopeTypeEnum.DEPT_CATEGORY, "10")));
        assertError(dto, "部门不能为空");
    }

    @Test
    @DisplayName("部门类别超出13项_拒绝")
    void 部门类别超出13项_拒绝() {
        SchemeDTO dto = valid();
        dto.setScopes(List.of(scope(ScopeTypeEnum.DEPT, "12"), scope(ScopeTypeEnum.DEPT_CATEGORY, "14")));
        assertError(dto, "13 项枚举");
    }

    @Test
    @DisplayName("职等超出L14_拒绝")
    void 职等超出L14_拒绝() {
        SchemeDTO dto = valid();
        dto.setScopes(List.of(scope(ScopeTypeEnum.DEPT, "12"), scope(ScopeTypeEnum.JOB_LEVEL, "15")));
        assertError(dto, "L1~L14");
    }

    @Test
    @DisplayName("目标确认截止不晚于开始_拒绝")
    void 目标确认截止不晚于开始_拒绝() {
        SchemeDTO dto = valid();
        dto.setNodeTimes(List.of(node(NodeTypeEnum.TARGET_CONFIRM, 10, 10),
                node(NodeTypeEnum.RESULT_CONFIRM, 20, 10)));
        assertError(dto, "目标确认的截止时间必须晚于开始时间");
    }

    @Test
    @DisplayName("结果确认截止不早于开始_拒绝")
    void 结果确认截止不早于开始_拒绝() {
        SchemeDTO dto = valid();
        dto.setNodeTimes(List.of(node(NodeTypeEnum.TARGET_CONFIRM, 0, 10),
                node(NodeTypeEnum.RESULT_CONFIRM, 10, 10)));
        assertError(dto, "结果确认的截止时间必须早于开始时间");
    }

    @Test
    @DisplayName("申请日不晚于结果确认截止_拒绝")
    void 申请日不晚于结果确认截止_拒绝() {
        SchemeDTO dto = valid();
        dto.setApplyDays(10);
        assertError(dto, "转正申请时间必须晚于结果确认截止时间");
    }

    @Test
    @DisplayName("启用评估却缺结果确认环节_拒绝")
    void 启用评估却缺结果确认环节_拒绝() {
        SchemeDTO dto = valid();
        dto.setNodeTimes(List.of(node(NodeTypeEnum.TARGET_CONFIRM, 0, 10)));
        assertError(dto, "必须配置结果确认环节的时间");
    }

    @Test
    @DisplayName("标准引用评估得分但未启用评估_提示设置事项")
    void 标准引用评估得分但未启用评估_提示设置事项() {
        SchemeDTO dto = valid();
        dto.setAssessEnabled(0);
        dto.setNodeTimes(null);
        assertError(dto, "请设置试用期评估事项");
    }

    @Test
    @DisplayName("开启AI评价却无转正标准_拒绝")
    void 开启AI评价却无转正标准_拒绝() {
        SchemeDTO dto = valid();
        dto.setAiEvalEnabled(1);
        dto.setStandards(List.of());
        assertError(dto, "开启 AI 评价时必须设置转正标准");
    }

    @Test
    @DisplayName("转正标准超过10条_拒绝")
    void 转正标准超过10条_拒绝() {
        SchemeDTO dto = valid();
        List<SchemeStandardDTO> standards = new ArrayList<>();
        for (int i = 1; i <= 11; i++) {
            standards.add(standard(i, cond("ASSESS_SCORE", CompareOperatorEnum.GE, "80")));
        }
        dto.setStandards(standards);
        assertError(dto, "最多10条");
    }

    @Test
    @DisplayName("数值规则缺阈值_拒绝")
    void 数值规则缺阈值_拒绝() {
        SchemeDTO dto = valid();
        SchemeStandardCondDTO cond = cond("ASSESS_SCORE", CompareOperatorEnum.GE, null);
        dto.setStandards(List.of(standard(1, cond)));
        assertError(dto, "缺少数值阈值");
    }

    @Test
    @DisplayName("同一条考核数据重复映射_拒绝")
    void 同一条考核数据重复映射_拒绝() {
        SchemeDTO dto = valid();
        dto.setValueMaps(List.of(map("ASSESS_SCORE", "probation_score"),
                map("ASSESS_SCORE", "cert_result")));
        assertError(dto, "被重复映射");
    }

    @Test
    @DisplayName("多条考核数据映射同一基座字段_拒绝")
    void 多条考核数据映射同一基座字段_拒绝() {
        SchemeDTO dto = valid();
        dto.setValueMaps(List.of(map("ASSESS_SCORE", "probation_score"),
                map("CERT_RESULT", "probation_score")));
        assertError(dto, "被多条考核数据映射");
    }

    @Test
    @DisplayName("基座字段不在字典内_拒绝")
    void 基座字段不在字典内_拒绝() {
        SchemeDTO dto = valid();
        dto.setValueMaps(List.of(map("ASSESS_SCORE", "not_exists")));
        assertError(dto, "不存在，请从下拉列表选择");
    }

    @Test
    @DisplayName("字典为空时跳过字段存在性校验_只校验唯一性")
    void 字典为空时跳过字段存在性校验() {
        SchemeDTO dto = valid();
        dto.setValueMaps(List.of(map("ASSESS_SCORE", "not_synced_yet")));
        assertTrue(SchemeRuleChecker.check(dto, Map.of()).isEmpty(),
                "字典未同步时不能阻断保存");
    }

    @Test
    @DisplayName("停用评估时仍校验已填节点时间的方向")
    void 停用评估时仍校验已填节点时间的方向() {
        SchemeDTO dto = valid();
        dto.setAssessEnabled(0);
        dto.setStandards(List.of(standard(1, cond("TRAIN_PATH", CompareOperatorEnum.TEXT_EQ, null, "完成"))));
        dto.setValueMaps(null);
        dto.setNodeTimes(List.of(node(NodeTypeEnum.TARGET_CONFIRM, 10, 5)));
        // 节点时间方向仍会校验（隐藏前配置要能回显），但不会因为缺结果确认而报错
        List<String> errors = SchemeRuleChecker.check(dto, FIELDS);
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("目标确认"), errors.toString());
    }

    // ------------------------------------------------------------------

    private void assertError(SchemeDTO dto, String keyword) {
        List<String> errors = SchemeRuleChecker.check(dto, FIELDS);
        assertTrue(errors.stream().anyMatch(item -> item.contains(keyword)),
                "预期包含[" + keyword + "]，实际：" + errors);
    }

    private SchemeDTO valid() {
        SchemeDTO dto = new SchemeDTO();
        dto.setSchemeName("门店员工转正方案");
        dto.setSchemeType(SchemeTypeEnum.PROBATION);
        dto.setPriority(10);
        dto.setApplyDays(5);
        dto.setNavigatorMode(NavigatorModeEnum.AUTO);
        dto.setNavigatorType(NavigatorTypeEnum.DIRECT_LEADER);
        dto.setAssessEnabled(1);
        dto.setTemplateId(100L);
        dto.setAiEvalEnabled(0);
        dto.setScopes(List.of(scope(ScopeTypeEnum.DEPT, "12"),
                scope(ScopeTypeEnum.DEPT_CATEGORY, "10")));
        dto.setNodeTimes(List.of(node(NodeTypeEnum.TARGET_CONFIRM, 0, 10),
                node(NodeTypeEnum.RESULT_CONFIRM, 20, 10)));
        dto.setStandards(List.of(standard(1, cond("ASSESS_SCORE", CompareOperatorEnum.GE, "80"))));
        dto.setValueMaps(List.of(map("ASSESS_SCORE", "probation_score")));
        return dto;
    }

    private SchemeScopeDTO scope(ScopeTypeEnum type, String... values) {
        SchemeScopeDTO dto = new SchemeScopeDTO();
        dto.setScopeType(type);
        dto.setValues(List.of(values));
        return dto;
    }

    private SchemeNodeTimeDTO node(NodeTypeEnum type, int start, int end) {
        SchemeNodeTimeDTO dto = new SchemeNodeTimeDTO();
        dto.setNodeType(type);
        dto.setStartOffset(start);
        dto.setEndOffset(end);
        return dto;
    }

    private SchemeStandardDTO standard(Integer seqNo, SchemeStandardCondDTO... conds) {
        SchemeStandardDTO dto = new SchemeStandardDTO();
        dto.setSeqNo(seqNo);
        dto.setSatisfyMode(SatisfyModeEnum.ALL);
        dto.setConds(List.of(conds));
        return dto;
    }

    private SchemeStandardCondDTO cond(String metricCode, CompareOperatorEnum operator, String threshold) {
        return cond(metricCode, operator, threshold, null);
    }

    private SchemeStandardCondDTO cond(String metricCode, CompareOperatorEnum operator,
                                       String thresholdNum, String thresholdText) {
        SchemeStandardCondDTO dto = new SchemeStandardCondDTO();
        dto.setCondSeq(1);
        dto.setMetricCode(metricCode);
        dto.setOperator(operator);
        dto.setThresholdNum(thresholdNum == null ? null : new BigDecimal(thresholdNum));
        dto.setThresholdText(thresholdText);
        return dto;
    }

    private SchemeValueMapDTO map(String metricCode, String fieldKey) {
        SchemeValueMapDTO dto = new SchemeValueMapDTO();
        dto.setMetricCode(metricCode);
        dto.setBaseFieldKey(fieldKey);
        return dto;
    }
}
