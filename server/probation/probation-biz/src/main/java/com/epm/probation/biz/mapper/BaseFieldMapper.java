package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.BaseField;
import org.apache.ibatis.annotations.Mapper;

/**
 * 基座表单字段字典数据访问
 */
@Mapper
public interface BaseFieldMapper extends BaseMapper<BaseField> {
}
