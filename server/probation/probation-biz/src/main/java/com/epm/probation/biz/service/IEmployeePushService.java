package com.epm.probation.biz.service;

import com.epm.probation.api.dto.open.EmployeePushDTO;
import com.epm.probation.api.vo.PushAcceptVO;

/**
 * 任职推送受理服务
 *
 * <p>负责幂等判重与推送日志，业务建档交给 {@link IEmployeeIntakeService}。
 * 当前同步处理：受理与处理在一个请求内完成，返回时状态已是终态。
 * 将来改为「受理即返回」只需把处理动作挪到线程池，对外契约不变。
 */
public interface IEmployeePushService {

    /**
     * 受理一条任职推送
     *
     * @param dto       推送报文
     * @param requestId 请求追踪号，可为空
     * @return 受理结果
     */
    PushAcceptVO accept(EmployeePushDTO dto, String requestId);
}
