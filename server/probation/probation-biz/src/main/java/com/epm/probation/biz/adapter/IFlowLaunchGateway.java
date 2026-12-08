package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.FlowLaunchRequest;
import com.epm.probation.api.dto.FlowLaunchResult;

/**
 * 基座流程发起网关
 *
 * <p>唯一出站边界：业务服务只组装 {@link FlowLaunchRequest} 并调用本接口，
 * 不认识基座的 URL、鉴权与错误码结构。基座流程接口契约尚未定稿（QD-30），
 * 本期注册 Mock 实现打通全链；真实接口接入时新增实现并按 {@code @Order} 排序，
 * 业务代码零改动。
 */
public interface IFlowLaunchGateway {

    /**
     * 发起转正流程
     *
     * <p>实现约定：任何异常都在网关内转成 {@link FlowLaunchResult#fail(String)}，
     * 不向上抛——发起失败是业务结果，不是系统异常。
     *
     * @param request 发起请求
     * @return 发起结果
     */
    FlowLaunchResult launch(FlowLaunchRequest request);
}
