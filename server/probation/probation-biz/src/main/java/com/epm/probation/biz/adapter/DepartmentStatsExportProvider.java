package com.epm.probation.biz.adapter;

import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.api.dto.query.DepartmentStatsQuery;
import com.epm.probation.api.vo.DepartmentStatsVO;
import com.epm.probation.biz.service.IDepartmentStatsService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 部门情况统计导出
 */
@AllArgsConstructor
@Component
public class DepartmentStatsExportProvider implements IExportDataProvider {

    private static final List<String> HEADERS = List.of(
            "部门ID", "部门名称", "上级部门", "层级", "试用期员工数", "通过", "不通过",
            "AI建议通过", "AI建议不通过", "AI建议一致率", "即将到期",
            "到期未发起", "到期未转正", "方案异常");

    private final IDepartmentStatsService statsService;

    @Override
    public String type() {
        return "DEPARTMENT_STATS";
    }

    @Override
    public List<String> headers(String queryJson) {
        return HEADERS;
    }

    @Override
    public List<List<Object>> rows(String queryJson, int maxRows) {
        DepartmentStatsQuery query = JsonUtil.toBean(queryJson, DepartmentStatsQuery.class);
        if (query == null) {
            query = new DepartmentStatsQuery();
        }
        List<List<Object>> rows = new ArrayList<>();
        for (DepartmentStatsVO item : statsService.stats(query)) {
            // 部门统计按部门数收敛，正常远小于上限；这里只做兜底，避免配置异常时无界增长
            if (rows.size() > maxRows) {
                break;
            }
            rows.add(List.of(item.getDeptId(), item.getDeptName(), item.getParentDeptId(), item.getDeptLevel(),
                    item.getTotal(), item.getPassed(), item.getFailed(), item.getAiPassed(), item.getAiFailed(),
                    item.getAiConsistencyRate(), item.getDueSoon(), item.getOverdueNotLaunched(),
                    item.getOverdueNotRegular(), item.getSchemeError()));
        }
        return rows;
    }
}
