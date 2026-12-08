package com.epm.probation.biz.service;

import com.epm.probation.api.dto.adjust.MetricAdjustSaveDTO;
import com.epm.probation.api.vo.MetricAdjustVO;

/**
 * 管理端数据调整服务
 *
 * <p>本系统是考核数据的只读方，唯一写入例外就是这里；写入必须留日志并重置校验状态。
 */
public interface IEmployeeAdjustmentService {

    /**
     * 读取调整抽屉
     *
     * @param dataId 数据ID
     * @return 抽屉数据；无数据权限或状态不允许时返回 null
     */
    MetricAdjustVO list(String dataId);

    /**
     * 保存调整
     *
     * @param dataId 数据ID
     * @param body   调整内容
     * @throws com.epm.common.core.exception.ServiceException 无权限、状态不允许、
     *                                                        数据不在范围内或取值非法
     */
    void save(String dataId, MetricAdjustSaveDTO body);
}
