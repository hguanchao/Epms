package com.epm.probation.biz.adapter;

import com.epm.common.core.utils.EnumUtil;
import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.api.dto.query.EmployeeAdminQuery;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.EmployeeListVO;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 试用期员工列表导出
 */
@AllArgsConstructor
@Component
public class EmployeeListExportProvider implements IExportDataProvider {

    private static final List<String> HEADERS = List.of(
            "数据ID", "员工ID", "姓名", "部门", "部门类别", "岗位", "直属上级", "HRBP",
            "入职日期", "预计转正日期", "转正申请日期", "试用期状态", "流程状态",
            "方案类型", "方案名称", "最终得分", "AI评估结果");

    private final EmployeeMapper employeeMapper;

    private final IEmployeeDataScopeService dataScopeService;

    @Override
    public String type() {
        return "EMPLOYEE_LIST";
    }

    @Override
    public List<String> headers(String queryJson) {
        return HEADERS;
    }

    @Override
    public List<List<Object>> rows(String queryJson, int maxRows) {
        EmployeeAdminQuery query = JsonUtil.toBean(queryJson, EmployeeAdminQuery.class);
        if (query == null) {
            query = new EmployeeAdminQuery();
        }
        List<List<Object>> rows = new ArrayList<>();
        // 多取一行用于判定超限，由导出服务统一报错，不在这里静默截断
        for (EmployeeListVO item : employeeMapper.selectAdminExport(
                query, dataScopeService.visibleDeptIds(), maxRows + 1)) {
            rows.add(List.of(
                    item.getDataId(), item.getEmpId(), item.getEmpName(), item.getDeptName(),
                    item.getDeptCategory(), item.getPositionName(), item.getLeaderName(), item.getHrbpName(),
                    item.getStartDate(), item.getExpectedRegularDate(), item.getApplyDate(),
                    EnumUtil.desc(ProbationStatusEnum.class, item.getProbationStatus()),
                    EnumUtil.desc(FlowStatusEnum.class, item.getFlowStatus()),
                    EnumUtil.desc(SchemeTypeEnum.class, item.getSchemeType()),
                    item.getSchemeName(), item.getFinalScore(),
                    EnumUtil.desc(AiResultEnum.class, item.getAiResult())));
        }
        return rows;
    }
}
