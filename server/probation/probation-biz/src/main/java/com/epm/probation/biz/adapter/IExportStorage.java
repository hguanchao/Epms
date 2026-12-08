package com.epm.probation.biz.adapter;

import java.nio.file.Path;

/**
 * 导出文件存储边界
 *
 * <p>一期落地本地目录实现，后续接入 MinIO 只换实现，不改任务表与下载接口。
 */
public interface IExportStorage {

    /**
     * 保存文件并返回访问地址
     */
    String save(String taskNo, byte[] content);

    /**
     * 按任务编号定位文件；不存在返回 null
     */
    Path resolve(String taskNo);

    /**
     * 删除文件
     */
    void delete(String taskNo);
}
