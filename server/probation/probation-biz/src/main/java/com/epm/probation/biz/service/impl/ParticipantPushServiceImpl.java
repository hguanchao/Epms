package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.MockParticipantPushDTO;
import com.epm.probation.api.entity.MetricPush;
import com.epm.probation.biz.mapper.MetricPushMapper;
import com.epm.probation.biz.service.IParticipantPushService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 模拟参才推送实现
 *
 * <p>唯一键 (emp_id, metric_code, biz_date)：同日重复推送按覆盖处理（先删后插），
 * 与参才"按日全量覆盖"的语义一致。
 *
 * <p>删除与写入都按批提交：开放接口一次可能推几百上千条，逐条执行就是 2N 条语句，
 * 事务持有连接的时间被成倍拉长，并发上来直接把连接池占住。
 */
@AllArgsConstructor
@Service
public class ParticipantPushServiceImpl implements IParticipantPushService {

    /**
     * 单批处理条数，兼顾 SQL 长度与单次往返的收益
     */
    private static final int BATCH_SIZE = 500;

    private final MetricPushMapper pushMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int push(MockParticipantPushDTO body) {
        if (body == null || body.getRecords() == null || body.getRecords().isEmpty()) {
            throw new ServiceException("推送记录不能为空");
        }
        LocalDate bizDate = body.getBizDate() == null ? LocalDate.now() : body.getBizDate();
        String batchNo = StrUtil.isBlank(body.getBatchNo()) ? "MOCK" + IdWorker.getId() : body.getBatchNo();
        // 先整体校验再落库：不能写到一半才发现某条缺字段，那批数据已经删了旧值
        List<MetricPush> rows = new ArrayList<>(body.getRecords().size());
        for (MockParticipantPushDTO.Record record : body.getRecords()) {
            if (record == null || StrUtil.isBlank(record.getEmpId())
                    || StrUtil.isBlank(record.getMetricCode())) {
                throw new ServiceException("推送记录的员工ID与指标编码不能为空");
            }
            rows.add(toEntity(record, batchNo, bizDate));
        }
        for (int from = 0; from < rows.size(); from += BATCH_SIZE) {
            List<MetricPush> chunk = rows.subList(from, Math.min(from + BATCH_SIZE, rows.size()));
            pushMapper.deleteBatchByBizDate(bizDate, chunk);
            pushMapper.insertBatch(chunk);
        }
        return rows.size();
    }

    /**
     * 记录转实体
     *
     * @param record  推送记录
     * @param batchNo 批次号
     * @param bizDate 业务日期
     * @return 落地实体
     */
    private MetricPush toEntity(MockParticipantPushDTO.Record record, String batchNo, LocalDate bizDate) {
        MetricPush entity = new MetricPush();
        entity.setId(IdWorker.getId());
        entity.setBatchNo(batchNo);
        entity.setEmpId(record.getEmpId());
        entity.setMetricCode(record.getMetricCode());
        entity.setNumValue(record.getNumValue());
        entity.setTextValue(record.getTextValue());
        entity.setExcluded(Boolean.TRUE.equals(record.getExcluded()) ? 1 : 0);
        entity.setBizDate(bizDate);
        entity.setCreateTime(DateUtil.now());
        entity.setUpdateTime(DateUtil.now());
        return entity;
    }
}
