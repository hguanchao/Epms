package com.epm.probation.biz.service;

import com.epm.probation.api.dto.MockParticipantPushDTO;

/**
 * 模拟参才推送服务
 */
public interface IParticipantPushService {

    /**
     * 接收一批推送并落库（同日同员工同指标覆盖）
     *
     * @param body 推送报文
     * @return 落库条数
     */
    int push(MockParticipantPushDTO body);
}
