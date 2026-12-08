package com.epm.probation.biz.adapter;

import java.util.List;

/**
 * 导出数据提供方
 *
 * <p>列表、部门统计、考核明细各自提供表头与数据行，导出服务只负责写文件与任务状态。
 */
public interface IExportDataProvider {

    /**
     * 导出类型编码
     */
    String type();

    /**
     * 表头；考核明细按方案动态生成
     *
     * @param queryJson 查询条件快照
     */
    List<String> headers(String queryJson);

    /**
     * 按查询条件快照生成数据行
     *
     * <p>行数上限必须下推到 SQL：等全量查回来再判上限，超限的请求已经把内存占满了，
     * 判出来也来不及。约定实现方最多取 {@code maxRows + 1} 行，多出的那一行
     * 只用于让调用方判定「确实超限」，不写进文件。
     *
     * @param queryJson 查询条件 JSON
     * @param maxRows   本次导出允许的最大行数
     * @return 数据行，最多 maxRows + 1 行
     */
    List<List<Object>> rows(String queryJson, int maxRows);
}
