package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.TemplateCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 模板分类数据访问
 */
@Mapper
public interface TemplateCategoryMapper extends BaseMapper<TemplateCategory> {
}
