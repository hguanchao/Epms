package com.epm.probation.biz.adapter;

import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.api.dto.query.MetricDetailQuery;
import com.epm.probation.api.vo.MetricColumnVO;
import com.epm.probation.api.vo.MetricDetailVO;
import com.epm.probation.biz.service.IMetricDetailService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 考核数据明细导出：列随方案动态生成
 */
@AllArgsConstructor
@Component
public class MetricDetailExportProvider implements IExportDataProvider {

    private static final List<String> BASE_HEADERS = List.of(
            "数据ID", "姓名", "部门", "预计转正日期", "流程状态", "考核数据校验");

    private final IMetricDetailService detailService;

    @Override
    public String type() {
        return "ASSESSMENT_DETAIL";
    }

    @Override
    public List<String> headers(String queryJson) {
        MetricDetailQuery query = parse(queryJson);
        List<String> headers = new ArrayList<>(BASE_HEADERS);
        for (MetricColumnVO column : detailService.columns(query.getSchemeId())) {
            headers.add(column.getMetricName());
        }
        return headers;
    }

    @Override
    public List<List<Object>> rows(String queryJson, int maxRows) {
        MetricDetailQuery query = parse(queryJson);
        List<MetricColumnVO> columns = detailService.columns(query.getSchemeId());
        List<List<Object>> rows = new ArrayList<>();
        // 多取一行用于判定超限
        for (MetricDetailVO item : detailService.listAll(query, maxRows + 1)) {
            List<Object> row = new ArrayList<>(List.of(item.getDataId(), item.getEmpName(), item.getDeptName(),
                    item.getExpectedRegularDate(), item.getFlowStatus(), item.getVerifyStatus()));
            for (MetricColumnVO column : columns) {
                row.add(item.getValues().get(column.getMetricCode()));
            }
            rows.add(row);
        }
        return rows;
    }

    private MetricDetailQuery parse(String queryJson) {
        MetricDetailQuery query = JsonUtil.toBean(queryJson, MetricDetailQuery.class);
        if (query == null || query.getSchemeId() == null) {
            throw new IllegalArgumentException("请先选择试用期方案");
        }
        return query;
    }
}
