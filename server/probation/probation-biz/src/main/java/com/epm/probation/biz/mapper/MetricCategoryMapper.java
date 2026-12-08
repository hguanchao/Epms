package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.MetricCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 指标分类数据访问
 */
@Mapper
public interface MetricCategoryMapper extends BaseMapper<MetricCategory> {
}
