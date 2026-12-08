package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.EmpMetricResult;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 员工指标得分位数据访问
 */
@Mapper
public interface EmpMetricResultMapper extends BaseMapper<EmpMetricResult> {

    /**
     * 物理清空某员工在此表的数据
     *
     * <p>重匹配要重建固化产物，而唯一键按 data_id 组合，逻辑删除后旧行仍占键，
     * 重新插入会撞唯一索引，因此这里必须物理删除。旧产物没有保留价值。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_emp_metric_result WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);

    /**
     * 按 (data_id, metric_id) 批量写入或覆盖得分位
     *
     * <p>汇算一次要覆盖一整套指标得分，逐行 update 就是几十次往返；
     * 这里复用唯一键 {@code uk_data_metric} 做 upsert，一条语句写完。
     * 命中规则序号可能为空，必须显式写 NULL，否则会留下上一次命中的旧序号。
     *
     * @param rows 得分位行
     * @return 影响行数
     */
    int upsertBatch(@Param("rows") List<EmpMetricResult> rows);
}
