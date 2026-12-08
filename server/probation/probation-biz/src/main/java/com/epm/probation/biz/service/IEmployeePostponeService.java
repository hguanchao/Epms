package com.epm.probation.biz.service;

import com.epm.probation.api.dto.adjust.PostponeDTO;
import com.epm.probation.api.vo.PostponeResultVO;

/**
 * 管理端延期转正服务
 */
public interface IEmployeePostponeService {

    /**
     * 延期转正
     *
     * @param dataId 数据ID
     * @param body   新预计转正时间
     * @return 延期后的日期与退回标记
     */
    PostponeResultVO postpone(String dataId, PostponeDTO body);
}
