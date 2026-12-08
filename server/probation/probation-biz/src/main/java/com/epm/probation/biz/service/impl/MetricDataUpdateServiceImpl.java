package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.MetricFetchValue;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.MetricDict;
import com.epm.probation.biz.adapter.IMetricSourceAdapter;
import com.epm.probation.biz.domain.MetricFreezePolicy;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.service.IMetricDataUpdateService;
import com.epm.probation.biz.service.IMetricDictService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考核数据更新实现
 *
 * <p>没有适配器命中时什么也不写：上游接口未定稿（QD-29）的情况下造零值会让
 * 完整性校验误判为「数据齐全但都是 0」，比保持空值危险得多。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricDataUpdateServiceImpl implements IMetricDataUpdateService {

    /**
     * 单次 upsert 行数上限【设计 4.4.3】
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 剔除名单命中时写入的固定文本
     */
    private static final String EXCLUDED_TEXT = "不考核";

    /**
     * 同步来源
     */
    private static final int VALUE_SOURCE_SYNC = 1;

    private final EmpKeyMetricMapper keyMetricMapper;

    private final IMetricDictService metricDictService;

    private final EmpMetricValueMapper valueMapper;

    /**
     * 用 ObjectProvider 而不是直接注入 List：上游适配器尚未实现，空集合在构造器注入时
     * 会被当成找不到 Bean，任务根本起不来。
     */
    private final ObjectProvider<IMetricSourceAdapter> adapterProvider;

    @Override
    public int update(Collection<Employee> employees) {
        if (CollUtil.isEmpty(employees)) {
            return 0;
        }
        List<String> dataIds = employees.stream().map(Employee::getDataId).filter(StrUtil::isNotBlank).toList();
        if (dataIds.isEmpty()) {
            return 0;
        }
        List<EmpKeyMetric> keyMetrics = keyMetricMapper.selectList(Wrappers.<EmpKeyMetric>lambdaQuery()
                .in(EmpKeyMetric::getDataId, dataIds)
                .orderByAsc(EmpKeyMetric::getDataId, EmpKeyMetric::getSortNo));
        if (keyMetrics.isEmpty()) {
            return 0;
        }

        Map<String, List<EmpKeyMetric>> byDataId = keyMetrics.stream()
                .collect(Collectors.groupingBy(EmpKeyMetric::getDataId, LinkedHashMap::new, Collectors.toList()));
        Set<String> codes = keyMetrics.stream().map(EmpKeyMetric::getMetricCode)
                .filter(StrUtil::isNotBlank).collect(Collectors.toSet());
        Map<String, MetricDict> dicts = metricDictService.listByCodes(codes).stream()
                .collect(Collectors.toMap(MetricDict::getMetricCode, Function.identity(), (a, b) -> a));
        List<IMetricSourceAdapter> adapters = adapterProvider.orderedStream().toList();
        Map<String, Employee> employeeMap = employees.stream()
                .collect(Collectors.toMap(Employee::getDataId, Function.identity(), (a, b) -> a));

        List<EmpMetricValue> rows = new ArrayList<>();
        Set<String> missingDicts = new HashSet<>();
        for (Map.Entry<String, List<EmpKeyMetric>> entry : byDataId.entrySet()) {
            Employee employee = employeeMap.get(entry.getKey());
            if (employee == null) {
                continue;
            }
            for (EmpKeyMetric keyMetric : entry.getValue()) {
                EmpMetricValue row = buildRow(employee, keyMetric, dicts, adapters, missingDicts);
                if (row != null) {
                    rows.add(row);
                }
            }
        }
        missingDicts.forEach(code -> log.warn("考核数据字典未导入，跳过取数，metricCode={}", code));
        return flush(rows);
    }

    /**
     * 构造一条待写入数据
     *
     * @param employee    员工主档
     * @param keyMetric   关键数据引用
     * @param dicts       字典
     * @param adapters    取数适配器
     * @param missingDicts 缺失字典编码（用于汇总告警）
     * @return 待写入数据；应跳过时返回 null
     */
    private EmpMetricValue buildRow(Employee employee, EmpKeyMetric keyMetric,
                                    Map<String, MetricDict> dicts, List<IMetricSourceAdapter> adapters,
                                    Set<String> missingDicts) {
        if (MetricFreezePolicy.isFrozen(employee.getFinalScore(), keyMetric.getSourceTypes())) {
            // 已出分且被指标计分引用：分数已锁定，再更新会让展示分与得分位对不上
            return null;
        }
        MetricDict dict = dicts.get(keyMetric.getMetricCode());
        if (dict == null) {
            missingDicts.add(keyMetric.getMetricCode());
            return null;
        }
        EmpMetricValue row = newRow(employee.getDataId(), dict.getMetricCode());
        for (IMetricSourceAdapter adapter : adapters) {
            if (adapter.supports(dict) && adapter.excluded(employee, dict)) {
                row.setTextValue(EXCLUDED_TEXT);
                row.setHasValue(IntConst.ONE);
                return row;
            }
        }
        MetricFetchValue fetched = null;
        for (IMetricSourceAdapter adapter : adapters) {
            if (adapter.supports(dict)) {
                fetched = adapter.fetch(employee, dict);
                break;
            }
        }
        if (fetched == null || !fetched.present()) {
            // 上游当日未返回：保留原值，不能写空
            return null;
        }
        row.setNumValue(fetched.numValue());
        row.setTextValue(fetched.textValue());
        row.setDataPeriod(fetched.dataPeriod());
        boolean hasValue = fetched.numValue() != null || StrUtil.isNotBlank(fetched.textValue());
        row.setHasValue(hasValue ? IntConst.ONE : IntConst.ZERO);
        return row;
    }

    /**
     * 构造数据行骨架
     *
     * @param dataId     数据ID
     * @param metricCode 数据编码
     * @return 数据行
     */
    private EmpMetricValue newRow(String dataId, String metricCode) {
        EmpMetricValue row = new EmpMetricValue();
        row.setId(IdWorker.getId());
        row.setDataId(dataId);
        row.setMetricCode(metricCode);
        row.setValueSource(VALUE_SOURCE_SYNC);
        return row;
    }

    /**
     * 分批写入
     *
     * @param rows 待写入数据
     * @return 实际写入行数
     */
    private int flush(List<EmpMetricValue> rows) {
        int written = 0;
        for (int from = 0; from < rows.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, rows.size());
            written += valueMapper.upsertBatch(rows.subList(from, to));
        }
        return written;
    }
}
