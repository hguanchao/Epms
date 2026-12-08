package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.EmpKeyMetric;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 关键考核数据集合数据访问
 */
@Mapper
public interface EmpKeyMetricMapper extends BaseMapper<EmpKeyMetric> {

    /**
     * 物理清空某员工在此表的数据
     *
     * <p>重匹配要重建固化产物，而唯一键按 data_id 组合，逻辑删除后旧行仍占键，
     * 重新插入会撞唯一索引，因此这里必须物理删除。旧产物没有保留价值。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_emp_key_metric WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);
}
