package com.epm.probation.biz.mapper;

import com.epm.probation.api.dto.query.DepartmentStatsQuery;
import com.epm.probation.api.vo.DepartmentStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 部门情况统计访问
 */
@Mapper
public interface DepartmentStatsMapper {

    /**
     * 按部门聚合统计（未回溯父级）
     */
    List<DepartmentStatsVO> selectStats(@Param("q") DepartmentStatsQuery query,
                                        @Param("deptIds") List<String> deptIds);
}
