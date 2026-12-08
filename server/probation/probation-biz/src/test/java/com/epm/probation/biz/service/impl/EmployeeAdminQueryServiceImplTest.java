package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.epm.probation.api.dto.query.EmployeeAdminQuery;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.vo.AssessmentVO;
import com.epm.probation.api.vo.EmployeeDetailVO;
import com.epm.probation.api.vo.EmployeeListVO;
import com.epm.probation.api.vo.ProbationSummaryVO;
import com.epm.probation.biz.mapper.EmpAiSummaryMapper;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeeQueryService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.ISchemeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 管理端查询服务单测
 */
class EmployeeAdminQueryServiceImplTest {

    private static final String DATA_ID = "A001_E10086";

    private final EmployeeMapper mapper = mock(EmployeeMapper.class);
    private final IEmployeeDataScopeService scopeService = mock(IEmployeeDataScopeService.class);
    private final IEmployeeService employeeService = mock(IEmployeeService.class);
    private final ISchemeService schemeService = mock(ISchemeService.class);
    private final IEmployeeQueryService employeeQueryService = mock(IEmployeeQueryService.class);
    private final EmpStandardStateMapper standardStateMapper = mock(EmpStandardStateMapper.class);
    private final EmpAiSummaryMapper aiSummaryMapper = mock(EmpAiSummaryMapper.class);

    private final EmployeeAdminQueryServiceImpl service = new EmployeeAdminQueryServiceImpl(
            mapper, scopeService, employeeService, schemeService, employeeQueryService,
            standardStateMapper, aiSummaryMapper);

    @Test
    @DisplayName("列表查询把数据范围下推到Mapper")
    void pageList_pushesDataScope() {
        List<String> deptIds = List.of("D01", "D02");
        when(scopeService.visibleDeptIds()).thenReturn(deptIds);
        when(mapper.selectAdminList(any(), any(), eq(deptIds)))
                .thenReturn(new Page<>(1, 30));

        service.pageList(new EmployeeAdminQuery());

        verify(mapper).selectAdminList(any(), any(), eq(deptIds));
    }

    @Test
    @DisplayName("分页上限200，超过时收敛")
    void pageList_clampsPageSize() {
        when(scopeService.visibleDeptIds()).thenReturn(null);
        when(mapper.selectAdminList(any(), any(), any())).thenReturn(new Page<>(1, 30));
        EmployeeAdminQuery query = new EmployeeAdminQuery();
        query.setPageSize(5000);

        service.pageList(query);

        ArgumentCaptor<EmployeeAdminQuery> captor = ArgumentCaptor.forClass(EmployeeAdminQuery.class);
        verify(mapper).selectAdminList(any(), captor.capture(), any());
        assertEquals(200, captor.getValue().getPageSize());
    }

    @Test
    @DisplayName("列表补枚举名称与派生一致性")
    void pageList_fillsNamesAndConsistency() {
        when(scopeService.visibleDeptIds()).thenReturn(null);
        EmployeeListVO row = new EmployeeListVO();
        row.setProbationStatus(ProbationStatusEnum.PASSED.getCode());
        row.setAiResult(AiResultEnum.PASSED.getCode());
        Page<EmployeeListVO> page = new Page<>(1, 30);
        page.setRecords(List.of(row));
        when(mapper.selectAdminList(any(), any(), any())).thenReturn(page);

        IPage<EmployeeListVO> result = service.pageList(new EmployeeAdminQuery());

        assertEquals("已通过", result.getRecords().get(0).getProbationStatusName());
        assertNotNull(result.getRecords().get(0).getConsistency());
    }

    @Test
    @DisplayName("指标卡复用数据范围")
    void summary_usesSameScope() {
        when(scopeService.visibleDeptIds()).thenReturn(List.of("D01"));
        when(mapper.selectSummary(List.of("D01"))).thenReturn(new ProbationSummaryVO());

        service.summary();

        verify(mapper).selectSummary(List.of("D01"));
    }

    @Test
    @DisplayName("详情越权时返回null且不读数据")
    void detail_noAccess_returnsNull() {
        when(scopeService.canAccess(DATA_ID)).thenReturn(false);

        assertNull(service.detail(DATA_ID, true));

        verify(employeeService, never()).getOne(anyWrapper());
    }

    @Test
    @DisplayName("详情聚合基本信息、标准、评估与AI全文")
    void detail_visible_aggregatesAllSections() {
        when(scopeService.canAccess(DATA_ID)).thenReturn(true);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee());
        when(schemeService.detail(1001L)).thenReturn(null);
        when(standardStateMapper.selectList(org.mockito.ArgumentMatchers.<Wrapper<com.epm.probation.api.entity.EmpStandardState>>any())).thenReturn(List.of());
        when(employeeQueryService.assessment(DATA_ID)).thenReturn(new AssessmentVO());
        when(aiSummaryMapper.selectOne(org.mockito.ArgumentMatchers.<Wrapper<com.epm.probation.api.entity.EmpAiSummary>>any())).thenReturn(null);

        EmployeeDetailVO detail = service.detail(DATA_ID, true);

        assertNotNull(detail);
        assertEquals("张三", detail.getEmpName());
        assertNotNull(detail.getBasicInfo().get("姓名"));
        assertNotNull(detail.getAssessment());
        assertNull(detail.getAiSummary());
    }

    @Test
    @DisplayName("showConsistency=false时不返回一致性字段")
    void detail_withoutConsistency_leavesNull() {
        when(scopeService.canAccess(DATA_ID)).thenReturn(true);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee());
        when(standardStateMapper.selectList(org.mockito.ArgumentMatchers.<Wrapper<com.epm.probation.api.entity.EmpStandardState>>any())).thenReturn(List.of());
        when(employeeQueryService.assessment(DATA_ID)).thenReturn(new AssessmentVO());

        EmployeeDetailVO detail = service.detail(DATA_ID, false);

        assertNull(detail.getProbationInfo().getConsistency());
    }

    private Employee employee() {
        Employee employee = new Employee();
        employee.setDataId(DATA_ID);
        employee.setEmpId("E10086");
        employee.setEmpName("张三");
        employee.setDeptId("D01");
        employee.setProbationStatus(ProbationStatusEnum.PROBATION.getCode());
        employee.setSchemeId(1001L);
        return employee;
    }

    @SuppressWarnings("unchecked")
    private Wrapper<Employee> anyWrapper() {
        return any(Wrapper.class);
    }
}
