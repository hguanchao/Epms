package com.epm.probation.biz.mapper;

import com.epm.probation.api.entity.JobLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;

/**
 * 任务执行日志数据访问
 *
 * <p>不继承 {@code BaseMapper}：日志只写不改，且必须走 upsert
 * （唯一键 {@code (task_code, biz_date, data_id)}），
 * MP 的通用 insert 在重复执行时会直接抛 1062。
 */
@Mapper
public interface JobLogMapper {

    /**
     * 写入或覆盖一条任务日志
     *
     * <p>命中唯一键时更新状态、原因、耗时与结束时间，保留原主键与创建时间，
     * 这样同一任务当天的重跑表现为「刷新」而不是「新增一行」。
     *
     * @param jobLog 日志记录
     * @return 影响行数
     */
    int upsert(JobLog jobLog);

    /**
     * 统计某任务当日的成功汇总行数
     *
     * <p>只看批次汇总行（{@code data_id=''}），单条失败明细不算任务成功。
     *
     * @param taskCode 任务编码
     * @param bizDate  业务日期
     * @return 成功汇总行数
     */
    @Select("SELECT COUNT(1) FROM ep_job_log "
            + "WHERE task_code = #{taskCode} AND biz_date = #{bizDate} "
            + "AND data_id = '' AND status = 1 AND is_deleted = 0")
    int countSucceeded(@Param("taskCode") String taskCode, @Param("bizDate") LocalDate bizDate);
}
