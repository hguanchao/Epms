package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.NotifyLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通知记录数据访问
 */
@Mapper
public interface NotifyLogMapper extends BaseMapper<NotifyLog> {
}
