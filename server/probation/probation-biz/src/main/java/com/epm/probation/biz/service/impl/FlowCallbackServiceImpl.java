package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.open.FlowCallbackDTO;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AssessmentStatusEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.biz.domain.TerminalStateHandler;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IFlowCallbackService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * 基座状态回传服务实现【设计 4.8、需求 5.3】
 */
@Slf4j
@AllArgsConstructor
@Service
public class FlowCallbackServiceImpl implements IFlowCallbackService {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern(DateUtil.NORM_DATETIME_PATTERN);

    private final IEmployeeService employeeService;
    private final TerminalStateHandler terminalStateHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean handle(FlowCallbackDTO dto) {
        FlowStatusEnum status = FlowStatusEnum.ofName(dto.getFlowStatus());
        if (status == null) {
            // 未知状态名不能猜，更不能覆盖本地已有状态；回传方应修正后重推
            log.warn("回传状态名无法识别 flowStatus={} dataId={}", dto.getFlowStatus(), dto.getDataId());
            return false;
        }
        Employee employee = locate(dto);
        if (employee == null) {
            // 定位不到按需求直接返回成功，抑制基座重推
            log.warn("回传定位不到档案 dataId={} empId={}", dto.getDataId(), dto.getEmpId());
            return false;
        }
        // 评估已完成/不涉及/匹配异常都不再动环节；只在「评估中」时终止【需求 5.3】
        boolean inProgress = AssessmentStatusEnum.IN_PROGRESS.getCode().equals(employee.getAssessmentStatus());
        employeeService.markFlowCallback(employee.getDataId(), status.getCode(),
                dto.getBillId(), dto.getBillCode(), parseOccurTime(dto.getOccurTime()));
        if (inProgress) {
            employee = employeeService.getById(employee.getId());
            terminalStateHandler.onTerminal(employee);
        }
        return true;
    }

    /**
     * 定位档案：dataId 优先，缺失或找不到时按 empId 查试用中记录
     *
     * @param dto 回传报文
     * @return 员工档案；找不到返回 null
     */
    private Employee locate(FlowCallbackDTO dto) {
        if (StrUtil.isNotBlank(dto.getDataId())) {
            return employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                    .eq(Employee::getDataId, dto.getDataId()));
        }
        return employeeService.findProbation(dto.getEmpId());
    }

    /**
     * 解析回传时间
     *
     * @param text 时间字符串
     * @return 时间；无法解析时取当前时间
     */
    private Date parseOccurTime(String text) {
        if (StrUtil.isBlank(text)) {
            return DateUtil.now();
        }
        try {
            return DateUtil.date(LocalDateTime.parse(text, DATE_TIME_FORMAT)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        } catch (Exception e) {
            log.warn("回传时间格式无法解析 occurTime={}，改用当前时间", text);
            return DateUtil.now();
        }
    }
}
