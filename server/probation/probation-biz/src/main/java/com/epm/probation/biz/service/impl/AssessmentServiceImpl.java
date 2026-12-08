package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.DateUtil;
import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.entity.EmpAssessment;
import com.epm.probation.api.entity.EmpItem;
import com.epm.probation.api.entity.EmpMetricResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.api.enums.ItemTypeEnum;
import com.epm.probation.api.vo.TemplateMetricVO;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.domain.ScoreCalculator;
import com.epm.probation.biz.mapper.EmpAssessmentMapper;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmpItemService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.ITemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 试用期评估汇算实现
 *
 * <p>只读模板版本行：模板与指标的版本 id 在方案匹配时已钉进 {@code ep_emp_item.template_id}
 * 和得分位，配置改版不会改变已匹配员工的分数口径【需求 5.1】。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssessmentServiceImpl implements IAssessmentService {

    private final IEmployeeService employeeService;

    private final IEmpItemService empItemService;

    private final ITemplateService templateService;

    private final EmpMetricValueMapper metricValueMapper;

    private final EmpMetricResultMapper metricResultMapper;

    private final EmpAssessmentMapper assessmentMapper;

    /**
     * 模板详情缓存上限
     */
    private static final int TEMPLATE_CACHE_LIMIT = 500;

    /**
     * 模板详情缓存
     *
     * <p>模板版本行按 id 不可变——发新版是新增一行，旧行不再改动——所以按 id 缓存不需要失效。
     * 汇算任务逐员工调用，一次 detail 要查模板、分类、环节、指标、规则、条件、字典共 7 次库，
     * 缓存后整批共享同一次查询。
     *
     * <p>只在汇算内部缓存，不外溢到通用查询：模板 VO 一旦被别的调用方改动，
     * 影响面会扩散到所有共享同一版本的用户。
     */
    private final Map<Long, TemplateVO> templateCache = new ConcurrentHashMap<>();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssessmentCalculation calculate(String dataId, Integer calcSource) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (employee == null) {
            return null;
        }
        EmpItem item = empItemService.getOne(Wrappers.<EmpItem>lambdaQuery()
                .eq(EmpItem::getDataId, dataId)
                .eq(EmpItem::getItemType, ItemTypeEnum.ASSESSMENT.getCode()));
        if (item == null || item.getTemplateId() == null) {
            // 未设评估事项：跳过指标校验与汇算，不做「零分」这种会误导转正判定的数据
            return null;
        }
        TemplateVO template = loadTemplate(item.getTemplateId());
        if (template == null || CollUtil.isEmpty(template.getMetrics())) {
            log.warn("模板没有指标，跳过汇算，dataId={}，templateId={}", dataId, item.getTemplateId());
            return null;
        }

        Map<String, EmpMetricValue> values = metricValueMapper.selectList(
                        Wrappers.<EmpMetricValue>lambdaQuery().eq(EmpMetricValue::getDataId, dataId))
                .stream().collect(Collectors.toMap(EmpMetricValue::getMetricCode, Function.identity()));
        AssessmentCalculation calculation = ScoreCalculator.calculate(template.getMetrics(), values);

        saveHits(dataId, template.getMetrics(), calculation.getHits());
        saveSummary(dataId, calculation, calcSource);
        employeeService.markScored(dataId, calculation.getFinalScore());
        return calculation;
    }

    /**
     * 取模板详情，优先命中缓存
     *
     * @param templateId 模板版本行id
     * @return 模板详情
     */
    private TemplateVO loadTemplate(Long templateId) {
        TemplateVO cached = templateCache.get(templateId);
        if (cached != null) {
            return cached;
        }
        TemplateVO template = templateService.detail(templateId);
        if (template != null) {
            if (templateCache.size() >= TEMPLATE_CACHE_LIMIT) {
                // 版本行不可变，淘汰任何一条都不影响正确性，整表清空比维护 LRU 简单
                templateCache.clear();
            }
            templateCache.put(templateId, template);
        }
        return template;
    }

    /**
     * 覆盖写指标得分位
     *
     * <p>命中规则序号为 null（未命中）时必须显式写 null；用实体更新会被 NOT_NULL
     * 策略跳过，留下上一次的旧序号，看起来像「这次命中了旧规则」。
     *
     * <p>改用唯一键 upsert：一条语句覆盖整套指标，不必先查已有行再逐行 update/insert。
     *
     * @param dataId  数据ID
     * @param metrics 模板指标
     * @param hits    命中结果
     */
    private void saveHits(String dataId, List<TemplateMetricVO> metrics,
                          List<AssessmentCalculation.MetricHit> hits) {
        if (hits == null || hits.isEmpty()) {
            return;
        }
        Map<Long, Integer> sortNos = metrics.stream()
                .collect(Collectors.toMap(TemplateMetricVO::getMetricId,
                        metric -> metric.getSortNo() == null ? IntConst.ZERO : metric.getSortNo(),
                        (a, b) -> a));
        List<EmpMetricResult> rows = new ArrayList<>(hits.size());
        for (AssessmentCalculation.MetricHit hit : hits) {
            EmpMetricResult row = new EmpMetricResult();
            row.setId(IdWorker.getId());
            row.setDataId(dataId);
            row.setMetricId(hit.metricId());
            row.setSortNo(sortNos.getOrDefault(hit.metricId(), IntConst.ZERO));
            row.setHitScore(BigDecimal.valueOf(hit.hitScore()));
            row.setHitRuleSeq(hit.hitRuleSeq());
            rows.add(row);
        }
        // 命中项已覆盖模板全部指标，历史缺行的兜底也由同一条 upsert 完成
        metricResultMapper.upsertBatch(rows);
    }

    /**
     * 覆盖写汇算汇总
     *
     * @param dataId     数据ID
     * @param calculation 汇算结果
     * @param calcSource  触发来源
     */
    private void saveSummary(String dataId, AssessmentCalculation calculation, Integer calcSource) {
        EmpAssessment assessment = new EmpAssessment();
        assessment.setId(IdWorker.getId());
        assessment.setDataId(dataId);
        assessment.setEvalScore(calculation.getEvalScore());
        assessment.setBonusScore(calculation.getBonusScore());
        assessment.setDeductScore(calculation.getDeductScore());
        assessment.setFinalScore(calculation.getFinalScore());
        assessment.setCalcTime(DateUtil.now());
        assessment.setCalcSource(calcSource == null ? CalcSourceEnum.NODE_COMPLETE.getCode() : calcSource);
        assessmentMapper.upsert(assessment);
    }

    @Override
    public List<EmpMetricValue> values(String dataId) {
        return metricValueMapper.selectList(Wrappers.<EmpMetricValue>lambdaQuery()
                .eq(EmpMetricValue::getDataId, dataId));
    }
}
