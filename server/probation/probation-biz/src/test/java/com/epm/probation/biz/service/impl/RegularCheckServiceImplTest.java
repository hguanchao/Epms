package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.probation.api.dto.RegularCheckResult;
import com.epm.probation.api.dto.open.RegularCheckDTO;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AssessmentStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.ISchemeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 转正校验服务单测
 */
class RegularCheckServiceImplTest {

    private final IEmployeeService employeeService = mock(IEmployeeService.class);
    private final ISchemeService schemeService = mock(ISchemeService.class);

    private final RegularCheckServiceImpl service =
            new RegularCheckServiceImpl(employeeService, schemeService);

    @Test
    @DisplayName("数据ID存在时直接放行")
    void check_dataIdExists_passes() {
        when(employeeService.getOne(anyWrapper())).thenReturn(employee());

        assertTrue(service.check(dto("E10086", "A001_E1")).pass());
    }

    @Test
    @DisplayName("三项全满足时放行基座自行发起")
    void check_allThreeMet_passes() {
        Employee employee = employee();
        employee.setProbationStatus(ProbationStatusEnum.PASSED.getCode());
        employee.setAssessmentStatus(AssessmentStatusEnum.MATCH_ERROR.getCode());
        employee.setSchemeId(null);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);

        assertTrue(service.check(dto("E10086", null)).pass());
    }

    @Test
    @DisplayName("仍在试用中时阻断")
    void check_stillProbation_rejects() {
        Employee employee = employee();
        employee.setAssessmentStatus(AssessmentStatusEnum.MATCH_ERROR.getCode());
        employee.setSchemeId(null);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);

        assertFalse(service.check(dto("E10086", null)).pass());
    }

    @Test
    @DisplayName("有流程传值时阻断")
    void check_hasValueMap_rejects() {
        Employee employee = employee();
        employee.setProbationStatus(ProbationStatusEnum.PASSED.getCode());
        employee.setAssessmentStatus(AssessmentStatusEnum.MATCH_ERROR.getCode());
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
        SchemeVO scheme = new SchemeVO();
        scheme.setValueMaps(List.of(new com.epm.probation.api.vo.SchemeValueMapVO()));
        when(schemeService.detail(1001L)).thenReturn(scheme);

        RegularCheckResult result = service.check(dto("E10086", null));

        assertFalse(result.pass());
        assertTrue(result.reason().contains("试用期管理"));
    }

    private RegularCheckDTO dto(String empId, String dataId) {
        RegularCheckDTO dto = new RegularCheckDTO();
        dto.setEmpId(empId);
        dto.setProbationDataId(dataId);
        return dto;
    }

    private Employee employee() {
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setDataId("A001_E1");
        employee.setEmpId("E10086");
        employee.setProbationStatus(ProbationStatusEnum.PROBATION.getCode());
        employee.setAssessmentStatus(AssessmentStatusEnum.IN_PROGRESS.getCode());
        employee.setSchemeId(1001L);
        return employee;
    }

    @SuppressWarnings("unchecked")
    private Wrapper<Employee> anyWrapper() {
        return any(Wrapper.class);
    }
}
