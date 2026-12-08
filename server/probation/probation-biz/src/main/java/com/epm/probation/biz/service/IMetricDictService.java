package com.epm.probation.biz.service;

import com.epm.probation.api.entity.MetricDict;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 考核数据口径字典服务
 *
 * <p>字典是多个聚合共用的参考数据（指标规则、方案标准、流程传值都要查名称），
 * 所以单独成服务，避免每个服务各自注入 {@code MetricDictMapper} 重复写同一段查询。
 */
public interface IMetricDictService {

    /**
     * 按编码批量查询字典
     *
     * @param codes 考核数据编码集合
     * @return 字典列表；codes 为空时返回空列表
     */
    List<MetricDict> listByCodes(Collection<String> codes);

    /**
     * 编码到名称的映射
     *
     * <p>字典未导入时返回空映射，调用方回退为编码展示——不能因为字典空就让配置保存失败（QD-22）。
     *
     * @param codes 编码集合
     * @return 编码到名称
     */
    Map<String, String> nameMap(Collection<String> codes);

    /**
     * 编码到获取方式的映射
     *
     * <p>用于「${数据}：${获取方式}」展示；字典缺该字段时不放进映射。
     *
     * @param codes 编码集合
     * @return 编码到获取方式
     */
    Map<String, String> fetchModeMap(Collection<String> codes);
}
