package com.epm.probation.biz.service;

import com.epm.probation.api.dto.StandardAchieveResult;
import com.epm.probation.api.enums.StandardAchieveEnum;

import java.util.Map;

/**
 * 员工转正标准达成状态服务
 */
public interface IStandardStateService {

    /**
     * 按判定结果覆盖写
     *
     * <p>物理删除后重建：标准配置可能发版，旧标准行不应残留；
     * 且唯一键 {@code (data_id, standard_id)} 下逻辑删除行仍占键。
     *
     * @param dataId 数据ID
     * @param result 判定结果
     */
    void replace(String dataId, StandardAchieveResult result);

    /**
     * 查询达成状态
     *
     * @param dataId 数据ID
     * @return 标准行 id 到达成状态的映射
     */
    Map<Long, StandardAchieveEnum> states(String dataId);

    /**
     * 延期转正后重置为待判定，等 03:00 任务按新周期重算
     *
     * @param dataId 数据ID
     */
    void resetToPending(String dataId);
}
