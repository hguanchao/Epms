package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.EmpItem;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 员工事项数据访问
 *
 * <p>增删改由匹配与汇算链路负责；跑批侧只允许改「内部记账位」这一个字段，
 * 因此 {@link #markAccounted} 单独走 XML，其余走通用 CRUD。
 */
@Mapper
public interface EmpItemMapper extends BaseMapper<EmpItem> {

    /**
     * 置终评内部记账完成
     *
     * <p>口径见设计 4.3.2：目标确认环节完成时同事务置 {@code final_accounted=1}，
     * 作为结果确认环节的启动前置。该标记不生成环节记录、不出现在员工端时间轴。
     * 条件带 {@code final_accounted = 0}，重复执行不会产生额外写放大。
     *
     * @param itemId 事项主键
     * @return 影响行数
     */
    int markAccounted(@Param("itemId") Long itemId);

    /**
     * 物理清空某员工的事项
     *
     * <p>重匹配要重建事项与环节，唯一键按 {@code (data_id, item_type)} 组合，
     * 逻辑删除后旧行仍占键，重新插入会撞唯一索引，故必须物理删除。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_emp_item WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);

    /**
     * 置事项进行中（仅从「未开始」推进，已完成/已终止不回退）
     *
     * @param itemId 事项主键
     * @return 影响行数
     */
    @Update("UPDATE ep_emp_item SET item_status = 2, update_time = NOW() "
            + "WHERE id = #{itemId} AND item_status = 1 AND is_deleted = 0")
    int markInProgress(@Param("itemId") Long itemId);

    /**
     * 置事项已完成
     *
     * <p>条件限定未终态，重复调用影响 0 行，不会把已终止的事项改成已完成。
     *
     * @param itemId 事项主键
     * @return 影响行数
     */
    @Update("UPDATE ep_emp_item SET item_status = 3, complete_time = NOW(), update_time = NOW() "
            + "WHERE id = #{itemId} AND item_status IN (1, 2) AND is_deleted = 0")
    int markCompleted(@Param("itemId") Long itemId);

    /**
     * 批量把有环节已开始的「未开始」事项置为进行中
     *
     * <p>每日 00:00 任务推进环节后调用，保证事项状态与环节状态不脱节。
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 影响行数
     */
    @Update("UPDATE ep_emp_item i SET i.item_status = 2, i.update_time = NOW() "
            + "WHERE i.item_status = 1 AND i.is_deleted = 0 "
            + "AND MOD(i.id, #{shardTotal}) = #{shardIndex} "
            + "AND EXISTS (SELECT 1 FROM ep_emp_node n "
            + "WHERE n.item_id = i.id AND n.status IN (2, 3) AND n.is_deleted = 0)")
    int markInProgressBatch(@Param("shardIndex") int shardIndex,
                            @Param("shardTotal") int shardTotal);

    /**
     * 统计员工下未终态的事项数
     *
     * <p>为 0 表示评估状态可以置「已完成」【需求 7.2】。
     *
     * @param dataId 数据ID
     * @return 未终态事项数
     */
    @Select("SELECT COUNT(1) FROM ep_emp_item "
            + "WHERE data_id = #{dataId} AND item_status IN (1, 2) AND is_deleted = 0")
    int countUnfinishedByData(@Param("dataId") String dataId);
}
