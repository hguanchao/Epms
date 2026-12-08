package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.MetricScoreCond;
import org.apache.ibatis.annotations.Mapper;

/**
 * 指标规则条件数据访问
 */
@Mapper
public interface MetricScoreCondMapper extends BaseMapper<MetricScoreCond> {
}
