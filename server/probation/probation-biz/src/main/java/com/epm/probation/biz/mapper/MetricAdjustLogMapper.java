package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.MetricAdjustLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 考核数据调整日志访问
 *
 * <p>只写不读（页面不展示记录），留存策略由运维按表清理，代码侧不做物理删除。
 */
@Mapper
public interface MetricAdjustLogMapper extends BaseMapper<MetricAdjustLog> {
}
