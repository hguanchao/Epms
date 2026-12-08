package com.epm.probation.biz.service;

import com.epm.probation.api.dto.RegularCheckResult;
import com.epm.probation.api.dto.open.RegularCheckDTO;

/**
 * 转正校验服务（供基座三入口调用）
 */
public interface IRegularCheckService {

    /**
     * 判断是否放行基座自行发起转正
     *
     * @param dto 校验请求
     * @return 校验结果
     */
    RegularCheckResult check(RegularCheckDTO dto);
}
