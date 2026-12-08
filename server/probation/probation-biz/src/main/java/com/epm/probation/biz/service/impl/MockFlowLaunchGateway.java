package com.epm.probation.biz.service.impl;

import com.epm.probation.api.dto.FlowLaunchRequest;
import com.epm.probation.api.dto.FlowLaunchResult;
import com.epm.probation.biz.adapter.IFlowLaunchGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 基座流程发起网关 - 本期 Mock 实现
 *
 * <p>基座流程接口契约未定（QD-30），用一个可运行的 Mock 打通全链：
 * 生成确定性的单据编号（dataId + 时间），让回传、列表、状态机都有真实数据可验。
 * 真实网关接入时加 {@code @Primary} 实现并去掉本类的 {@code @Primary}，业务代码零改动。
 *
 * <p>刻意不随机失败：Mock 的用途是链路联调，随机失败会让单测和演示不可复现。
 */
@Slf4j
@Order(1000)
@Primary
@Component
public class MockFlowLaunchGateway implements IFlowLaunchGateway {

    @Override
    public FlowLaunchResult launch(FlowLaunchRequest request) {
        log.info("Mock 发起转正流程 dataId={} empId={} flowType={} fields={}",
                request.getDataId(), request.getEmpId(), request.getFlowType(),
                request.getKeyData().size());
        String serial = Long.toHexString(System.currentTimeMillis());
        return FlowLaunchResult.ok("MOCK-BILL-" + serial,
                "MOCK-" + request.getDataId() + "-" + serial);
    }
}
