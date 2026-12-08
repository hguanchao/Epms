package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.ExportTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 导出任务数据访问
 */
@Mapper
public interface ExportTaskMapper extends BaseMapper<ExportTask> {
}
