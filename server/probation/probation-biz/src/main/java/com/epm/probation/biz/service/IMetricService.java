package com.epm.probation.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.dto.MetricDTO;
import com.epm.probation.api.dto.query.MetricQuery;
import com.epm.probation.api.entity.Metric;
import com.epm.probation.api.entity.MetricScoreCond;
import com.epm.probation.api.entity.MetricScoreRule;
import com.epm.probation.api.vo.MetricVO;

import java.util.Collection;
import java.util.List;

/**
 * 指标配置服务
 *
 * <p>指标是版本化配置：编辑不覆盖旧行，而是生成新版本行，旧版本降级为历史版。
 * 已匹配员工的 {@code ep_emp_config_ref} 指向旧版本行 id，因此改指标不会影响
 * 任何已生成的数据【需求 5.1】。
 */
public interface IMetricService extends IService<Metric> {

    /**
     * 分页查询当前版指标
     *
     * @param query 查询条件
     * @return 分页结果，不含得分规则明细
     */
    IPage<MetricVO> pageList(MetricQuery query);

    /**
     * 查询指标详情（含规则与条件）
     *
     * @param id 指标当前版行id
     * @return 指标详情
     */
    MetricVO detail(Long id);

    /**
     * 新增或发布新版本
     *
     * @param body 指标配置
     * @return 是否成功
     */
    boolean save(MetricDTO body);

    /**
     * 启用或停用指标
     *
     * @param id     指标当前版行id
     * @param status 1启用 0停用
     * @return 是否成功
     */
    boolean updateStatus(Long id, Integer status);

    /**
     * 删除指标（逻辑删除当前版）
     *
     * @param ids 指标当前版行id列表
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 批量查询指标的得分规则
     *
     * <p>规则是指标的聚合内部数据，外部（模板、方案）不该直接读
     * {@code ep_metric_score_rule}，统一从这里取，表结构变化时只改一处。
     *
     * @param metricIds 指标版本行id集合
     * @return 规则列表，按指标与规则序号升序
     */
    List<MetricScoreRule> listRules(Collection<Long> metricIds);

    /**
     * 批量查询规则条件
     *
     * @param ruleIds 规则id集合
     * @return 条件列表，按规则与条件序号升序
     */
    List<MetricScoreCond> listConds(Collection<Long> ruleIds);
}
