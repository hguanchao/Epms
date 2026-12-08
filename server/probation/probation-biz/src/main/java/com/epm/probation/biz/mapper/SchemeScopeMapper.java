package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.SchemeScope;
import org.apache.ibatis.annotations.Mapper;

/**
 * 方案适用人群数据访问
 */
@Mapper
public interface SchemeScopeMapper extends BaseMapper<SchemeScope> {
}
