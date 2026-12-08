package com.epm.probation.biz.service;

import com.epm.probation.api.dto.open.FlowCallbackDTO;

/**
 * 基座状态回传服务
 */
public interface IFlowCallbackService {

    /**
     * 处理回传
     *
     * <p>定位不到档案时直接返回（不报错），避免基座无休止重推【需求 5.3】。
     *
     * @param dto 回传报文
     * @return 是否实际更新了档案
     */
    boolean handle(FlowCallbackDTO dto);
}
