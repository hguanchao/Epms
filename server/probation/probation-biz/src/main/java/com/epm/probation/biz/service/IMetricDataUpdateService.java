package com.epm.probation.biz.service;

import com.epm.probation.api.entity.Employee;

import java.util.Collection;

/**
 * 试用期员工考核数据更新服务
 *
 * <p>只更新「关键考核数据」：集合在方案匹配时由指标/标准/传值三类引用去重生成，
 * 不在这里反查配置。冻结与取数都按数据项判定，一个员工里可以同时有冻结项和更新项。
 */
public interface IMetricDataUpdateService {

    /**
     * 批量更新员工考核数据
     *
     * @param employees 员工主档集合，通常是 02:00 任务的一批
     * @return 实际写入的数据行数（含显式空值）
     */
    int update(Collection<Employee> employees);
}
