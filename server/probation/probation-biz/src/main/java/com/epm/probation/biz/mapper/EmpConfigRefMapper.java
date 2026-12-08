package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.EmpConfigRef;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 员工配置版本引用数据访问
 */
@Mapper
public interface EmpConfigRefMapper extends BaseMapper<EmpConfigRef> {

    /**
     * 物理清空某员工在此表的数据
     *
     * <p>重匹配要重建固化产物，而唯一键按 data_id 组合，逻辑删除后旧行仍占键，
     * 重新插入会撞唯一索引，因此这里必须物理删除。旧产物没有保留价值。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_emp_config_ref WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);

    /**
     * 批量写入版本引用
     *
     * <p>模板有几个指标就要写几行引用，逐条 insert 会把一次匹配放大成几十次往返。
     * 调用方必须自行给 id：自定义 SQL 不走 MyBatis-Plus 的主键生成。
     *
     * @param rows 引用行
     * @return 写入行数
     */
    int insertBatch(@Param("rows") List<EmpConfigRef> rows);
}
