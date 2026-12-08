package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.probation.api.dto.query.EmployeeAdminQuery;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.vo.EmployeeListVO;
import com.epm.probation.api.vo.ProbationSummaryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 试用期员工主档数据访问
 */
@Mapper
public interface EmployeeMapper extends BaseMapper<Employee> {

    /**
     * 查询需要更新考核数据的员工（02:00 任务）
     *
     * <p>游标分页：任务只写子表、不改员工主档，游标不会因本任务失效。
     *
     * @param lastId     上一批最大主键
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @param limit      单批条数
     * @return 员工主档
     */
    List<Employee> selectUpdateCandidates(@Param("lastId") long lastId,
                                          @Param("shardIndex") int shardIndex,
                                          @Param("shardTotal") int shardTotal,
                                          @Param("limit") int limit);

    /**
     * 查询需要做标准达成判定的员工（03:00 任务）
     *
     * <p>范围：试用中 + 流程状态三类 + 已匹配方案 + 评估中或未涉及（匹配异常的没有标准）。
     *
     * @param lastId     上一批最大主键
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @param limit      单批条数
     * @return 员工主档
     */
    List<Employee> selectStandardCandidates(@Param("lastId") long lastId,
                                            @Param("shardIndex") int shardIndex,
                                            @Param("shardTotal") int shardTotal,
                                            @Param("limit") int limit);

    /**
     * 查询需要自动发起的员工（06:00 任务）
     *
     * <p>时间条件放在 SQL 里，避免把全量试用员工捞到内存再过滤。
     * 兜底分支由 {@code scoredOnly} 控制：03:00 未完成时只处理已出分员工。
     *
     * @param lastId     上一批最大主键
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @param limit      单批条数
     * @param scoredOnly 是否只查已出分员工
     * @return 员工主档
     */
    List<Employee> selectLaunchCandidates(@Param("lastId") long lastId,
                                          @Param("shardIndex") int shardIndex,
                                          @Param("shardTotal") int shardTotal,
                                          @Param("limit") int limit,
                                          @Param("scoredOnly") boolean scoredOnly);

    /**
     * 管理端列表（4 tab + 13 项筛选 + 数据范围）
     *
     * <p>分页由 MyBatis-Plus 分页插件处理，count 与 list 共用同一 SQL 条件，
     * 避免两个口径不一致导致页数跳动【设计 8.3】。
     *
     * @param page      分页参数
     * @param query     查询条件
     * @param deptIds   可见部门ID；null 表示全部
     * @return 列表分页
     */
    IPage<EmployeeListVO> selectAdminList(IPage<?> page,
                                          @Param("q") EmployeeAdminQuery query,
                                          @Param("deptIds") List<String> deptIds);

    /**
     * 试用中 6 个指标卡（一条聚合 SQL）
     *
     * @param deptIds 可见部门ID；null 表示全部
     * @return 汇总
     */
    ProbationSummaryVO selectSummary(@Param("deptIds") List<String> deptIds);

    /**
     * 按与列表完全相同的筛选导出员工
     *
     * @param query   查询条件
     * @param deptIds 数据范围部门，null 表示全部
     * @param limit   行数上限，由导出服务按配置传入
     */
    List<EmployeeListVO> selectAdminExport(@Param("q") EmployeeAdminQuery query,
                                           @Param("deptIds") List<String> deptIds,
                                           @Param("limit") int limit);

    /**
     * 08:30 预警候选：即将到期（剩余 0~days 天）
     */
    List<Employee> selectDueSoonCandidates(@Param("lastId") long lastId,
                                          @Param("shardIndex") int shardIndex,
                                          @Param("shardTotal") int shardTotal,
                                          @Param("days") int days,
                                          @Param("limit") int limit);

    /**
     * 08:30 预警候选：已到期但流程未推进（待发起/待提交/发起失败/已删除）
     */
    List<Employee> selectOverdueCandidates(@Param("lastId") long lastId,
                                          @Param("shardIndex") int shardIndex,
                                          @Param("shardTotal") int shardTotal,
                                          @Param("limit") int limit);
}
