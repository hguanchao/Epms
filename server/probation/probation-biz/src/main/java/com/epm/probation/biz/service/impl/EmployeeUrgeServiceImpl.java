package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.UrgeCandidate;
import com.epm.probation.api.dto.UrgeDTO;
import com.epm.probation.api.dto.UrgeJobSummary;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.api.vo.UrgeResultVO;
import com.epm.probation.biz.adapter.INotifyComposer;
import com.epm.probation.biz.adapter.INotifyComposer.ComposeResult;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.domain.BatchAdjustValidator;
import com.epm.probation.biz.domain.BatchAdjustValidator.Validation;
import com.epm.probation.biz.domain.UrgeContentBuilder;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.mapper.NotifyLogMapper;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeeUrgeService;
import com.epm.probation.biz.service.INotifyDispatcher;
import com.epm.probation.biz.service.INotifyLogService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 事项催办实现
 *
 * <p>按执行人汇总成一条，覆盖其全部进行中/已超期环节。手动催办不受
 * 「同天不重复」限制，日志 data_id 带唯一后缀避开表唯一键；定时催办受该限制，
 * 先按唯一键抢占当天名额。
 *
 * <p>投递走本地消息表：先记账再投递，失败由补偿任务重投，保证不丢。
 */
@Slf4j
@AllArgsConstructor
@Service
public class EmployeeUrgeServiceImpl implements IEmployeeUrgeService {

    /**
     * 通知类型：催办
     */
    private static final int NOTIFY_URGE = 1;

    private static final int CONTENT_MAX_LENGTH = 2000;

    private final IEmployeeDataScopeService dataScopeService;

    private final EmpNodeMapper nodeMapper;

    private final INotifyComposer composer;

    private final INotifyDispatcher dispatcher;

    private final INotifyLogService notifyLogService;

    private final NotifyLogMapper notifyLogMapper;

    @Override
    public UrgeResultVO urge(UrgeDTO body) {
        Validation validation = BatchAdjustValidator.check(
                body == null ? null : body.getDataIds(), 200);
        if (!validation.allowed()) {
            throw new ServiceException(validation.reason());
        }
        for (String dataId : validation.dataIds()) {
            if (!dataScopeService.canAccess(dataId)) {
                throw new ServiceException("无数据权限");
            }
        }
        Map<String, List<UrgeCandidate>> groups = groupByReceiver(
                nodeMapper.selectUrgeCandidates(validation.dataIds()));
        UrgeResultVO result = new UrgeResultVO();
        int nodeCount = 0;
        for (List<UrgeCandidate> items : groups.values()) {
            nodeCount += items.size();
        }
        result.setNodeCount(nodeCount);
        result.setReceiverCount(groups.size());
        long suffix = System.currentTimeMillis();
        for (Map.Entry<String, List<UrgeCandidate>> entry : groups.entrySet()) {
            SendOutcome outcome = send(entry.getValue(), entry.getKey(), suffix);
            if (outcome == SendOutcome.SENT) {
                result.setSuccessCount(result.getSuccessCount() + 1);
            } else {
                result.setFailCount(result.getFailCount() + 1);
            }
        }
        return result;
    }

    @Override
    public UrgeJobSummary urgeScheduled(List<String> dataIds) {
        Map<String, List<UrgeCandidate>> groups = groupByReceiver(
                nodeMapper.selectUrgeCandidates(dataIds));
        int sent = 0;
        int skipped = 0;
        int failed = 0;
        int nodeCount = 0;
        for (Map.Entry<String, List<UrgeCandidate>> entry : groups.entrySet()) {
            nodeCount += entry.getValue().size();
            UrgeCandidate first = entry.getValue().get(0);
            if (urgedToday(first.getDataId(), entry.getKey())) {
                skipped++;
                continue;
            }
            SendOutcome outcome = send(entry.getValue(), entry.getKey(), null);
            if (outcome == SendOutcome.SENT) {
                sent++;
            } else if (outcome == SendOutcome.SKIPPED) {
                skipped++;
            } else {
                failed++;
            }
        }
        return new UrgeJobSummary(sent, skipped, failed, nodeCount);
    }

    private Map<String, List<UrgeCandidate>> groupByReceiver(List<UrgeCandidate> candidates) {
        Map<String, List<UrgeCandidate>> byReceiver = new LinkedHashMap<>();
        for (UrgeCandidate candidate : candidates) {
            if (StrUtil.isBlank(candidate.getExecutorId())) {
                continue;
            }
            byReceiver.computeIfAbsent(candidate.getExecutorId(), key -> new ArrayList<>())
                    .add(candidate);
        }
        return byReceiver;
    }

    /**
     * 组装并投递一条催办
     */
    private SendOutcome send(List<UrgeCandidate> items, String receiverId, Long suffix) {
        String receiverName = items.get(0).getExecutorName();
        String content = UrgeContentBuilder.build(items);
        ComposeResult composed = composer.compose(receiverId, receiverName, content);
        if (!composed.ok()) {
            writeDeadLog(items.get(0).getDataId(), suffix, receiverId, receiverName,
                    content, composed.failReason());
            return SendOutcome.FAILED;
        }
        try {
            NotifyResult result = dispatcher.dispatch(
                    buildLog(items.get(0).getDataId(), suffix, receiverId, receiverName, content),
                    composed.message());
            return result.success() ? SendOutcome.SENT : SendOutcome.FAILED;
        } catch (DuplicateKeyException ignored) {
            // job 并发分片同时命中同一接收人：唯一键兜底，视为已催过
            return SendOutcome.SKIPPED;
        }
    }

    private NotifyLog buildLog(String dataId, Long suffix, String receiverId,
                               String receiverName, String content) {
        NotifyLog entity = new NotifyLog();
        // 唯一键 (data_id, notify_type, biz_date, receiver_id)：手动催办加后缀避开同天限制
        entity.setDataId(suffix == null ? dataId : dataId + "#URGE" + suffix);
        entity.setNotifyType(NOTIFY_URGE);
        entity.setBizDate(DateUtil.now());
        entity.setReceiverId(receiverId);
        entity.setReceiverName(receiverName);
        entity.setChannel("MAIL");
        entity.setContent(truncate(content));
        entity.setSendTime(DateUtil.now());
        return entity;
    }

    /**
     * 缺邮箱等永久性失败：直接置死信，不留待补偿空转
     */
    private void writeDeadLog(String dataId, Long suffix, String receiverId, String receiverName,
                              String content, String reason) {
        NotifyLog entity = buildLog(dataId, suffix, receiverId, receiverName, content);
        entity.setStatus(NotifyStatusConst.DEAD);
        entity.setFailReason(reason);
        try {
            notifyLogService.record(entity);
        } catch (DuplicateKeyException ignored) {
            log.info("催办失败日志已存在，跳过 dataId={}, receiverId={}", dataId, receiverId);
        }
    }

    private boolean urgedToday(String dataId, String receiverId) {
        Long count = notifyLogMapper.selectCount(
                Wrappers.<NotifyLog>lambdaQuery()
                        .eq(NotifyLog::getDataId, dataId)
                        .eq(NotifyLog::getNotifyType, NOTIFY_URGE)
                        .apply("biz_date = CURDATE()")
                        .eq(NotifyLog::getReceiverId, receiverId));
        return count != null && count > 0;
    }

    private String truncate(String content) {
        if (content == null) {
            return null;
        }
        return content.length() <= CONTENT_MAX_LENGTH
                ? content : content.substring(0, CONTENT_MAX_LENGTH);
    }

    /**
     * 单次发送结果
     */
    private enum SendOutcome {
        /**
         * 已投递（本地直发成功或已入 MQ）
         */
        SENT,
        /**
         * 同天已催过，幂等跳过
         */
        SKIPPED,
        /**
         * 投递或组装失败
         */
        FAILED
    }
}
