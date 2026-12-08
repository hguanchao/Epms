package com.epm.probation.biz.service.impl;

import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.api.dto.IntakeResult;
import com.epm.probation.api.dto.open.EmployeePushDTO;
import com.epm.probation.api.entity.PushLog;
import com.epm.probation.api.enums.PushStatusEnum;
import com.epm.probation.api.vo.PushAcceptVO;
import com.epm.probation.biz.mapper.PushLogMapper;
import com.epm.probation.biz.service.IEmployeeIntakeService;
import com.epm.probation.biz.service.IEmployeeSchemeService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 任职推送受理测试
 *
 * <p>幂等语义是这层的全部价值：报文一致且已成功就不能重复处理，
 * 但「上次失败」必须允许重推修复——这两点混了，要么重复建档要么永远修不好。
 */
class EmployeePushServiceImplTest {

    private final PushLogMapper pushLogMapper = mock(PushLogMapper.class);

    private final IEmployeeIntakeService intakeService = mock(IEmployeeIntakeService.class);

    private final IEmployeeSchemeService employeeSchemeService = mock(IEmployeeSchemeService.class);

    private final EmployeePushServiceImpl service =
            new EmployeePushServiceImpl(pushLogMapper, intakeService, employeeSchemeService);

    @BeforeAll
    static void initJson() {
        new JsonUtil(new ObjectMapper());
    }

    @BeforeEach
    void setUp() {
        when(pushLogMapper.insert(any(PushLog.class))).thenReturn(1);
        when(pushLogMapper.updateById(any(PushLog.class))).thenReturn(1);
    }

    @Test
    @DisplayName("首次推送：落受理日志并返回处理结论")
    void accept_newPush_insertsLogAndReturnsSuccess() {
        EmployeePushDTO dto = dto("A001");
        when(pushLogMapper.selectOne(any())).thenReturn(null);
        when(intakeService.handle(dto)).thenReturn(created("A001_E001"));

        PushAcceptVO vo = service.accept(dto, "req-1");

        assertEquals("req-1", vo.getRequestId());
        assertEquals("A001_E001", vo.getDataId());
        assertEquals(PushStatusEnum.SUCCESS.name(), vo.getStatus());
        verify(pushLogMapper).insert(any(PushLog.class));
    }

    @Test
    @DisplayName("报文一致且已成功：直接返回首次结论，不再处理")
    void accept_samePayloadFinished_skipsHandle() {
        EmployeePushDTO dto = dto("A002");
        when(pushLogMapper.selectOne(any())).thenReturn(finishedLog(dto, PushStatusEnum.SUCCESS));

        PushAcceptVO vo = service.accept(dto, null);

        assertEquals(PushStatusEnum.SUCCESS.name(), vo.getStatus());
        verify(intakeService, never()).handle(any());
        verify(pushLogMapper, never()).insert(any(PushLog.class));
    }

    @Test
    @DisplayName("报文一致但上次失败：允许重推修复，重试次数加一")
    void accept_samePayloadFailed_reprocesses() {
        EmployeePushDTO dto = dto("A003");
        PushLog failed = finishedLog(dto, PushStatusEnum.FAILED);
        failed.setRetryCount(0);
        when(pushLogMapper.selectOne(any())).thenReturn(failed);
        when(intakeService.handle(dto)).thenReturn(created("A003_E001"));

        PushAcceptVO vo = service.accept(dto, null);

        assertEquals(PushStatusEnum.SUCCESS.name(), vo.getStatus());
        ArgumentCaptor<PushLog> captor = ArgumentCaptor.forClass(PushLog.class);
        verify(pushLogMapper, atLeast(1)).updateById(captor.capture());
        assertEquals(1, captor.getValue().getRetryCount());
    }

    @Test
    @DisplayName("报文变化：按最新一条覆盖并重新处理")
    void accept_changedPayload_reprocesses() {
        EmployeePushDTO dto = dto("A004");
        PushLog old = finishedLog(dto, PushStatusEnum.SUCCESS);
        old.setPayload("{\"assignRecordId\":\"A004\",\"postStatus\":\"旧状态\"}");
        when(pushLogMapper.selectOne(any())).thenReturn(old);
        when(intakeService.handle(dto)).thenReturn(created("A004_E001"));

        PushAcceptVO vo = service.accept(dto, null);

        assertEquals(PushStatusEnum.SUCCESS.name(), vo.getStatus());
        verify(intakeService).handle(dto);
    }

    @Test
    @DisplayName("忽略结论记为 IGNORED，不计入失败")
    void accept_ignoredResult_marksIgnored() {
        EmployeePushDTO dto = dto("A005");
        when(pushLogMapper.selectOne(any())).thenReturn(null);
        when(intakeService.handle(dto)).thenReturn(IntakeResult.ignored("未满足试用期条件A/B，不建档"));

        PushAcceptVO vo = service.accept(dto, null);

        assertEquals(PushStatusEnum.IGNORED.name(), vo.getStatus());
        assertEquals("未满足试用期条件A/B，不建档", vo.getMessage());
    }

    @Test
    @DisplayName("建档抛异常：日志记失败并继续上抛，让基座重推")
    void accept_handleThrows_marksFailedAndRethrows() {
        EmployeePushDTO dto = dto("A006");
        when(pushLogMapper.selectOne(any())).thenReturn(null);
        when(intakeService.handle(dto)).thenThrow(new ServiceException("档案已被并发更新"));

        assertThrows(ServiceException.class, () -> service.accept(dto, null));
        ArgumentCaptor<PushLog> captor = ArgumentCaptor.forClass(PushLog.class);
        verify(pushLogMapper).updateById(captor.capture());
        assertEquals(PushStatusEnum.FAILED.getCode(), captor.getValue().getStatus());
        assertTrue(captor.getValue().getFailReason().contains("并发"));
    }

    @Test
    @DisplayName("方案匹配失败不影响推送结论：档案已落库，匹配留待补偿")
    void accept_matchThrows_stillSucceeds() {
        EmployeePushDTO dto = dto("A007");
        when(pushLogMapper.selectOne(any())).thenReturn(null);
        when(intakeService.handle(dto)).thenReturn(created("A007_E001"));
        doThrow(new ServiceException("方案匹配炸了"))
                .when(employeeSchemeService).autoMatch("A007_E001");

        PushAcceptVO vo = service.accept(dto, null);

        assertEquals(PushStatusEnum.SUCCESS.name(), vo.getStatus());
        assertEquals("A007_E001", vo.getDataId());
    }

    /**
     * 构造已处理的日志
     *
     * @param dto    报文
     * @param status 状态
     * @return 日志
     */
    private PushLog finishedLog(EmployeePushDTO dto, PushStatusEnum status) {
        PushLog log = new PushLog();
        log.setAssignRecordId(dto.getAssignRecordId());
        log.setEmpId(dto.getEmpId());
        log.setPayload(JsonUtil.toJson(dto));
        log.setStatus(status.getCode());
        log.setRetryCount(0);
        return log;
    }

    /**
     * 构造建档成功结果
     *
     * @param dataId 数据ID
     * @return 处理结果
     */
    private IntakeResult created(String dataId) {
        IntakeResult result = new IntakeResult();
        result.setDataId(dataId);
        result.setCreated(true);
        return result;
    }

    /**
     * 构造推送报文
     *
     * @param assignRecordId 任职记录ID
     * @return 报文
     */
    private EmployeePushDTO dto(String assignRecordId) {
        EmployeePushDTO dto = new EmployeePushDTO();
        dto.setAssignRecordId(assignRecordId);
        dto.setEmpId("E001");
        dto.setEmpName("张三");
        dto.setStartDate(LocalDate.of(2026, 11, 21));
        dto.setDeptId("D01");
        dto.setDeptName("琶洲店");
        dto.setDeptCategory("门店");
        dto.setEmploymentType("合同工");
        dto.setPostStatus("试用期员工");
        dto.setChangeEvent("入职");
        return dto;
    }
}
