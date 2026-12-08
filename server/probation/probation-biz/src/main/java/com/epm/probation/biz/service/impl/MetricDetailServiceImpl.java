package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.CollUtil;
import com.epm.probation.api.dto.query.MetricDetailQuery;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.vo.MetricColumnVO;
import com.epm.probation.api.vo.MetricDetailPageVO;
import com.epm.probation.api.vo.MetricDetailVO;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.mapper.MetricDetailMapper;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IMetricDetailService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 考核数据明细实现
 *
 * <p>动态列从方案下员工已固化的关键数据集合反查，行数据按 data_id 一次取回后在内存透视，
 * 不做数据库 PIVOT【设计 ADR】。
 */
@AllArgsConstructor
@Service
public class MetricDetailServiceImpl implements IMetricDetailService {

    private static final int MAX_PAGE_SIZE = 200;

    private final MetricDetailMapper detailMapper;

    private final EmpMetricValueMapper valueMapper;

    private final IEmployeeDataScopeService dataScopeService;

    @Override
    public MetricDetailPageVO page(MetricDetailQuery query) {
        MetricDetailQuery normalized = normalize(query);
        List<String> deptIds = dataScopeService.visibleDeptIds();
        IPage<MetricDetailVO> page = detailMapper.selectPage(
                new Page<>(normalized.getPageNo(), normalized.getPageSize()), normalized, deptIds);
        fillValues(page.getRecords());

        MetricDetailPageVO result = new MetricDetailPageVO();
        result.setColumns(columns(normalized.getSchemeId()));
        result.setRows(page.getRecords());
        result.setTotal(page.getTotal());
        result.setPageNo(normalized.getPageNo());
        result.setPageSize(normalized.getPageSize());
        return result;
    }

    @Override
    public List<MetricColumnVO> columns(Long schemeId) {
        requireScheme(schemeId);
        return detailMapper.selectColumns(schemeId);
    }

    @Override
    public List<MetricDetailVO> listAll(MetricDetailQuery query, int limit) {
        MetricDetailQuery normalized = normalize(query);
        List<MetricDetailVO> rows = detailMapper.selectAll(normalized, dataScopeService.visibleDeptIds(), limit);
        fillValues(rows);
        return rows;
    }

    private MetricDetailQuery normalize(MetricDetailQuery query) {
        if (query == null) {
            throw new ServiceException("请先选择试用期方案");
        }
        requireScheme(query.getSchemeId());
        if (query.getTab() == null) {
            query.setTab(1);
        }
        if (query.getPageNo() == null || query.getPageNo() < 1) {
            query.setPageNo(1);
        }
        if (query.getPageSize() == null || query.getPageSize() < 1) {
            query.setPageSize(30);
        }
        if (query.getPageSize() > MAX_PAGE_SIZE) {
            query.setPageSize(MAX_PAGE_SIZE);
        }
        return query;
    }

    private void requireScheme(Long schemeId) {
        if (schemeId == null) {
            throw new ServiceException("请先选择试用期方案");
        }
    }

    /**
     * 按 data_id 一次取回考核值，在内存里透视成 Map
     */
    private void fillValues(List<MetricDetailVO> rows) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        List<String> dataIds = rows.stream().map(MetricDetailVO::getDataId).toList();
        List<EmpMetricValue> values = valueMapper.selectList(Wrappers.<EmpMetricValue>lambdaQuery()
                .in(EmpMetricValue::getDataId, dataIds));
        Map<String, Map<String, Object>> byData = new LinkedHashMap<>();
        for (EmpMetricValue value : values) {
            Object display = IntConst.ONE.equals(value.getHasValue())
                    ? (value.getNumValue() == null ? value.getTextValue()
                    : value.getNumValue().toPlainString()) : null;
            byData.computeIfAbsent(value.getDataId(), key -> new LinkedHashMap<>())
                    .put(value.getMetricCode(), display);
        }
        for (MetricDetailVO row : rows) {
            Map<String, Object> source = byData.get(row.getDataId());
            row.setValues(source == null ? new LinkedHashMap<>() : new LinkedHashMap<>(source));
        }
    }
}
