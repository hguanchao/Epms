package com.epm.probation.biz.domain;

import com.epm.common.core.utils.ObjUtil;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AssessmentStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IProbationNoticeService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 终态处理器【设计 4.8】
 *
 * <p>任职推送（改 {@code probation_status}）与状态回传（改 {@code flow_status}）两条入口
 * 到达顺序不确定，但终态副作用只能发生一次。两条入口都调用本处理器，内部按
 * {@code assessment_status} 幂等：评估已完成后不再终止环节、不再重复触发祝贺信。
 *
 * <p>祝贺信（M11）本期未实现，只在日志留触发点，不写 notify_log——避免留一条
 * 「已通知」记录却没有真实推送。接入时在这里加幂等写入即可。
 */
@Slf4j
@AllArgsConstructor
@Component
public class TerminalStateHandler {

    private final IEmployeeService employeeService;
    private final EmpNodeMapper nodeMapper;
    private final IProbationNoticeService noticeService;

    /**
     * 处理终态副作用
     *
     * @param employee 最新员工档案（两条入口各自重读后传入）
     */
    public void onTerminal(Employee employee) {
        if (employee == null || !isTerminal(employee)) {
            return;
        }
        if (ObjUtil.equals(employee.getAssessmentStatus(), AssessmentStatusEnum.IN_PROGRESS.getCode())) {
            nodeMapper.terminateUnfinished(employee.getDataId());
            employeeService.markAssessCompleted(employee.getDataId());
        }
        if (ObjUtil.equals(employee.getProbationStatus(), ProbationStatusEnum.PASSED.getCode())) {
            // 祝贺信走邮箱（M11 企微未定稿），幂等在通知服务内按 data_id + type 判定；
            // 发送失败只记 FAILED，绝不回退试用期状态【设计 4.10】
            try {
                noticeService.sendCongratulation(employee);
            } catch (Exception e) {
                log.error("祝贺信发送异常，不影响终态 dataId={}", employee.getDataId(), e);
            }
        }
    }

    /**
     * 是否已进入试用期终态
     *
     * @param employee 员工档案
     * @return true 表示已通过或未通过
     */
    public static boolean isTerminal(Employee employee) {
        if (employee == null) {
            return false;
        }
        Integer status = employee.getProbationStatus();
        return ObjUtil.equals(status, ProbationStatusEnum.PASSED.getCode())
                || ObjUtil.equals(status, ProbationStatusEnum.FAILED.getCode());
    }

}
