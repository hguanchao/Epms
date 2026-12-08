package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.dto.NodeDueCandidate;
import com.epm.probation.api.dto.ScoreCandidate;
import com.epm.probation.api.dto.UrgeCandidate;
import com.epm.probation.api.entity.EmpNode;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 员工环节数据访问
 *
 * <p>跑批相关语句全部走 XML：条件里同时含 {@code CURDATE()}、分片取模与游标，
 * 用注解拼字符串会把业务口径埋进引号里，核对 4.3.4 的扫描条件时很难读。
 */
@Mapper
public interface EmpNodeMapper extends BaseMapper<EmpNode> {

    /**
     * 查询到期未完成、且所属员工仍处于「试用中 + 可自动确认流程状态」的环节
     *
     * <p>游标分页（{@code id > lastId}）而不是 offset：批次中若有更新不成功的行，
     * offset 会让它反复落回第一页，形成死循环。
     *
     * @param lastId     上一批的最大主键，首批传 0
     * @param shardIndex 分片序号，从 0 开始
     * @param shardTotal 分片总数，至少为 1
     * @param limit      单批条数
     * @return 候选环节
     */
    List<NodeDueCandidate> selectDueCandidates(@Param("lastId") long lastId,
                                               @Param("shardIndex") int shardIndex,
                                               @Param("shardTotal") int shardTotal,
                                               @Param("limit") int limit);

    /**
     * 自动确认单个环节
     *
     * <p>状态条件写进 where，靠影响行数判断是否真的推进了状态：
     * 返回 0 说明这一行已被人工确认或已被其他分片处理，属于正常的幂等结果。
     *
     * @param id 环节主键
     * @return 影响行数
     */
    int completeNode(@Param("id") Long id);

    /**
     * 把过了截止日仍未完成的环节标记为已超期
     *
     * <p>只处理「试用中」员工：已通过/未通过的档案不再刷新环节状态，
     * 否则历史档案会每天被无意义地更新一次。
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 影响行数
     */
    int markOverdue(@Param("shardIndex") int shardIndex,
                    @Param("shardTotal") int shardTotal);

    /**
     * 物理清空某员工的环节
     *
     * <p>重匹配要重建环节，唯一键按 {@code (data_id, node_type)} 组合，
     * 逻辑删除后旧行仍占键，重新插入会撞唯一索引，故必须物理删除。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_emp_node WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);

    /**
     * 批量把「已到开始时间且前置满足」的待开始环节推进为进行中
     *
     * <p>每日 00:00 任务调用。目标确认无前置；结果确认要求目标确认已完成且内部记账完成，
     * 没配目标确认环节时直接放开。条件写在 SQL 里，跑批与人工确认用的是同一套口径。
     *
     * @param today      业务日期
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 影响行数
     */
    int startPendingBatch(@Param("today") LocalDate today,
                          @Param("shardIndex") int shardIndex,
                          @Param("shardTotal") int shardTotal);

    /**
     * 推进单个员工的待开始环节
     *
     * <p>目标确认完成时同事务调用，让结果确认不必等到次日 00:00 才可操作。
     *
     * @param dataId 数据ID
     * @param today  业务日期
     * @return 影响行数
     */
    int startPendingByDataId(@Param("dataId") String dataId, @Param("today") LocalDate today);

    /**
     * 查询「结果确认已完成但最终得分为空」的员工，供 03:00 补算
     *
     * <p>游标分页，与自动确认的理由相同：失败的条目不能挡住后续批次。
     * 每个 {@code data_id} 只有一个结果确认环节（唯一键保证），不需要 DISTINCT。
     *
     * @param lastId     上一批的最大环节主键
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @param limit      单批条数
     * @return 补算候选
     */
    List<ScoreCandidate> selectScoreCandidates(@Param("lastId") long lastId,
                                       @Param("shardIndex") int shardIndex,
                                       @Param("shardTotal") int shardTotal,
                                       @Param("limit") int limit);

    /**
     * 统计事项下未终态的环节数
     *
     * <p>为 0 表示事项可以置「已完成」。
     *
     * @param itemId 事项主键
     * @return 未终态环节数
     */
    @Select("SELECT COUNT(1) FROM ep_emp_node "
            + "WHERE item_id = #{itemId} AND status IN (1, 2, 3) AND is_deleted = 0")
    int countUnfinishedByItem(@Param("itemId") Long itemId);

    /**
     * 终态回传时终止未完成的环节【设计 4.8】
     *
     * <p>只改未终态（1待开始 2进行中 3已超期）的行；已完成的环节保留结论，
     * 否则员工端已确认的记录会凭空消失。
     *
     * @param dataId 数据ID
     * @return 终止条数
     */
    int terminateUnfinished(@Param("dataId") String dataId);

    /**
     * 查询待催办环节（进行中/已超期），供管理端按执行人汇总
     *
     * @param dataIds 员工数据ID集合
     * @return 候选环节
     */
    @Select({"<script>",
            "SELECT n.data_id AS dataId, e.emp_name AS empName, n.node_type AS nodeType,",
            "       n.end_date AS endDate, n.executor_id AS executorId, n.executor_name AS executorName",
            "FROM ep_emp_node n JOIN ep_employee e ON e.data_id = n.data_id AND e.is_deleted = 0",
            "WHERE n.is_deleted = 0 AND n.status IN (2, 3) AND n.data_id IN",
            "<foreach collection='dataIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
            "</script>"})
    List<UrgeCandidate> selectUrgeCandidates(@Param("dataIds") List<String> dataIds);

    /**
     * 08:00 催办任务的候选员工：试用中 + 流程状态三类 + 存在进行中/已超期环节
     *
     * <p>游标分页与分片取模与其他任务一致；游标键用 {@code data_id}（有唯一索引）
     * 而不是节点主键——DISTINCT 后一行员工可能对应多个环节，主键游标会重复拉批次。
     *
     * @param lastId     上一批最大数据ID，首批传空串
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @param limit      单批条数
     * @return 候选员工数据ID
     */
    @Select("SELECT DISTINCT n.data_id FROM ep_emp_node n "
            + "JOIN ep_employee e ON e.data_id = n.data_id AND e.is_deleted = 0 "
            + "WHERE n.is_deleted = 0 AND n.status IN (2, 3) "
            + "AND e.probation_status = 1 AND e.flow_status IN (1, 2, 3) "
            + "AND MOD(n.id, #{shardTotal}) = #{shardIndex} "
            + "AND n.data_id > #{lastId} ORDER BY n.data_id LIMIT #{limit}")
    List<String> selectUrgeDataIds(@Param("lastId") String lastId,
                                   @Param("shardIndex") int shardIndex,
                                   @Param("shardTotal") int shardTotal,
                                   @Param("limit") int limit);
}
