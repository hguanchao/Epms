package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.entity.MetricDict;
import com.epm.probation.biz.mapper.MetricDictMapper;
import com.epm.probation.biz.service.IMetricDictService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 考核数据口径字典服务实现
 */
@Service
public class MetricDictServiceImpl extends ServiceImpl<MetricDictMapper, MetricDict>
        implements IMetricDictService {

    @Override
    public List<MetricDict> listByCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Collections.emptyList();
        }
        return list(Wrappers.<MetricDict>lambdaQuery().in(MetricDict::getMetricCode, codes));
    }

    @Override
    public Map<String, String> nameMap(Collection<String> codes) {
        return listByCodes(codes).stream()
                .collect(Collectors.toMap(MetricDict::getMetricCode, MetricDict::getMetricName, (a, b) -> a));
    }

    @Override
    public Map<String, String> fetchModeMap(Collection<String> codes) {
        return listByCodes(codes).stream()
                .filter(item -> StrUtil.isNotBlank(item.getFetchMode()))
                .collect(Collectors.toMap(MetricDict::getMetricCode, MetricDict::getFetchMode, (a, b) -> a));
    }
}
