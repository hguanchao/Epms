package com.epm.probation.biz.service;

import com.epm.probation.api.dto.VerifyOutcome;

/**
 * 考核数据完整性校验服务
 *
 * <p>指标类与标准类两次校验在内存里分别做，落库只有一个 {@code verify_status} 字段。
 * 校验本身幂等：同一份数据反复校验得到同一状态，不做「校验中」这种中间态。
 */
public interface IEmployeeVerificationService {

    /**
     * 校验并落库
     *
     * <p>方案未设评估事项时只校验标准类，指标类结果返回 null。
     *
     * @param dataId 数据ID
     * @return 校验结果；员工不存在时返回 null
     */
    VerifyOutcome verify(String dataId);

    /**
     * 发起前的阻断判定
     *
     * <p>先强制校验一次（此时数据可能已被调整），再返回阻断文案；返回 null 表示可发起。
     *
     * @param dataId 数据ID
     * @return 阻断文案，可发起时为 null
     */
    String blockMessage(String dataId);

    /**
     * 重置为待验证
     *
     * @param dataId 数据ID
     */
    void reset(String dataId);
}
