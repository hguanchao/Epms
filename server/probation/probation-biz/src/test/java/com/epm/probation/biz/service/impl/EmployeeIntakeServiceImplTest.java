package com.epm.probation.biz.service.impl;

import com.epm.common.core.exception.ServiceException;
import com.epm.probation.api.dto.IntakeResult;
import com.epm.probation.api.dto.open.EmployeePushDTO;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.Org;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.biz.domain.TerminalStateHandler;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IOrgService;
import com.epm.probation.biz.service.IStaffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 任职推送建档测试
 *
 * <p>重点在分支而非字段搬运：命中/未命中、已通过优先、离职不建、版本冲突四种结论
 * 决定数据对不对，字段顺序错了只是展示问题。
 */
class EmployeeIntakeServiceImplTest {

    private final IEmployeeService employeeService = mock(IEmployeeService.class);

    private final IOrgService orgService = mock(IOrgService.class);

    private final IStaffService staffService = mock(IStaffService.class);

    private final TerminalStateHandler terminalStateHandler = mock(TerminalStateHandler.class);

    private final EmployeeIntakeServiceImpl service =
            new EmployeeIntakeServiceImpl(employeeService, orgService, staffService, terminalStateHandler);

    @BeforeEach
    void setUp() {
        when(employeeService.save(any(Employee.class))).thenReturn(true);
        when(employeeService.updateWithVersion(any(Employee.class), any(Employee.class))).thenReturn(true);
        when(orgService.findByDeptId("D01")).thenReturn(org("D01", "/1/D01/", "门店", null));
        when(orgService.listByDeptIds(any())).thenReturn(List.of(org("D01", "/1/D01/", "门店", "H01")));
    }

    @Test
    @DisplayName("条件A命中且无在册记录时建档，并写入 HRBP")
    void handle_conditionA_createsWithHrbp() {
        when(employeeService.findProbation("E001")).thenReturn(null);

        IntakeResult result = service.handle(dto("A001", "试用期员工", "入职"));

        assertTrue(result.isCreated());
        assertEquals("A001_E001", result.getDataId());
        assertEquals(ProbationStatusEnum.PROBATION, result.getProbationStatus());
        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeService).save(captor.capture());
        assertEquals("H01", captor.getValue().getHrbpId());
        assertEquals("/1/D01/", captor.getValue().getDeptPath());
    }

    @Test
    @DisplayName("条件B命中（非门店 + 合同工）时同样建档")
    void handle_conditionB_creates() {
        when(employeeService.findProbation("E001")).thenReturn(null);
        EmployeePushDTO dto = dto("A002", "试用期员工", "入职");
        dto.setDeptCategory("片区");

        IntakeResult result = service.handle(dto);

        assertTrue(result.isCreated());
    }

    @Test
    @DisplayName("未命中条件A/B时不建档，结论是忽略而不是失败")
    void handle_conditionMiss_ignored() {
        when(employeeService.findProbation("E001")).thenReturn(null);
        EmployeePushDTO dto = dto("A003", "考核期实习生", "入职");
        // 非门店 + 实习人员：条件 B 只认合同工，条件 A 只认门店，两边都不成立
        dto.setDeptCategory("职能中心");
        dto.setEmploymentType("实习人员");

        IntakeResult result = service.handle(dto);

        assertTrue(result.isIgnored());
        assertNull(result.getDataId());
        verify(employeeService, never()).save(any(Employee.class));
    }

    @Test
    @DisplayName("无在册记录且推送为离职时不建档")
    void handle_leaveWithoutRecord_ignored() {
        when(employeeService.findProbation("E001")).thenReturn(null);

        IntakeResult result = service.handle(dto("A004", "试用期员工", "离职"));

        assertTrue(result.isIgnored());
        assertTrue(result.getIgnoreReason().contains("离职"));
        verify(employeeService, never()).save(any(Employee.class));
    }

    @Test
    @DisplayName("已转正后离职判已通过，并写入终止任职记录与结束日期")
    void handle_passedThenLeave_marksPassed() {
        when(employeeService.findProbation("E001"))
                .thenReturn(existing(9001L, 0, ProbationStatusEnum.PROBATION));

        IntakeResult result = service.handle(dto("A005", "正式员工", "离职"));

        assertEquals(ProbationStatusEnum.PASSED, result.getProbationStatus());
        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeService).updateWithVersion(any(Employee.class), captor.capture());
        assertEquals("A005", captor.getValue().getEndAssignId());
        assertEquals(LocalDate.of(2026, 11, 21), captor.getValue().getEndDate());
    }

    @Test
    @DisplayName("未转正且离职判未通过")
    void handle_leaveOnly_marksFailed() {
        when(employeeService.findProbation("E001"))
                .thenReturn(existing(9002L, 0, ProbationStatusEnum.PROBATION));

        IntakeResult result = service.handle(dto("A006", "试用期员工", "离职"));

        assertEquals(ProbationStatusEnum.FAILED, result.getProbationStatus());
    }

    @Test
    @DisplayName("普通变更保持试用中，不写终止信息")
    void handle_normalChange_keepsProbation() {
        when(employeeService.findProbation("E001"))
                .thenReturn(existing(9003L, 0, ProbationStatusEnum.PROBATION));

        IntakeResult result = service.handle(dto("A007", "试用期员工", "调动"));

        assertEquals(ProbationStatusEnum.PROBATION, result.getProbationStatus());
        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeService).updateWithVersion(any(Employee.class), captor.capture());
        assertNull(captor.getValue().getEndAssignId());
        assertNull(captor.getValue().getEndDate());
    }

    @Test
    @DisplayName("版本冲突（影响 0 行）时抛出，交基座重推而不是静默覆盖")
    void handle_versionConflict_throws() {
        when(employeeService.findProbation("E001"))
                .thenReturn(existing(9004L, 3, ProbationStatusEnum.PROBATION));
        when(employeeService.updateWithVersion(any(Employee.class), any(Employee.class))).thenReturn(false);

        assertThrows(ServiceException.class, () -> service.handle(dto("A008", "试用期员工", "调动")));
    }

    @Test
    @DisplayName("同员工多条试用中记录时更新创建最早的一条")
    void handle_multipleProbation_updatesEarliest() {
        // 排序由 IEmployeeService 内的 order by create_time 保证，这里用第一条代表其结果
        when(employeeService.findProbation("E001"))
                .thenReturn(existing(9005L, 0, ProbationStatusEnum.PROBATION));

        IntakeResult result = service.handle(dto("A009", "试用期员工", "调动"));

        assertFalse(result.isCreated());
        assertEquals("DATA-9005", result.getDataId());
        verify(employeeService).updateWithVersion(any(Employee.class), any(Employee.class));
    }

    @Test
    @DisplayName("报文未带部门类别时用组织副本兜底判定")
    void handle_blankCategory_fallsBackToOrg() {
        when(employeeService.findProbation("E001")).thenReturn(null);
        EmployeePushDTO dto = dto("A010", "试用期员工", "入职");
        dto.setDeptCategory(null);

        IntakeResult result = service.handle(dto);

        assertTrue(result.isCreated());
    }

    /**
     * 构造推送报文
     *
     * @param assignRecordId 任职记录ID
     * @param postStatus     岗位状态
     * @param changeEvent    变动事件
     * @return 推送报文
     */
    private EmployeePushDTO dto(String assignRecordId, String postStatus, String changeEvent) {
        EmployeePushDTO dto = new EmployeePushDTO();
        dto.setAssignRecordId(assignRecordId);
        dto.setEmpId("E001");
        dto.setEmpName("张三");
        dto.setStartDate(LocalDate.of(2026, 11, 21));
        dto.setDeptId("D01");
        dto.setDeptName("琶洲店");
        dto.setDeptCategory("门店");
        dto.setEmploymentType("合同工");
        dto.setPostStatus(postStatus);
        dto.setChangeEvent(changeEvent);
        return dto;
    }

    /**
     * 构造在册记录
     *
     * @param id      主键
     * @param version 版本
     * @param status  试用期状态
     * @return 在册记录
     */
    private Employee existing(Long id, Integer version, ProbationStatusEnum status) {
        Employee employee = new Employee();
        employee.setId(id);
        employee.setDataId("DATA-" + id);
        employee.setEmpId("E001");
        employee.setVersion(version);
        employee.setProbationStatus(status.getCode());
        return employee;
    }

    /**
     * 构造组织
     *
     * @param deptId   部门ID
     * @param deptPath 物化路径
     * @param category 部门类别
     * @param hrbpId   HRBP ID
     * @return 组织
     */
    private Org org(String deptId, String deptPath, String category, String hrbpId) {
        Org org = new Org();
        org.setDeptId(deptId);
        org.setDeptPath(deptPath);
        org.setDeptCategory(category);
        org.setHrbpId(hrbpId);
        org.setHrbpName(hrbpId == null ? null : "HRBP-" + hrbpId);
        return org;
    }
}
