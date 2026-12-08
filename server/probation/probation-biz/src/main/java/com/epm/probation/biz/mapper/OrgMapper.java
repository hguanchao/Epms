package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.Org;
import org.apache.ibatis.annotations.Mapper;

/**
 * 组织树副本数据访问
 */
@Mapper
public interface OrgMapper extends BaseMapper<Org> {
}
