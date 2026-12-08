package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.PushLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 任职推送日志数据访问
 */
@Mapper
public interface PushLogMapper extends BaseMapper<PushLog> {
}
