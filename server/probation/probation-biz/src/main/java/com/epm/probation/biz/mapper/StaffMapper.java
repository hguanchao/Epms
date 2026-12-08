package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.Staff;
import org.apache.ibatis.annotations.Mapper;

/**
 * 员工副本数据访问
 */
@Mapper
public interface StaffMapper extends BaseMapper<Staff> {
}
