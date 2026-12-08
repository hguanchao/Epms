package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.TemplateMetric;
import org.apache.ibatis.annotations.Mapper;

/**
 * 模板指标数据访问
 */
@Mapper
public interface TemplateMetricMapper extends BaseMapper<TemplateMetric> {
}
