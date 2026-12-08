package com.epm.probation.biz.service;

import com.epm.probation.api.dto.MockStaffSyncDTO;

/**
 * 模拟基座员工同步服务
 */
public interface IStaffSyncService {

    /**
     * 接收一批员工副本并 upsert
     *
     * @param body 同步报文
     * @return 写入条数
     */
    int sync(MockStaffSyncDTO body);
}
