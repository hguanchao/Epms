package com.epm.probation.biz.service;

import com.epm.probation.api.dto.FlowLaunchResult;

/**
 * 转正发起服务
 *
 * <p>自动（06:00）与手动（管理端）共用同一条链路，只在幂等防护上区分：
 * 自动发起受「已有单据 / 当日已发起」限制，人工重新发起可以更新原单据【设计 4.6.5】。
 */
public interface IEmployeeLaunchService {

    /**
     * 发起转正
     *
     * <p>链路：前置校验 → 完整性阻断 → 强制汇算 → 标准达成与 AI 结果 → 传值组装
     * → 网关发起 → 留存单据 / 置发起失败。前置不满足时返回跳过结果，不写任何数据。
     *
     * @param dataId 数据ID
     * @param manual 是否人工发起
     * @return 发起结果；前置跳过时 {@code null}
     */
    FlowLaunchResult launch(String dataId, boolean manual);
}
