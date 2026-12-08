package com.epm.probation.biz.service.impl;

import com.epm.common.core.utils.EnumUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.epm.common.core.utils.CollUtil;
import com.epm.probation.api.dto.query.EmployeeAdminQuery;
import com.epm.probation.api.entity.EmpAiSummary;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.AssessmentStatusEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.enums.StandardAchieveEnum;
import com.epm.probation.api.enums.VerifyStatusEnum;
import com.epm.probation.api.vo.AssessmentVO;
import com.epm.probation.api.vo.EmployeeDetailVO;
import com.epm.probation.api.vo.EmployeeListVO;
import com.epm.probation.api.vo.ProbationSummaryVO;
import com.epm.probation.api.vo.SchemeStandardVO;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.biz.domain.AiConsistencyCalculator;
import com.epm.probation.biz.mapper.EmpAiSummaryMapper;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.service.IEmployeeAdminQueryService;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeeQueryService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.ISchemeService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端查询服务实现
 */
@AllArgsConstructor
@Service
public class EmployeeAdminQueryServiceImpl implements IEmployeeAdminQueryService {

    /**
     * 分页上限【设计 5.1】
     */
    private static final int MAX_PAGE_SIZE = 200;

    private final EmployeeMapper employeeMapper;
    private final IEmployeeDataScopeService dataScopeService;
    private final IEmployeeService employeeService;
    private final ISchemeService schemeService;
    private final IEmployeeQueryService employeeQueryService;
    private final EmpStandardStateMapper standardStateMapper;
    private final EmpAiSummaryMapper aiSummaryMapper;

    @Override
    public IPage<EmployeeListVO> pageList(EmployeeAdminQuery query) {
        EmployeeAdminQuery normalized = normalize(query);
        IPage<EmployeeListVO> page = employeeMapper.selectAdminList(
                new Page<>(normalized.getPageNo(), normalized.getPageSize()),
                normalized, dataScopeService.visibleDeptIds());
        for (EmployeeListVO vo : page.getRecords()) {
            fillNames(vo);
        }
        return page;
    }

    @Override
    public ProbationSummaryVO summary() {
        return employeeMapper.selectSummary(dataScopeService.visibleDeptIds());
    }

    @Override
    public EmployeeDetailVO detail(String dataId, boolean showConsistency) {
        // 对象级校验在读取之前：按 dataId 直接访问不能绕过列表范围
        if (!dataScopeService.canAccess(dataId)) {
            return null;
        }
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (employee == null) {
            return null;
        }
        EmployeeDetailVO vo = new EmployeeDetailVO();
        vo.setDataId(employee.getDataId());
        vo.setEmpId(employee.getEmpId());
        vo.setEmpName(employee.getEmpName());
        vo.setBasicInfo(basicInfo(employee));
        vo.setProbationInfo(probationInfo(employee, showConsistency));
        vo.setStandards(standards(employee));
        vo.setAssessment(assessment(employee));
        vo.setAiSummary(aiSummary(dataId));
        return vo;
    }

    /**
     * 查询参数归一化：tab 默认试用中、分页上下限、排序白名单
     */
    private EmployeeAdminQuery normalize(EmployeeAdminQuery query) {
        EmployeeAdminQuery result = query == null ? new EmployeeAdminQuery() : query;
        if (result.getTab() == null) {
            result.setTab(1);
        }
        if (result.getPageNo() == null || result.getPageNo() < 1) {
            result.setPageNo(1);
        }
        if (result.getPageSize() == null || result.getPageSize() < 1) {
            result.setPageSize(30);
        }
        if (result.getPageSize() > MAX_PAGE_SIZE) {
            result.setPageSize(MAX_PAGE_SIZE);
        }
        if (!List.of("expected", "apply", "update").contains(result.getOrderBy())) {
            result.setOrderBy("expected");
        }
        return result;
    }

    /**
     * 补列表枚举名称与派生一致性
     */
    private void fillNames(EmployeeListVO vo) {
        vo.setProbationStatusName(EnumUtil.desc(ProbationStatusEnum.class, vo.getProbationStatus()));
        vo.setFlowStatusName(EnumUtil.desc(FlowStatusEnum.class, vo.getFlowStatus()));
        vo.setSchemeTypeName(EnumUtil.desc(SchemeTypeEnum.class, vo.getSchemeType()));
        vo.setConsistency(AiConsistencyCalculator.calculate(vo.getAiResult(), vo.getProbationStatus()));
    }

    /**
     * 基本信息：默认 9 项在前，其余展开项在后
     */
    private Map<String, String> basicInfo(Employee employee) {
        Map<String, String> info = new LinkedHashMap<>();
        info.put("姓名", employee.getEmpName());
        info.put("员工ID", employee.getEmpId());
        info.put("部门", employee.getDeptName());
        info.put("部门类别", employee.getDeptCategory());
        info.put("岗位", employee.getPositionName());
        info.put("职级", employee.getJobLevel());
        info.put("直属上级", employee.getLeaderName());
        info.put("HRBP", employee.getHrbpName());
        info.put("用人类别", employee.getEmploymentType());
        info.put("岗位状态", employee.getPostStatus());
        info.put("变动事件", employee.getChangeEvent());
        info.put("行政类别", employee.getAdminStaffType());
        info.put("管培生类型", employee.getTraineeType());
        info.put("试用期开始", str(employee.getStartDate()));
        info.put("预计转正", str(employee.getExpectedRegularDate()));
        info.put("入职任职记录", employee.getStartAssignId());
        info.put("领航员", employee.getNavigatorName());
        return info;
    }

    /**
     * 试用期信息
     */
    private EmployeeDetailVO.ProbationInfo probationInfo(Employee employee, boolean showConsistency) {
        SchemeVO scheme = employee.getSchemeId() == null ? null : schemeService.detail(employee.getSchemeId());
        EmployeeDetailVO.ProbationInfo info = new EmployeeDetailVO.ProbationInfo();
        info.setSchemeName(scheme == null ? null : scheme.getSchemeName());
        info.setSchemeTypeName(EnumUtil.desc(SchemeTypeEnum.class, employee.getSchemeType()));
        info.setProbationStatusName(EnumUtil.desc(ProbationStatusEnum.class, employee.getProbationStatus()));
        info.setAssessmentStatusName(EnumUtil.desc(AssessmentStatusEnum.class, employee.getAssessmentStatus()));
        info.setFlowStatusName(EnumUtil.desc(FlowStatusEnum.class, employee.getFlowStatus()));
        info.setVerifyStatusName(EnumUtil.desc(VerifyStatusEnum.class, employee.getVerifyStatus()));
        AiResultEnum aiResult = AiResultEnum.of(employee.getAiResult());
        info.setAiResultName(EnumUtil.desc(aiResult));
        info.setFinalScore(employee.getFinalScore() == null ? null : employee.getFinalScore().toPlainString());
        info.setExpectedRegularDate(str(employee.getExpectedRegularDate()));
        info.setApplyDate(str(employee.getApplyDate()));
        if (showConsistency) {
            info.setConsistency(AiConsistencyCalculator.calculate(employee.getAiResult(),
                    employee.getProbationStatus()));
        }
        return info;
    }

    /**
     * 转正标准 tab：文案 + 达成状态
     */
    private List<EmployeeDetailVO.StandardRowVO> standards(Employee employee) {
        if (employee.getSchemeId() == null) {
            return List.of();
        }
        SchemeVO scheme = schemeService.detail(employee.getSchemeId());
        if (scheme == null || CollUtil.isEmpty(scheme.getStandards())) {
            return List.of();
        }
        Map<Long, com.epm.probation.api.entity.EmpStandardState> states = standardStateMapper.selectList(
                        Wrappers.<com.epm.probation.api.entity.EmpStandardState>lambdaQuery()
                                .eq(com.epm.probation.api.entity.EmpStandardState::getDataId,
                                        employee.getDataId()))
                .stream().collect(Collectors.toMap(
                        com.epm.probation.api.entity.EmpStandardState::getStandardId,
                        Function.identity(), (a, b) -> a));
        List<EmployeeDetailVO.StandardRowVO> rows = new ArrayList<>();
        for (SchemeStandardVO standard : scheme.getStandards().stream()
                .sorted(Comparator.comparing(SchemeStandardVO::getSeqNo,
                        Comparator.nullsLast(Comparator.naturalOrder()))).toList()) {
            EmployeeDetailVO.StandardRowVO row = new EmployeeDetailVO.StandardRowVO();
            row.setSeqNo(standard.getSeqNo());
            row.setStandardText(standard.getStandardText());
            var state = states.get(standard.getId());
            StandardAchieveEnum achieve = state == null ? null : StandardAchieveEnum.of(state.getAchieveStatus());
            row.setAchieveStatus(achieve == null ? "待判定" : achieve.getDesc());
            rows.add(row);
        }
        return rows;
    }

    /**
     * 评估 tab：复用员工端评估详情，无评估事项或无权时为 null
     */
    private AssessmentVO assessment(Employee employee) {
        if (!AssessmentStatusEnum.NOT_REQUIRED.getCode().equals(employee.getAssessmentStatus())
                && !AssessmentStatusEnum.COMPLETED.getCode().equals(employee.getAssessmentStatus())) {
            return employeeQueryService.assessment(employee.getDataId());
        }
        return employeeQueryService.assessment(employee.getDataId());
    }

    /**
     * AI 评价全文
     */
    private String aiSummary(String dataId) {
        EmpAiSummary row = aiSummaryMapper.selectOne(Wrappers.<EmpAiSummary>lambdaQuery()
                .eq(EmpAiSummary::getDataId, dataId)
                .last("LIMIT 1"));
        return row == null ? null : row.getContent();
    }

    private String str(Object value) {
        return value == null ? null : value.toString();
    }
}
