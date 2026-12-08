package com.epm.probation.biz.service;

import com.epm.probation.api.dto.query.MetricDetailQuery;
import com.epm.probation.api.vo.MetricColumnVO;
import com.epm.probation.api.vo.MetricDetailPageVO;
import com.epm.probation.api.vo.MetricDetailVO;

import java.util.List;

/**
 * 考核数据明细服务
 */
public interface IMetricDetailService {

    /**
     * 分页明细与动态列
     */
    MetricDetailPageVO page(MetricDetailQuery query);

    /**
     * 指定方案的动态列
     */
    List<MetricColumnVO> columns(Long schemeId);

    /**
     * 全量明细（导出用）
     *
     * <p>行数上限下推到 SQL：导出动辄几万行，先全量查回内存再判上限，
     * 超限请求已经把内存占满了。
     *
     * @param query 查询条件
     * @param limit 最多返回的行数
     * @return 明细行
     */
    List<MetricDetailVO> listAll(MetricDetailQuery query, int limit);
}
