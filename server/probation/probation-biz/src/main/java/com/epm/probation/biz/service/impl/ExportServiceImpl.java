package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.cache.utils.RedisUtil;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.model.AuthUser;
import com.epm.common.security.utils.AuthUtil;
import com.epm.probation.api.entity.ExportTask;
import com.epm.probation.api.vo.ExportTaskVO;
import com.epm.probation.biz.adapter.IExportDataProvider;
import com.epm.probation.biz.adapter.IExportStorage;
import com.epm.probation.biz.config.ExportProperties;
import com.epm.probation.biz.domain.ExportCsvWriter;
import com.epm.probation.biz.mapper.ExportTaskMapper;
import com.epm.probation.biz.service.ExportLimitException;
import com.epm.probation.biz.service.IExportService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * 异步导出实现
 *
 * <p>创建接口只写任务行并投递线程池；文件生成、上传与状态回写都在后台线程完成。
 */
@Slf4j
@Service
public class ExportServiceImpl implements IExportService {

    private static final int STATUS_RUNNING = 1;

    private static final int STATUS_SUCCESS = 2;

    private static final int STATUS_FAILED = 3;

    /**
     * 已过期清理：文件已删除，任务记录保留供追溯
     */
    private static final int STATUS_EXPIRED = 4;

    private static final int FAIL_REASON_MAX = 500;

    private final ExportTaskMapper taskMapper;

    private final List<IExportDataProvider> providers;

    private final IExportStorage storage;

    private final ExportProperties properties;

    private final ThreadPoolTaskExecutor executor;

    public ExportServiceImpl(ExportTaskMapper taskMapper, List<IExportDataProvider> providers,
                             IExportStorage storage, ExportProperties properties,
                             @Qualifier("exportExecutor") ThreadPoolTaskExecutor executor) {
        this.taskMapper = taskMapper;
        this.providers = providers;
        this.storage = storage;
        this.properties = properties;
        this.executor = executor;
    }

    @Override
    public String create(String exportType, String queryJson, String requestId) {
        if (StrUtil.isBlank(exportType)
                || providers.stream().noneMatch(item -> item.type().equals(exportType))) {
            throw new ServiceException("不支持的导出类型");
        }
        AuthUser user = AuthUtil.getUser();
        String operatorId = user == null ? "system" : String.valueOf(user.getId());
        String operatorName = user == null ? null
                : (StrUtil.isNotBlank(user.getNickname()) ? user.getNickname() : user.getAccount());

        String taskNo = generateTaskNo();
        if (StrUtil.isNotBlank(requestId)) {
            String key = "epms:export:req:" + requestId;
            try {
                Boolean acquired = RedisUtil.setNx(key, taskNo, 24, TimeUnit.HOURS);
                if (Boolean.FALSE.equals(acquired)) {
                    String existing = RedisUtil.get(key);
                    if (StrUtil.isNotBlank(existing)) {
                        return existing;
                    }
                }
            } catch (Exception ex) {
                // Redis 故障时降级为不幂等，不能让导出整体不可用
                log.warn("导出幂等键写入失败，继续创建任务，requestId={}", requestId, ex);
            }
        }

        Long running = taskMapper.selectCount(Wrappers.<ExportTask>lambdaQuery()
                .eq(ExportTask::getOperatorId, operatorId)
                .eq(ExportTask::getStatus, STATUS_RUNNING));
        if (running != null && running >= properties.getMaxConcurrent()) {
            throw new ExportLimitException("导出任务并发上限为 " + properties.getMaxConcurrent() + " 个");
        }

        ExportTask task = new ExportTask();
        task.setId(IdWorker.getId());
        task.setTaskNo(taskNo);
        task.setExportType(exportType);
        task.setQueryParams(queryJson);
        task.setStatus(STATUS_RUNNING);
        task.setOperatorId(operatorId);
        task.setOperatorName(operatorName);
        taskMapper.insert(task);
        try {
            // 会话由 exportExecutor 的 TaskDecorator 带进池线程，这里不需要手工绑定
            executor.execute(() -> run(taskNo));
        } catch (RejectedExecutionException e) {
            // 队列已满时任务行已经落库，不立刻置失败的话会一直占着该用户的并发额度，
            // 之后所有导出都会被 maxConcurrent 挡住
            log.warn("导出队列已满，taskNo={}", taskNo, e);
            markFailed(task, "导出队列已满，请稍后重试");
            throw new ExportLimitException("导出任务排队已满，请稍后重试");
        }
        return taskNo;
    }

    @Override
    public ExportTaskVO detail(String taskNo) {
        if (StrUtil.isBlank(taskNo)) {
            return null;
        }
        ExportTask task = taskMapper.selectOne(Wrappers.<ExportTask>lambdaQuery()
                .eq(ExportTask::getTaskNo, taskNo));
        if (task == null) {
            return null;
        }
        AuthUser user = AuthUtil.getUser();
        String operatorId = user == null ? "system" : String.valueOf(user.getId());
        if (!operatorId.equals(task.getOperatorId())) {
            return null;
        }
        ExportTaskVO vo = new ExportTaskVO();
        vo.setTaskNo(task.getTaskNo());
        vo.setStatus(task.getStatus());
        vo.setFileName(task.getFileName());
        vo.setFileUrl(task.getFileUrl());
        vo.setFailReason(task.getFailReason());
        vo.setFinishTime(task.getFinishTime());
        vo.setExpireTime(task.getExpireTime());
        return vo;
    }

    /**
     * 后台生成文件
     */
    private void run(String taskNo) {
        ExportTask task = taskMapper.selectOne(Wrappers.<ExportTask>lambdaQuery()
                .eq(ExportTask::getTaskNo, taskNo));
        if (task == null) {
            return;
        }
        try {
            IExportDataProvider provider = providers.stream()
                    .filter(item -> item.type().equals(task.getExportType()))
                    .findFirst().orElseThrow(() -> new ServiceException("不支持的导出类型"));
            List<List<Object>> rows = provider.rows(task.getQueryParams(), properties.getMaxRows());
            if (rows.size() > properties.getMaxRows()) {
                throw new ServiceException("导出行数超过上限 " + properties.getMaxRows());
            }
            byte[] content = ExportCsvWriter.write(provider.headers(task.getQueryParams()), rows);
            String url = storage.save(taskNo, content);
            Date now = DateUtil.now();
            long ttl = properties.getExpireDays() * 24L * 3600 * 1000;
            taskMapper.update(null, Wrappers.<ExportTask>lambdaUpdate()
                    .eq(ExportTask::getId, task.getId())
                    .set(ExportTask::getStatus, STATUS_SUCCESS)
                    .set(ExportTask::getFileUrl, url)
                    .set(ExportTask::getFileName, taskNo + ".csv")
                    .set(ExportTask::getFileSize, (long) content.length)
                    .set(ExportTask::getFinishTime, now)
                    .set(ExportTask::getExpireTime, DateUtil.date(now.getTime() + ttl)));
        } catch (Exception ex) {
            log.error("导出任务失败，taskNo={}", taskNo, ex);
            String reason = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            markFailed(task, reason);
        }
    }

    /**
     * 把任务置为失败并记录原因
     *
     * @param task   任务行
     * @param reason 失败原因
     */
    private void markFailed(ExportTask task, String reason) {
        String text = reason == null ? "未知错误" : reason;
        taskMapper.update(null, Wrappers.<ExportTask>lambdaUpdate()
                .eq(ExportTask::getId, task.getId())
                .set(ExportTask::getStatus, STATUS_FAILED)
                .set(ExportTask::getFailReason,
                        text.length() > FAIL_REASON_MAX ? text.substring(0, FAIL_REASON_MAX) : text)
                .set(ExportTask::getFinishTime, DateUtil.now()));
    }

    @Override
    public int cleanExpired(int limit) {
        List<ExportTask> expired = taskMapper.selectList(Wrappers.<ExportTask>lambdaQuery()
                .eq(ExportTask::getStatus, STATUS_SUCCESS)
                .isNotNull(ExportTask::getExpireTime)
                .lt(ExportTask::getExpireTime, DateUtil.now())
                .orderByAsc(ExportTask::getExpireTime)
                .last("LIMIT " + Math.max(limit, 1)));
        int cleaned = 0;
        for (ExportTask task : expired) {
            try {
                storage.delete(task.getTaskNo());
            } catch (Exception e) {
                // 文件已不在或存储抖动：不阻断任务，记录后继续；状态推进避免天天重扫
                log.warn("导出文件删除失败，按已清理推进 taskNo={}", task.getTaskNo(), e);
            }
            taskMapper.update(null, Wrappers.<ExportTask>lambdaUpdate()
                    .eq(ExportTask::getId, task.getId())
                    .set(ExportTask::getStatus, STATUS_EXPIRED));
            cleaned++;
        }
        return cleaned;
    }

    private String generateTaskNo() {
        return "EXP" + DateUtil.format(DateUtil.now(), DateUtil.PURE_DATETIME_PATTERN)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
