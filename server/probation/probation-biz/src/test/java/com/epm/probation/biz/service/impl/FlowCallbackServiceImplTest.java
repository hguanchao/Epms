package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.probation.api.dto.open.FlowCallbackDTO;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AssessmentStatusEnum;
import com.epm.probation.biz.domain.TerminalStateHandler;
import com.epm.probation.biz.service.IEmployeeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 状态回传服务单测
 */
class FlowCallbackServiceImplTest {

    private final IEmployeeService employeeService = mock(IEmployeeService.class);
    private final TerminalStateHandler terminalStateHandler = mock(TerminalStateHandler.class);

    private final FlowCallbackServiceImpl service =
            new FlowCallbackServiceImpl(employeeService, terminalStateHandler);

    @Test
    @DisplayName("有效回传写入状态与单据信息")
    void handle_validCallback_writesStatus() {
        Employee employee = employee();
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);

        assertTrue(service.handle(dto("APPROVING")));

        verify(employeeService).markFlowCallback(eq("A001_E1"), eq(4),
                eq("B1"), eq("C1"), any());
    }

    @Test
    @DisplayName("评估中的档案在回传后触发终态处理")
    void handle_inProgress_triggersTerminal() {
        Employee employee = employee();
        employee.setAssessmentStatus(AssessmentStatusEnum.IN_PROGRESS.getCode());
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
        when(employeeService.getById(any())).thenReturn(employee);

        service.handle(dto("EFFECTED"));

        verify(terminalStateHandler).onTerminal(employee);
    }

    @Test
    @DisplayName("状态名无法识别时不写数据")
    void handle_unknownStatus_rejects() {
        assertFalse(service.handle(dto("SOMETHING_NEW")));

        verify(employeeService, never()).markFlowCallback(anyString(), anyInt(),
                anyString(), anyString(), any());
    }

    @Test
    @DisplayName("定位不到档案时返回false抑制重推，不报错")
    void handle_noEmployee_returnsFalse() {
        when(employeeService.findProbation("E10086")).thenReturn(null);

        FlowCallbackDTO dto = dto("DELETED");
        dto.setDataId(null);

        assertFalse(service.handle(dto));
        verify(employeeService, never()).markFlowCallback(anyString(), anyInt(),
                anyString(), anyString(), any());
    }

    /**
     * 构造回传报文
     *
     * @param status 状态名
     * @return 报文
     */
    private FlowCallbackDTO dto(String status) {
        FlowCallbackDTO dto = new FlowCallbackDTO();
        dto.setDataId("A001_E1");
        dto.setEmpId("E10086");
        dto.setBillId("B1");
        dto.setBillCode("C1");
        dto.setFlowStatus(status);
        dto.setOccurTime("2026-11-22 10:22:31");
        return dto;
    }

    private Employee employee() {
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setDataId("A001_E1");
        employee.setAssessmentStatus(AssessmentStatusEnum.COMPLETED.getCode());
        return employee;
    }

    @SuppressWarnings("unchecked")
    private Wrapper<Employee> anyWrapper() {
        return any(Wrapper.class);
    }
}
