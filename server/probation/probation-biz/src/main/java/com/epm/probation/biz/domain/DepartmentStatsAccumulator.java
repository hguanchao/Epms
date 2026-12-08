package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Org;
import com.epm.probation.api.vo.DepartmentStatsVO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 部门统计父级累加（纯函数）
 *
 * <p>SQL 只出有数据的部门；这里按物化路径把每一行同时累加到自己和所有祖先，
 * 父级因此天然包含子部门数据，不需要递归 SQL【设计 5.5.2】。
 */
public final class DepartmentStatsAccumulator {

    private DepartmentStatsAccumulator() {
    }

    /**
     * 组织成扁平树并累加
     *
     * @param orgs 可见组织
     * @param rows SQL 聚合行
     * @return 扁平树节点，按层级与同级排序
     */
    public static List<DepartmentStatsVO> accumulate(List<Org> orgs, List<DepartmentStatsVO> rows) {
        Map<String, DepartmentStatsVO> nodes = new LinkedHashMap<>();
        for (Org org : orgs) {
            DepartmentStatsVO node = new DepartmentStatsVO();
            node.setDeptId(org.getDeptId());
            node.setDeptName(org.getDeptName());
            node.setParentDeptId(org.getParentDeptId());
            node.setDeptLevel(org.getDeptLevel());
            node.setAiConsistencyRate("-");
            nodes.put(org.getDeptId(), node);
        }
        for (DepartmentStatsVO row : rows) {
            Org org = orgs.stream().filter(item -> item.getDeptId().equals(row.getDeptId()))
                    .findFirst().orElse(null);
            List<String> ancestors = org == null || org.getDeptPath() == null
                    ? List.of(row.getDeptId()) : pathIds(org.getDeptPath());
            for (String deptId : ancestors) {
                DepartmentStatsVO node = nodes.get(deptId);
                if (node != null) {
                    add(node, row);
                }
            }
        }
        List<DepartmentStatsVO> result = new ArrayList<>(nodes.values());
        result.sort((left, right) -> {
            int byLevel = Integer.compare(left.getDeptLevel() == null ? 99 : left.getDeptLevel(),
                    right.getDeptLevel() == null ? 99 : right.getDeptLevel());
            return byLevel != 0 ? byLevel : left.getDeptId().compareTo(right.getDeptId());
        });
        for (DepartmentStatsVO node : result) {
            int denominator = node.getConsistent() + node.getInconsistent();
            node.setAiConsistencyRate(denominator == 0 ? "-"
                    : String.format("%.1f%%", node.getConsistent() * 100.0 / denominator));
        }
        return result;
    }

    /**
     * 解析物化路径 /1/12/1203/ 为祖先 ID 列表
     */
    public static List<String> pathIds(String deptPath) {
        List<String> ids = new ArrayList<>();
        for (String part : deptPath.split("/")) {
            if (!part.isEmpty()) {
                ids.add(part);
            }
        }
        return ids;
    }

    private static void add(DepartmentStatsVO target, DepartmentStatsVO row) {
        target.setTotal(target.getTotal() + row.getTotal());
        target.setPassed(target.getPassed() + row.getPassed());
        target.setFailed(target.getFailed() + row.getFailed());
        target.setAiPassed(target.getAiPassed() + row.getAiPassed());
        target.setAiFailed(target.getAiFailed() + row.getAiFailed());
        target.setDueSoon(target.getDueSoon() + row.getDueSoon());
        target.setOverdueNotLaunched(target.getOverdueNotLaunched() + row.getOverdueNotLaunched());
        target.setOverdueNotRegular(target.getOverdueNotRegular() + row.getOverdueNotRegular());
        target.setSchemeError(target.getSchemeError() + row.getSchemeError());
        target.setConsistent(target.getConsistent() + row.getConsistent());
        target.setInconsistent(target.getInconsistent() + row.getInconsistent());
    }
}
