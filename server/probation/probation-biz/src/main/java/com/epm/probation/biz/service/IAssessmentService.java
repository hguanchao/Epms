package com.epm.probation.biz.service;

import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.entity.EmpMetricValue;

import java.util.List;

/**
 * 试用期评估汇算服务
 *
 * <p>三个触发点（结果确认完成、03:00 补算、发起前强制重算）都调用同一个方法，
 * 靠 {@code calcSource} 区分来源。落库是幂等覆盖：同一员工只有一份汇算结果，
 * 得分位按指标版本行 id 覆盖，不会因为重跑多出记录。
 */
public interface IAssessmentService {

    /**
     * 汇算并落库
     *
     * @param dataId     数据ID
     * @param calcSource 触发来源，见 {@link com.epm.probation.api.enums.CalcSourceEnum}
     * @return 汇算结果；员工不存在或未设评估事项时返回 null
     */
    AssessmentCalculation calculate(String dataId, Integer calcSource);

    /**
     * 读取员工全部考核数据
     *
     * <p>汇算、标准达标判定、流程传值组装三处都要读同一份数据，收在这里避免
     * 三个调用方各自注入 Mapper、各自拼查询条件。
     *
     * @param dataId 数据ID
     * @return 考核数据列表，无数据时返回空列表
     */
    List<EmpMetricValue> values(String dataId);
}
