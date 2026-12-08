package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.Template;
import org.apache.ibatis.annotations.Mapper;

/**
 * 模板数据访问
 */
@Mapper
public interface TemplateMapper extends BaseMapper<Template> {
}
