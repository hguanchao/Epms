package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.MetricPush;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 参才推送落地数据访问
 */
@Mapper
public interface MetricPushMapper extends BaseMapper<MetricPush> {

    /**
     * 已接入的指标编码集合（去重），适配器判断 supports 用
     */
    @Select("SELECT DISTINCT metric_code FROM ep_metric_push WHERE is_deleted = 0")
    List<String> selectMetricCodes();

    /**
     * 按业务日期 + (员工, 指标) 批量删除
     *
     * <p>推送是「按日全量覆盖」，覆盖前要先清掉同键旧行；逐条删除等于一次推送 2N 条语句，
     * 开放接口被高频调用时很容易把连接占满。
     *
     * @param bizDate 业务日期
     * @param rows    待覆盖的记录（只取 empId 与 metricCode）
     * @return 删除行数
     */
    int deleteBatchByBizDate(@Param("bizDate") LocalDate bizDate, @Param("rows") List<MetricPush> rows);

    /**
     * 批量写入推送记录
     *
     * @param rows 推送记录
     * @return 写入行数
     */
    int insertBatch(@Param("rows") List<MetricPush> rows);
}
