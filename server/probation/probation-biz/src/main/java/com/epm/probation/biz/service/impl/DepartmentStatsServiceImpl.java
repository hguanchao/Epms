package com.epm.probation.biz.service.impl;

import com.epm.common.core.utils.CollUtil;
import com.epm.probation.api.dto.query.DepartmentStatsQuery;
import com.epm.probation.api.entity.Org;
import com.epm.probation.api.vo.DepartmentStatsVO;
import com.epm.probation.biz.domain.DepartmentStatsAccumulator;
import com.epm.probation.biz.mapper.DepartmentStatsMapper;
import com.epm.probation.biz.service.IDepartmentStatsService;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IOrgService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 部门情况统计实现
 */
@AllArgsConstructor
@Service
public class DepartmentStatsServiceImpl implements IDepartmentStatsService {

    private final DepartmentStatsMapper statsMapper;

    private final IEmployeeDataScopeService dataScopeService;

    private final IOrgService orgService;

    @Override
    public List<DepartmentStatsVO> stats(DepartmentStatsQuery query) {
        DepartmentStatsQuery normalized = normalize(query);
        List<String> visible = dataScopeService.visibleDeptIds();
        List<String> filter = resolveFilter(normalized.getDeptIds(), visible);
        List<Org> orgs = filter == null ? orgService.listAll() : orgService.listByDeptIds(filter);
        List<DepartmentStatsVO> rows = statsMapper.selectStats(normalized, filter);
        return DepartmentStatsAccumulator.accumulate(orgs, rows);
    }

    /**
     * 默认筛选：预计转正时间覆盖今天前后各3个月
     */
    private DepartmentStatsQuery normalize(DepartmentStatsQuery query) {
        DepartmentStatsQuery result = query == null ? new DepartmentStatsQuery() : query;
        if (result.getExpectedFrom() == null) {
            result.setExpectedFrom(LocalDate.now().minusMonths(3));
        }
        if (result.getExpectedTo() == null) {
            result.setExpectedTo(LocalDate.now().plusMonths(3));
        }
        return result;
    }

    /**
     * 选中部门展开子树后与数据范围取交集；null 表示全量
     */
    private List<String> resolveFilter(List<String> selected, List<String> visible) {
        Set<String> ids = new LinkedHashSet<>();
        if (CollUtil.isNotEmpty(selected)) {
            for (String deptId : selected) {
                List<String> subtree = orgService.selfAndChildIds(deptId);
                ids.addAll(subtree.isEmpty() ? List.of(deptId) : subtree);
            }
        }
        if (visible == null) {
            return ids.isEmpty() ? null : List.copyOf(ids);
        }
        if (ids.isEmpty()) {
            return visible;
        }
        ids.retainAll(visible);
        return List.copyOf(ids);
    }
}
