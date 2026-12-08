package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.MetricDict;
import org.apache.ibatis.annotations.Mapper;

/**
 * 考核数据口径字典数据访问
 */
@Mapper
public interface MetricDictMapper extends BaseMapper<MetricDict> {
}
