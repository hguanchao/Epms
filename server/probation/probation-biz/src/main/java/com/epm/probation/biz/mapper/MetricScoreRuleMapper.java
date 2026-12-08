package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.MetricScoreRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 指标得分规则数据访问
 */
@Mapper
public interface MetricScoreRuleMapper extends BaseMapper<MetricScoreRule> {
}
