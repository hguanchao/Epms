package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.JsonUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.dto.ai.AiCallResult;
import com.epm.probation.api.dto.ai.AiSummaryContent;
import com.epm.probation.api.dto.ai.AiSummaryPayload;
import com.epm.probation.api.entity.EmpAiSummary;
import com.epm.probation.api.entity.EmpAssessment;
import com.epm.probation.api.entity.EmpItem;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.EmpStandardState;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AiFailReasonEnum;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.AiSummaryStatusEnum;
import com.epm.probation.api.enums.StandardAchieveEnum;
import com.epm.probation.api.vo.SchemeStandardVO;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.api.vo.TemplateMetricVO;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.adapter.IAiSummaryGateway;
import com.epm.probation.biz.config.AiProperties;
import com.epm.probation.biz.domain.AiContentValidator;
import com.epm.probation.biz.domain.AiFallbackBuilder;
import com.epm.probation.biz.mapper.EmpAiSummaryMapper;
import com.epm.probation.biz.mapper.EmpAssessmentMapper;
import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.service.IAiSummaryService;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IMetricDictService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.ITemplateService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI 总结服务实现【设计 4.9】
 *
 * <p>编排顺序：开关判定 → 组装四部分 → 调用模型 → 内容校验 → 落库；任一步失败
 * 都用规则兜底并落「总结失败 + 原因」，不抛异常、不改 flow_status、不重试。
 * 组装数据读取失败也单独兜底——本地数据都读不到时输出空内容，但仍保留失败原因。
 */
@Slf4j
@AllArgsConstructor
@Service
public class AiSummaryServiceImpl implements IAiSummaryService {

    private static final int SOURCE_MODEL = 1;
    private static final int SOURCE_FALLBACK = 2;
    private static final String SYSTEM_PROMPT_PATH_TEMPLATE = "prompts/ai-summary/system-%s.st";

    private final IEmployeeService employeeService;
    private final ISchemeService schemeService;
    private final ITemplateService templateService;
    private final IAssessmentService assessmentService;
    private final IMetricDictService metricDictService;
    private final IAiSummaryGateway aiGateway;
    private final AiProperties properties;
    private final EmpAiSummaryMapper summaryMapper;
    private final EmpAssessmentMapper assessmentMapper;
    private final EmpItemMapper itemMapper;
    private final EmpKeyMetricMapper keyMetricMapper;
    private final EmpMetricResultMapper metricResultMapper;
    private final EmpStandardStateMapper standardStateMapper;

    @Override
    public String summarize(String dataId) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (employee == null) {
            return null;
        }
        AiResultEnum aiResult = AiResultEnum.of(employee.getAiResult());

        // 关闭配置或评估结果为「不涉及」：不计总结，直接落不涉及
        if (!properties.isEnabled() || aiResult == AiResultEnum.NOT_REQUIRED) {
            save(dataId, AiSummaryStatusEnum.NOT_REQUIRED, null, null, SOURCE_FALLBACK,
                    null, null, null, null, null);
            employeeService.markAiSummary(dataId, AiSummaryStatusEnum.NOT_REQUIRED.getCode(), null);
            return null;
        }

        long start = System.currentTimeMillis();
        AiSummaryPayload payload = null;
        AiFailReasonEnum failReason = null;
        AiSummaryContent content = null;
        AiCallResult call = null;
        try {
            payload = buildPayload(employee);
            String systemPrompt = loadSystemPrompt();
            call = aiGateway.summarize(systemPrompt, JsonUtil.toJson(payload));
            if (!call.succeeded()) {
                failReason = AiFailReasonEnum.of(call.failReason());
            } else {
                try {
                    content = JsonUtil.toBean(call.content(), AiSummaryContent.class);
                } catch (Exception e) {
                    failReason = AiFailReasonEnum.INVALID_CONTENT;
                }
                String invalid = content == null ? "模型输出无法解析"
                        : AiContentValidator.validate(content, aiResult);
                if (invalid != null) {
                    log.warn("AI 总结内容校验失败 dataId={} reason={}", dataId, invalid);
                    failReason = AiFailReasonEnum.INVALID_CONTENT;
                    content = null;
                }
            }
        } catch (Exception e) {
            // 组装/读取失败：归传输异常，不向上抛
            log.warn("AI 总结数据组装失败 dataId={}", dataId, e);
            failReason = AiFailReasonEnum.DATA_TRANSFER;
        }

        String text;
        int source;
        if (content != null) {
            text = toText(content);
            source = SOURCE_MODEL;
        } else {
            // 兜底：本地数据不可读时 build 内部会退化为空段，也不会抛
            text = AiFallbackBuilder.build(payload, readCalculation(dataId), aiResult);
            source = SOURCE_FALLBACK;
            if (failReason == null) {
                failReason = AiFailReasonEnum.MODEL_UNAVAILABLE;
            }
        }
        int costMs = (int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE);
        save(dataId, content == null ? AiSummaryStatusEnum.FAILED : AiSummaryStatusEnum.SUMMARIZED,
                failReason == null ? null : failReason.getCode(), text, source,
                properties.getModelCode(), properties.getPromptVersion(),
                call == null ? null : call.promptTokens(),
                call == null ? null : call.completionTokens(), costMs);
        employeeService.markAiSummary(dataId,
                content == null ? AiSummaryStatusEnum.FAILED.getCode() : AiSummaryStatusEnum.SUMMARIZED.getCode(),
                failReason == null ? null : failReason.getCode());
        return text;
    }

    /**
     * 组装四部分数据
     *
     * @param employee 员工
     * @return Prompt 载荷
     */
    private AiSummaryPayload buildPayload(Employee employee) {
        AiSummaryPayload payload = new AiSummaryPayload();
        AiSummaryPayload.EmployeeInfo info = new AiSummaryPayload.EmployeeInfo();
        info.setName(employee.getEmpName());
        info.setDeptName(employee.getDeptName());
        info.setDeptCategory(employee.getDeptCategory());
        info.setPosition(employee.getPositionName());
        payload.setEmployeeInfo(info);

        List<EmpMetricValue> values = assessmentService.values(employee.getDataId());
        Map<String, EmpMetricValue> valueMap = values.stream()
                .collect(Collectors.toMap(EmpMetricValue::getMetricCode, Function.identity(), (a, b) -> a));
        Map<String, String> dictNames = metricDictService.nameMap(valueMap.keySet());

        payload.setEvaluation(buildEvaluation(employee, valueMap, dictNames));
        payload.setKeyMetrics(buildKeyMetrics(employee, valueMap, dictNames));
        payload.setPromotionStandards(buildStandards(employee));
        return payload;
    }

    /**
     * 组装评估数据与得分详情
     */
    private AiSummaryPayload.Evaluation buildEvaluation(Employee employee,
                                                        Map<String, EmpMetricValue> valueMap,
                                                        Map<String, String> dictNames) {
        AiSummaryPayload.Evaluation evaluation = new AiSummaryPayload.Evaluation();
        AssessmentCalculation calculation = readCalculation(employee.getDataId());
        evaluation.setTotalScore(calculation == null ? null : calculation.getFinalScore().toPlainString());

        EmpItem item = itemMapper.selectOne(Wrappers.<EmpItem>lambdaQuery()
                .eq(EmpItem::getDataId, employee.getDataId())
                .eq(EmpItem::getItemType, 2)
                .last("LIMIT 1"));
        if (item == null || item.getTemplateId() == null) {
            return evaluation;
        }
        TemplateVO template = templateService.detail(item.getTemplateId());
        if (template == null || CollUtil.isEmpty(template.getMetrics())) {
            return evaluation;
        }
        evaluation.setScoreRule(template.getMetrics().stream()
                .map(TemplateMetricVO::getStandardText)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining("；")));

        Map<Long, EmpMetricResult> resultMap = metricResultMapper.selectList(
                        Wrappers.<EmpMetricResult>lambdaQuery()
                                .eq(EmpMetricResult::getDataId, employee.getDataId()))
                .stream().collect(Collectors.toMap(EmpMetricResult::getMetricId, Function.identity(), (a, b) -> a));
        List<AiSummaryPayload.Item> items = new ArrayList<>();
        for (TemplateMetricVO metric : template.getMetrics()) {
            if (metric == null) {
                continue;
            }
            EmpMetricResult result = resultMap.get(metric.getMetricId());
            AiSummaryPayload.Item row = new AiSummaryPayload.Item();
            row.setType(metric.getMetricType() == null ? null : metric.getMetricType().name());
            row.setName(metric.getMetricName());
            row.setDescription(metric.getMetricDesc());
            row.setDimension(metric.getCategoryName());
            row.setWeight(metric.getWeight() == null ? null : metric.getWeight().toPlainString());
            row.setScore(result == null || result.getHitScore() == null
                    ? null : result.getHitScore().toPlainString());
            row.setStandard(metric.getStandardText());
            // 改进建议取指标配置字段，未配置取 null，不编造
            row.setImprovementSuggestion(null);
            items.add(row);
        }
        evaluation.setItems(items);
        return evaluation;
    }

    /**
     * 按分类组装关键数据（未推送分类不呈现）
     *
     * <p>分类来自 40 项口径字典的 {@code category}，代码侧不硬编码分类对应的编码集合（QD-22）。
     */
    private Map<String, List<AiSummaryPayload.MetricItem>> buildKeyMetrics(
            Employee employee, Map<String, EmpMetricValue> valueMap, Map<String, String> dictNames) {
        List<EmpKeyMetric> keys = keyMetricMapper.selectList(Wrappers.<EmpKeyMetric>lambdaQuery()
                .eq(EmpKeyMetric::getDataId, employee.getDataId())
                .orderByAsc(EmpKeyMetric::getSortNo));
        if (CollUtil.isEmpty(keys)) {
            return new LinkedHashMap<>();
        }
        List<com.epm.probation.api.entity.MetricDict> dicts = metricDictService.listByCodes(valueMap.keySet());
        Map<String, String> categories = dicts.stream()
                .filter(d -> StrUtil.isNotBlank(d.getCategory()))
                .collect(Collectors.toMap(com.epm.probation.api.entity.MetricDict::getMetricCode,
                        com.epm.probation.api.entity.MetricDict::getCategory, (a, b) -> a));

        Map<String, List<AiSummaryPayload.MetricItem>> grouped = new LinkedHashMap<>();
        for (EmpKeyMetric key : keys) {
            String category = categories.get(key.getMetricCode());
            if (StrUtil.isBlank(category)) {
                // 字典未导入或分类为空：整体不呈现，不编造分类
                continue;
            }
            EmpMetricValue value = valueMap.get(key.getMetricCode());
            AiSummaryPayload.MetricItem item = new AiSummaryPayload.MetricItem();
            item.setName(dictNames.getOrDefault(key.getMetricCode(), key.getMetricCode()));
            item.setDescription(key.getMetricCode());
            item.setValue(display(value));
            if (item.getValue() == null) {
                // 未推送的值不呈现，避免 Prompt 里出现空占位
                continue;
            }
            grouped.computeIfAbsent(category, k -> new ArrayList<>()).add(item);
        }
        grouped.values().removeIf(List::isEmpty);
        return grouped;
    }

    /**
     * 组装转正标准与达成状态
     */
    private List<AiSummaryPayload.StandardItem> buildStandards(Employee employee) {
        SchemeVO scheme = schemeService.detail(employee.getSchemeId());
        if (scheme == null || CollUtil.isEmpty(scheme.getStandards())) {
            return List.of();
        }
        Map<Long, EmpStandardState> states = standardStateMapper.selectList(
                        Wrappers.<EmpStandardState>lambdaQuery()
                                .eq(EmpStandardState::getDataId, employee.getDataId()))
                .stream().collect(Collectors.toMap(EmpStandardState::getStandardId, Function.identity(), (a, b) -> a));
        List<AiSummaryPayload.StandardItem> result = new ArrayList<>();
        for (SchemeStandardVO standard : scheme.getStandards().stream()
                .sorted(Comparator.comparing(SchemeStandardVO::getSeqNo,
                        Comparator.nullsLast(Comparator.naturalOrder()))).toList()) {
            AiSummaryPayload.StandardItem item = new AiSummaryPayload.StandardItem();
            item.setStandard(standard.getStandardText());
            EmpStandardState state = states.get(standard.getId());
            StandardAchieveEnum achieve = state == null ? null : StandardAchieveEnum.of(state.getAchieveStatus());
            item.setAchieved(achieve == null ? "待判定" : achieve.getDesc());
            result.add(item);
        }
        return result;
    }

    /**
     * 读取汇算结果
     */
    private AssessmentCalculation readCalculation(String dataId) {
        EmpAssessment row = assessmentMapper.selectOne(Wrappers.<EmpAssessment>lambdaQuery()
                .eq(EmpAssessment::getDataId, dataId)
                .last("LIMIT 1"));
        if (row == null) {
            return null;
        }
        AssessmentCalculation calculation = new AssessmentCalculation();
        calculation.setFinalScore(row.getFinalScore());
        calculation.setEvalScore(row.getEvalScore());
        calculation.setBonusScore(row.getBonusScore());
        calculation.setDeductScore(row.getDeductScore());
        return calculation;
    }

    /**
     * 考核数据展示值
     */
    private String display(EmpMetricValue value) {
        if (value == null || !ObjUtil.equals(value.getHasValue(), 1)) {
            return null;
        }
        if (StrUtil.isNotBlank(value.getTextValue())) {
            return value.getTextValue();
        }
        return value.getNumValue() == null ? null : value.getNumValue().toPlainString();
    }

    /**
     * 模型输出转全文
     *
     * <p>内容按「综合评价 / 关键数据摘要 / 优势表现 / 待改进项」四段展示，
     * 便于前端直接渲染与人工核查；原始 JSON 不落库。
     *
     * @param content 模型输出
     * @return 可读全文
     */
    private String toText(AiSummaryContent content) {
        StringBuilder sb = new StringBuilder();
        sb.append("综合评价：").append(content.getOverallComment()).append("\n");
        if (CollUtil.isNotEmpty(content.getKeyMetricSummary())) {
            sb.append("关键数据摘要：").append(String.join("；", content.getKeyMetricSummary())).append("\n");
        }
        if (CollUtil.isNotEmpty(content.getStrengths())) {
            sb.append("优势表现：").append(String.join("；", content.getStrengths())).append("\n");
        }
        if (CollUtil.isNotEmpty(content.getImprovements())) {
            sb.append("待改进项：").append(String.join("；", content.getImprovements()));
        }
        return sb.toString();
    }

    /**
     * 读取外置 Prompt 模板
     */
    private String loadSystemPrompt() {
        String path = String.format(SYSTEM_PROMPT_PATH_TEMPLATE, properties.getPromptVersion());
        try (var stream = new ClassPathResource(path).getInputStream()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("AI Prompt 模板读取失败：" + path, e);
        }
    }

    /**
     * 覆盖写总结结果
     */
    private void save(String dataId, AiSummaryStatusEnum status, Integer failReason, String content,
                      int source, String modelCode, String promptVersion,
                      Integer promptTokens, Integer completionTokens, Integer costMs) {
        EmpAiSummary row = new EmpAiSummary();
        row.setId(IdWorker.getId());
        row.setDataId(dataId);
        row.setSummaryStatus(status.getCode());
        row.setFailReason(failReason);
        row.setContent(content);
        row.setContentSource(source);
        row.setModelCode(modelCode);
        row.setPromptVersion(promptVersion);
        row.setPromptTokens(promptTokens);
        row.setCompletionTokens(completionTokens);
        row.setCostMs(costMs);
        try {
            summaryMapper.upsert(row);
        } catch (Exception e) {
            log.warn("AI 总结结果落库失败 dataId={}", dataId, e);
        }
    }
}
