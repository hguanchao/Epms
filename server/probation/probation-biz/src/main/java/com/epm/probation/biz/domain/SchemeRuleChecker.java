package com.epm.probation.biz.domain;

import com.epm.common.core.constant.IntConst;
import com.epm.probation.api.constant.MetricCodeConst;
import com.epm.probation.api.dto.SchemeDTO;
import com.epm.probation.api.dto.SchemeNodeTimeDTO;
import com.epm.probation.api.dto.SchemeScopeDTO;
import com.epm.probation.api.dto.SchemeStandardCondDTO;
import com.epm.probation.api.dto.SchemeStandardDTO;
import com.epm.probation.api.dto.SchemeValueMapDTO;
import com.epm.probation.api.enums.AdminTypeEnum;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.DeptCategoryEnum;
import com.epm.probation.api.enums.NavigatorModeEnum;
import com.epm.probation.api.enums.NavigatorTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.enums.ScopeTypeEnum;
import com.epm.probation.api.enums.TraineeTypeEnum;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 方案保存期校验
 *
 * <p>方案是配置层聚合根，跨字段约束最多：类型与时间、领航员组合、事项与模板、
 * AI 开关与标准、标准与事项联动、传值字段唯一。全部收在这里一次返回【设计 4.13】，
 * 避免逐条中断让 HR 反复提交。
 *
 * <p>纯函数，只有「模板是否存在」「基座字段是否存在」需要查库，由服务层预先查好后传入。
 */
public final class SchemeRuleChecker {

    /**
     * 转正标准条数上限【需求 4.3.5】
     */
    public static final int MAX_STANDARD_COUNT = 10;

    /**
     * 职等下限，对应 L1
     */
    public static final int MIN_JOB_LEVEL = 1;

    /**
     * 职等上限，对应 L14
     */
    public static final int MAX_JOB_LEVEL = 14;

    private SchemeRuleChecker() {
    }

    /**
     * 校验方案配置
     *
     * @param dto            方案入参，调用前应已完成「启用 AI 则强制启用评估」的归一化
     * @param baseFieldNames 基座字段字典（key→名称）；为空表示字典尚未同步，此时跳过存在性校验
     * @return 错误信息；为空表示通过
     */
    public static List<String> check(SchemeDTO dto, Map<String, String> baseFieldNames) {
        List<String> errors = new ArrayList<>();
        checkBasic(dto, errors);
        checkType(dto, errors);
        checkNavigator(dto, errors);
        checkScopes(dto.getScopes(), errors);
        checkNodeTimes(dto, errors);
        checkStandards(dto, errors);
        checkValueMaps(dto.getValueMaps(), baseFieldNames, errors);
        return errors;
    }

    /**
     * 校验基础字段
     *
     * @param dto    入参
     * @param errors 错误收集器
     */
    private static void checkBasic(SchemeDTO dto, List<String> errors) {
        if (dto.getPriority() == null || dto.getPriority() < IntConst.ONE) {
            errors.add("优先级必须是大于0的整数");
        }
        if (dto.getApplyDays() == null || dto.getApplyDays() < IntConst.ONE) {
            errors.add("转正申请时间必须是大于0的天数");
        }
        if (dto.getAiEvalEnabled() != null && IntConst.ONE.equals(dto.getAiEvalEnabled())
                && (dto.getStandards() == null || dto.getStandards().isEmpty())) {
            errors.add("开启 AI 评价时必须设置转正标准");
        }
    }

    /**
     * 校验方案类型与对应字段
     *
     * @param dto    入参
     * @param errors 错误收集器
     */
    private static void checkType(SchemeDTO dto, List<String> errors) {
        if (SchemeTypeEnum.INTERN == dto.getSchemeType()
                && (dto.getPassMonths() == null || dto.getPassMonths() < IntConst.ONE)) {
            errors.add("实习生方案必须填写入职后通过考核期的月数");
        }
    }

    /**
     * 校验领航员组合
     *
     * <p>合法组合：自动匹配 + 直属上级/指定人员；人工分配 + 直属上级/HRBP。
     * 人工分配下的「指定人员」本期置灰禁用【需求 4.3.3】。
     *
     * @param dto    入参
     * @param errors 错误收集器
     */
    private static void checkNavigator(SchemeDTO dto, List<String> errors) {
        NavigatorModeEnum mode = dto.getNavigatorMode();
        NavigatorTypeEnum type = dto.getNavigatorType();
        if (NavigatorModeEnum.AUTO == mode) {
            if (NavigatorTypeEnum.HRBP == type) {
                errors.add("自动匹配的领航员只能选择直属上级或指定人员");
            }
            if (NavigatorTypeEnum.SPECIFIED == type
                    && (dto.getNavigatorId() == null || dto.getNavigatorId().isBlank())) {
                errors.add("领航员选择指定人员时必须指定具体人员");
            }
        } else if (NavigatorModeEnum.MANUAL == mode && NavigatorTypeEnum.SPECIFIED == type) {
            errors.add("人工分配本期不支持指定人员，请选择 HRBP 或直属上级");
        }
    }

    /**
     * 校验适用人群
     *
     * @param scopes 条件列表
     * @param errors 错误收集器
     */
    private static void checkScopes(List<SchemeScopeDTO> scopes, List<String> errors) {
        boolean hasDept = scopes != null && scopes.stream()
                .anyMatch(item -> ScopeTypeEnum.DEPT == item.getScopeType()
                        && item.getValues() != null && !item.getValues().isEmpty());
        if (!hasDept) {
            errors.add("适用人群的部门不能为空");
        }
        if (scopes == null) {
            return;
        }
        for (SchemeScopeDTO scope : scopes) {
            if (scope.getValues() == null) {
                continue;
            }
            for (String value : scope.getValues()) {
                String error = checkScopeValue(scope.getScopeType(), value);
                if (error != null) {
                    errors.add(error);
                }
            }
        }
    }

    /**
     * 校验单个条件取值
     *
     * @param type  条件类型
     * @param value 取值
     * @return 错误信息；合法返回 null
     */
    private static String checkScopeValue(ScopeTypeEnum type, String value) {
        if (type == null || value == null || value.isBlank()) {
            return "适用人群存在空取值";
        }
        if (ScopeTypeEnum.DEPT == type || ScopeTypeEnum.EXCLUDE_DEPT == type || ScopeTypeEnum.POST == type) {
            return null;
        }
        Integer code;
        try {
            code = Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return "适用人群[" + type.getDesc() + "]的取值[" + value + "]不是合法的码值";
        }
        return switch (type) {
            case DEPT_CATEGORY -> DeptCategoryEnum.of(code) == null
                    ? "部门类别[" + value + "]不在 13 项枚举内" : null;
            case JOB_LEVEL -> code < MIN_JOB_LEVEL || code > MAX_JOB_LEVEL
                    ? "职等[" + value + "]超出 L1~L14 范围" : null;
            case ADMIN_TYPE -> AdminTypeEnum.of(code) == null
                    ? "行政人员类别[" + value + "]不合法" : null;
            case TRAINEE_TYPE -> TraineeTypeEnum.of(code) == null
                    ? "管培生类型[" + value + "]不合法" : null;
            default -> null;
        };
    }

    /**
     * 校验节点时间与申请时间
     *
     * @param dto    入参
     * @param errors 错误收集器
     */
    private static void checkNodeTimes(SchemeDTO dto, List<String> errors) {
        List<SchemeNodeTimeDTO> nodeTimes = dto.getNodeTimes();
        boolean enabled = IntConst.ONE.equals(dto.getAssessEnabled());

        if (enabled && (nodeTimes == null || nodeTimes.isEmpty())) {
            errors.add("启用试用期评估后必须配置目标确认与结果确认的时间");
            return;
        }
        if (nodeTimes == null) {
            return;
        }

        Set<NodeTypeEnum> types = new HashSet<>(nodeTimes.size());
        SchemeNodeTimeDTO resultNode = null;
        for (SchemeNodeTimeDTO node : nodeTimes) {
            if (!types.add(node.getNodeType())) {
                errors.add("环节[" + node.getNodeType().getDesc() + "]的时间只能配置一次");
                continue;
            }
            Integer start = node.getStartOffset();
            Integer end = node.getEndOffset();
            if (start == null || end == null || start < IntConst.ZERO || end < IntConst.ZERO) {
                errors.add("环节[" + node.getNodeType().getDesc() + "]的时间必须是0及正整数");
                continue;
            }
            if (NodeTypeEnum.TARGET_CONFIRM == node.getNodeType() && end <= start) {
                errors.add("目标确认的截止时间必须晚于开始时间");
            }
            if (NodeTypeEnum.RESULT_CONFIRM == node.getNodeType()) {
                if (end >= start) {
                    errors.add("结果确认的截止时间必须早于开始时间（按转正日前倒推）");
                }
                resultNode = node;
            }
        }

        if (enabled && !types.contains(NodeTypeEnum.RESULT_CONFIRM)) {
            errors.add("启用试用期评估后必须配置结果确认环节的时间");
        }
        // 申请日 = 预计转正日 − applyDays，结果确认截止日 = 预计转正日 − endOffset；
        // 要求申请日严格晚于截止日，等价于 applyDays < endOffset
        if (resultNode != null && dto.getApplyDays() != null && dto.getApplyDays() >= resultNode.getEndOffset()) {
            errors.add("转正申请时间必须晚于结果确认截止时间（当前申请为转正前 " + dto.getApplyDays()
                    + " 天，结果确认截止为转正前 " + resultNode.getEndOffset() + " 天）");
        }
    }

    /**
     * 校验转正标准
     *
     * @param dto    入参
     * @param errors 错误收集器
     */
    private static void checkStandards(SchemeDTO dto, List<String> errors) {
        List<SchemeStandardDTO> standards = dto.getStandards();
        if (standards == null || standards.isEmpty()) {
            return;
        }
        if (standards.size() > MAX_STANDARD_COUNT) {
            errors.add("转正标准最多" + MAX_STANDARD_COUNT + "条");
        }
        Set<Integer> seqNos = new HashSet<>(standards.size());
        for (SchemeStandardDTO standard : standards) {
            if (standard.getSeqNo() == null || standard.getSeqNo() < IntConst.ONE
                    || standard.getSeqNo() > MAX_STANDARD_COUNT) {
                errors.add("标准序号必须在 1~" + MAX_STANDARD_COUNT + " 之间");
            } else if (!seqNos.add(standard.getSeqNo())) {
                errors.add("标准序号重复：" + standard.getSeqNo());
            }
            if (standard.getConds() == null || standard.getConds().isEmpty()) {
                errors.add("标准" + standard.getSeqNo() + "至少需要一个条件");
                continue;
            }
            Set<Integer> condSeqs = new HashSet<>(standard.getConds().size());
            for (SchemeStandardCondDTO cond : standard.getConds()) {
                if (!condSeqs.add(cond.getCondSeq())) {
                    errors.add("标准" + standard.getSeqNo() + "的条件序号重复：" + cond.getCondSeq());
                }
                CompareOperatorEnum operator = cond.getOperator();
                if (operator != null && operator.isNumeric() && cond.getThresholdNum() == null) {
                    errors.add("条件[" + cond.getMetricCode() + "]缺少数值阈值");
                }
                if (operator != null && !operator.isNumeric()
                        && (cond.getThresholdText() == null || cond.getThresholdText().isBlank())) {
                    errors.add("条件[" + cond.getMetricCode() + "]缺少文本条件值");
                }
                // 事项联动：引用「试用期评估得分」必须启用评估事项，否则该数据永远不会有值
                if (MetricCodeConst.ASSESS_SCORE.equals(cond.getMetricCode())
                        && !IntConst.ONE.equals(dto.getAssessEnabled())) {
                    errors.add("请设置试用期评估事项");
                }
            }
        }
    }

    /**
     * 校验流程传值映射
     *
     * @param valueMaps      映射列表
     * @param baseFieldNames 基座字段字典
     * @param errors         错误收集器
     */
    private static void checkValueMaps(List<SchemeValueMapDTO> valueMaps,
                                       Map<String, String> baseFieldNames, List<String> errors) {
        if (valueMaps == null || valueMaps.isEmpty()) {
            return;
        }
        Set<String> metricCodes = new HashSet<>(valueMaps.size());
        Set<String> fieldKeys = new HashSet<>(valueMaps.size());
        for (SchemeValueMapDTO item : valueMaps) {
            if (!metricCodes.add(item.getMetricCode())) {
                errors.add("考核数据[" + item.getMetricCode() + "]被重复映射");
            }
            if (!fieldKeys.add(item.getBaseFieldKey())) {
                errors.add("基座字段[" + item.getBaseFieldKey() + "]被多条考核数据映射");
            }
            // 字典为空说明基座字段尚未同步（QD-26），此时只校验唯一性，不阻断保存
            if (!baseFieldNames.isEmpty() && !baseFieldNames.containsKey(item.getBaseFieldKey())) {
                errors.add("基座字段[" + item.getBaseFieldKey() + "]不存在，请从下拉列表选择");
            }
        }
    }
}
