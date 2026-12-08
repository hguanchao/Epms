package com.epm.probation.biz.service;

import com.epm.probation.api.dto.UrgeDTO;
import com.epm.probation.api.dto.UrgeJobSummary;
import com.epm.probation.api.vo.UrgeResultVO;

import java.util.List;

/**
 * 事项催办服务
 */
public interface IEmployeeUrgeService {

    /**
     * 按执行人汇总催办
     *
     * @param body 员工列表
     * @return 催办统计
     */
    UrgeResultVO urge(UrgeDTO body);

    /**
     * 08:00 定时催办
     *
     * <p>与手动催办的差异：受「同天同一接收人对同一员工只催一次」限制
     * （通知日志唯一键天然去重）；发送前先抢占当天名额，发送失败记录失败原因。
     *
     * @param dataIds 候选员工数据ID
     * @return 执行汇总
     */
    UrgeJobSummary urgeScheduled(List<String> dataIds);
}
