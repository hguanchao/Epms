package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.TemplateNode;
import org.apache.ibatis.annotations.Mapper;

/**
 * 模板环节数据访问
 */
@Mapper
public interface TemplateNodeMapper extends BaseMapper<TemplateNode> {
}
