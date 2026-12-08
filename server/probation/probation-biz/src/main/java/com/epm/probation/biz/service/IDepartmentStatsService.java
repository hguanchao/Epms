package com.epm.probation.biz.service;

import com.epm.probation.api.dto.query.DepartmentStatsQuery;
import com.epm.probation.api.vo.DepartmentStatsVO;

import java.util.List;

/**
 * 部门情况统计服务
 */
public interface IDepartmentStatsService {

    /**
     * 树形统计，父级含子部门数据
     */
    List<DepartmentStatsVO> stats(DepartmentStatsQuery query);
}
