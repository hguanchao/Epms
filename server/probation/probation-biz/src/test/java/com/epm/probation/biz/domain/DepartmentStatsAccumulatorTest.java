package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Org;
import com.epm.probation.api.vo.DepartmentStatsVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 部门统计父级累加测试
 */
class DepartmentStatsAccumulatorTest {

    @Test
    @DisplayName("子部门数据累加到父级")
    void accumulate_childRows_rollUpToParent() {
        List<DepartmentStatsVO> result = DepartmentStatsAccumulator.accumulate(
                List.of(org("1", "0", "/1/", 1), org("12", "1", "/1/12/", 2)),
                List.of(row("12", 3, 2, 1)));

        DepartmentStatsVO parent = result.stream().filter(item -> "1".equals(item.getDeptId()))
                .findFirst().orElseThrow();
        DepartmentStatsVO child = result.stream().filter(item -> "12".equals(item.getDeptId()))
                .findFirst().orElseThrow();
        assertEquals(3, parent.getTotal());
        assertEquals(2, parent.getPassed());
        assertEquals(1, parent.getFailed());
        assertEquals(3, child.getTotal());
        assertEquals("66.7%", parent.getAiConsistencyRate());
    }

    @Test
    @DisplayName("一致与不一致都为0时显示短横线而不是0%")
    void accumulate_noConsistency_dash() {
        List<DepartmentStatsVO> result = DepartmentStatsAccumulator.accumulate(
                List.of(org("1", "0", "/1/", 1)), List.of(row("1", 5, 0, 0)));

        assertEquals("-", result.get(0).getAiConsistencyRate());
    }

    @Test
    @DisplayName("物化路径解析出全部祖先ID")
    void pathIds_allAncestors() {
        assertEquals(List.of("1", "12", "1203"),
                DepartmentStatsAccumulator.pathIds("/1/12/1203/"));
    }

    private Org org(String deptId, String parentId, String path, int level) {
        Org org = new Org();
        org.setDeptId(deptId);
        org.setParentDeptId(parentId);
        org.setDeptPath(path);
        org.setDeptLevel(level);
        return org;
    }

    private DepartmentStatsVO row(String deptId, int total, int consistent, int inconsistent) {
        DepartmentStatsVO row = new DepartmentStatsVO();
        row.setDeptId(deptId);
        row.setTotal(total);
        row.setPassed(consistent);
        row.setFailed(inconsistent);
        row.setConsistent(consistent);
        row.setInconsistent(inconsistent);
        return row;
    }
}
