package com.epm.probation.biz.service;

import com.epm.probation.api.dto.adjust.BatchSchemeAdjustDTO;
import com.epm.probation.api.vo.BatchAdjustResultVO;

/**
 * 批量方案调整服务
 */
public interface IEmployeeSchemeAdjustService {

    /**
     * 批量重新匹配
     *
     * @param body 员工列表
     * @return 成功数与逐条失败原因
     */
    BatchAdjustResultVO rematch(BatchSchemeAdjustDTO body);

    /**
     * 批量指定方案
     *
     * @param body 员工列表与方案
     * @return 成功数与逐条失败原因
     */
    BatchAdjustResultVO assign(BatchSchemeAdjustDTO body);
}
