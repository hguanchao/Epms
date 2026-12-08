package com.epm.probation.biz.adapter;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.probation.api.dto.MetricFetchValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.MetricDict;
import com.epm.probation.api.entity.MetricPush;
import com.epm.probation.biz.mapper.MetricPushMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * 参才推送取数适配器
 *
 * <p>从落地表读取最新一条（按业务日倒序）推送值。剔除名单返回"不考核"文本值——
 * 它是有效结果，校验时算有值【需求 TC-43】。
 *
 * <p>指标编码集合缓存 60s，避免 02:00 任务对每个员工每个指标都查一次字典；
 * 推送值与员工强相关，仍是单条查询，真实渠道接入后可按员工批量预加载优化。
 */
@Component
@RequiredArgsConstructor
public class PushMetricSourceAdapter implements IMetricSourceAdapter {

    private static final long CODE_CACHE_MILLIS = 60_000L;

    private static final String EXCLUDED_TEXT = "不考核";

    private final MetricPushMapper pushMapper;

    private volatile Set<String> cachedCodes = Set.of();

    private volatile long cacheLoadedAt;

    @Override
    public boolean supports(MetricDict dict) {
        return dict != null && dict.getMetricCode() != null && codes().contains(dict.getMetricCode());
    }

    @Override
    public MetricFetchValue fetch(Employee employee, MetricDict dict) {
        MetricPush latest = latest(employee.getEmpId(), dict.getMetricCode());
        if (latest == null) {
            return MetricFetchValue.absent();
        }
        String period = latest.getBizDate() == null ? null : latest.getBizDate().toString();
        if (Integer.valueOf(1).equals(latest.getExcluded())) {
            return MetricFetchValue.text(EXCLUDED_TEXT, period);
        }
        if (latest.getNumValue() != null) {
            return MetricFetchValue.num(latest.getNumValue(), period);
        }
        if (latest.getTextValue() != null) {
            return MetricFetchValue.text(latest.getTextValue(), period);
        }
        return MetricFetchValue.absent();
    }

    @Override
    public boolean excluded(Employee employee, MetricDict dict) {
        MetricPush latest = latest(employee.getEmpId(), dict.getMetricCode());
        return latest != null && Integer.valueOf(1).equals(latest.getExcluded());
    }

    private MetricPush latest(String empId, String metricCode) {
        return pushMapper.selectOne(Wrappers.<MetricPush>lambdaQuery()
                .eq(MetricPush::getEmpId, empId)
                .eq(MetricPush::getMetricCode, metricCode)
                .orderByDesc(MetricPush::getBizDate)
                .orderByDesc(MetricPush::getId)
                .last("LIMIT 1"));
    }

    private Set<String> codes() {
        long now = System.currentTimeMillis();
        if (now - cacheLoadedAt > CODE_CACHE_MILLIS) {
            cachedCodes = new HashSet<>(pushMapper.selectMetricCodes());
            cacheLoadedAt = now;
        }
        return cachedCodes;
    }
}
