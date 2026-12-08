package com.epm.probation.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.probation.api.dto.query.EmployeeAdminQuery;
import com.epm.probation.api.vo.EmployeeDetailVO;
import com.epm.probation.api.vo.EmployeeListVO;
import com.epm.probation.api.vo.ProbationSummaryVO;

/**
 * 管理端试用期查询服务
 *
 * <p>只读聚合。所有入口先做数据范围校验：列表与统计把范围下推到 SQL，
 * 详情先判对象级可见性再读——不能只靠列表过滤挡住按 dataId 的直接访问【设计 8.1】。
 */
public interface IEmployeeAdminQueryService {

    /**
     * 员工列表
     *
     * @param query 查询条件
     * @return 分页列表
     */
    IPage<EmployeeListVO> pageList(EmployeeAdminQuery query);

    /**
     * 6 个指标卡
     *
     * @return 汇总；缓存 60s，任务执行期间不使用缓存
     */
    ProbationSummaryVO summary();

    /**
     * 详情抽屉
     *
     * @param dataId          数据ID
     * @param showConsistency 是否展示 AI 一致性（非试用中 tab 进入时为 true）
     * @return 详情；不可见时返回 null
     */
    EmployeeDetailVO detail(String dataId, boolean showConsistency);
}
