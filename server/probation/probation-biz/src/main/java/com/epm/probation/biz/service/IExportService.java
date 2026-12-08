package com.epm.probation.biz.service;

import com.epm.probation.api.vo.ExportTaskVO;

/**
 * 异步导出服务
 */
public interface IExportService {

    /**
     * 创建导出任务
     *
     * @param exportType 导出类型
     * @param queryJson  查询条件快照
     * @param requestId  幂等键，可空
     * @return 任务编号
     */
    String create(String exportType, String queryJson, String requestId);

    /**
     * 查询任务状态（仅发起人可见）
     */
    ExportTaskVO detail(String taskNo);

    /**
     * 清理已过期文件（删除磁盘文件并把任务置为已过期清理）
     *
     * @param limit 单批条数
     * @return 清理条数
     */
    int cleanExpired(int limit);
}
