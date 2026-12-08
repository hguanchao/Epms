package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.channel.ParticipantMetricRecord;
import com.epm.probation.api.entity.MetricPush;
import com.epm.probation.biz.mapper.MetricPushMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 落地表渠道：读取模拟推送（或真实渠道落库后）的指标记录
 *
 * <p>QD-29 未定稿期间它就是"参才渠道"；真实渠道接入后新增 HTTP 实现，
 * 本实现可保留为本地联调通道。
 */
@Component
@AllArgsConstructor
public class StagingParticipantChannel implements IParticipantChannel {

    private final MetricPushMapper pushMapper;

    @Override
    public String channelName() {
        return "STAGING";
    }

    @Override
    public List<ParticipantMetricRecord> pull(LocalDate bizDate) {
        List<MetricPush> rows = pushMapper.selectList(Wrappers.<MetricPush>lambdaQuery()
                .eq(MetricPush::getBizDate, bizDate));
        return rows.stream().map(row -> {
            ParticipantMetricRecord record = new ParticipantMetricRecord();
            record.setEmpId(row.getEmpId());
            record.setMetricCode(row.getMetricCode());
            record.setNumValue(row.getNumValue());
            record.setTextValue(row.getTextValue());
            record.setExcluded(Integer.valueOf(1).equals(row.getExcluded()));
            record.setBizDate(row.getBizDate());
            return record;
        }).toList();
    }
}
