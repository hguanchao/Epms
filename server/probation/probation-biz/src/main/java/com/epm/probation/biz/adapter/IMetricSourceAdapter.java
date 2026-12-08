package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.MetricFetchValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.MetricDict;

/**
 * 外部考核数据源适配器
 *
 * <p>参才、参测、数仓的取数契约尚未定稿（设计 4.4.3、QD-29），这里先把边界固定下来：
 * 更新服务只认这个接口，不把任何外部系统的字段结构渗进业务代码。没有适配器命中时
 * 返回「未取到」，更新服务会保留原值——宁可数据陈旧，也不造一个数进去。
 */
public interface IMetricSourceAdapter {

    /**
     * 该适配器是否负责这项数据
     *
     * @param dict 数据口径字典
     * @return true 表示由本适配器取数
     */
    boolean supports(MetricDict dict);

    /**
     * 取数
     *
     * @param employee 员工主档
     * @param dict     数据口径字典
     * @return 取数结果；无数据时返回 {@link MetricFetchValue#absent()}
     */
    MetricFetchValue fetch(Employee employee, MetricDict dict);

    /**
     * 是否命中剔除名单
     *
     * <p>命中后写 {@code text_value='不考核'} 且 {@code has_value=1}——它是有效结果，
     * 校验时算「有值」【需求 TC-43】。
     *
     * @param employee 员工主档
     * @param dict     数据口径字典
     * @return 是否剔除
     */
    default boolean excluded(Employee employee, MetricDict dict) {
        return false;
    }
}
