package com.epm.probation.biz.service;

import com.epm.probation.api.dto.adjust.PostponePlan;
import com.epm.probation.api.entity.Employee;

import java.time.LocalDate;

/**
 * 员工方案匹配与固化服务
 *
 * <p>匹配按需求 4.3.6 五步走：定类型 → 排候选 → 试适用人群 → 赋值并生成 → 固化。
 * 固化后员工与配置解耦：配置改版不影响已匹配员工，重匹配才重建。
 */
public interface IEmployeeSchemeService {

    /**
     * 按规则自动匹配方案并固化
     *
     * <p>入参用数据ID而不是实体：调用方（任职推送）在建档事务提交后调用，
     * 匹配本身要开自己的事务，不能和建档挤在同一个长事务里【设计 4.1.4】。
     *
     * <p>匹配不到时置「方案匹配异常」，不生成任何事项与标准，等人工指定方案【需求 5.1】。
     *
     * @param dataId 数据ID
     */
    void autoMatch(String dataId);

    /**
     * 按规则自动匹配方案并固化
     *
     * @param employee 员工主档（已在事务内的场景直接传入，省一次查询）
     */
    void autoMatch(Employee employee);

    /**
     * 计算延期后的日期与环节起止（只读，不落库）
     *
     * <p>前置条件与日期算法都在这里，调用方拿到计划后在一个事务里写入。
     *
     * @param dataId         数据ID
     * @param newRegularDate 新的预计转正时间
     * @return 重算计划
     */
    PostponePlan calculatePostpone(String dataId, LocalDate newRegularDate);

    /**
     * 管理端重新匹配：清空关联字段与执行进度后按规则重跑
     *
     * @param dataId 数据ID
     */
    void rematch(String dataId);

    /**
     * 管理端指定方案：校验启用与类型后按所选方案固化
     *
     * @param dataId   数据ID
     * @param schemeId 方案版本行id
     */
    void assign(String dataId, Long schemeId);
}
