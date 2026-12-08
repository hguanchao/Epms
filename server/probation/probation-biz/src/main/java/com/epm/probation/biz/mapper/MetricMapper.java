package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.Metric;
import org.apache.ibatis.annotations.Mapper;

/**
 * 指标数据访问
 *
 * <p>版本发布的三步（旧版降级、插新版、建子表）全部由 Service 用 Wrapper 完成，
 * 没有跨表自定义 SQL，因此不建 XML。
 */
@Mapper
public interface MetricMapper extends BaseMapper<Metric> {
}
