package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.Scheme;
import org.apache.ibatis.annotations.Mapper;

/**
 * 方案数据访问
 */
@Mapper
public interface SchemeMapper extends BaseMapper<Scheme> {
}
