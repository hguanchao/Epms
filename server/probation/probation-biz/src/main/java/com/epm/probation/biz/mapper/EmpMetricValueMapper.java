package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.EmpMetricValue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 员工考核数据访问
 *
 * <p>本期写入方是 02:00 更新任务，读取方是校验与汇算；人工调整走独立入口，
 * 不在这里混写。
 */
@Mapper
public interface EmpMetricValueMapper extends BaseMapper<EmpMetricValue> {

    /**
     * 批量写入或覆盖考核数据
     *
     * <p>唯一键 {@code (data_id, metric_code)}，重跑当日数据走覆盖。
     * 数值与文本都按传入值覆盖（含显式空值），否则「取到空值」无法清除旧数据。
     *
     * @param rows 待写入数据，单批不超过 500 行
     * @return 影响行数
     */
    int upsertBatch(@Param("list") List<EmpMetricValue> rows);

    /**
     * 人工调整写入或覆盖考核数据
     *
     * <p>与 {@link #upsertBatch(List)} 的差别只在审计：人工调整带登录人ID，
     * 且旧行的 {@code data_period} 保留——调整只改值，不改变数据所属期间。
     *
     * @param rows       待写入数据
     * @param operatorId 当前登录用户ID
     * @return 影响行数
     */
    int upsertAdjustBatch(@Param("list") List<EmpMetricValue> rows, @Param("operatorId") Long operatorId);
}
