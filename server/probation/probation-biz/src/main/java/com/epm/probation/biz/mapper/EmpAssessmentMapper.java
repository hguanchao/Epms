package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.EmpAssessment;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 员工汇算结果数据访问
 *
 * <p>写走专用 upsert（按 data_id 覆盖，通用 insert 重算时会撞唯一键 1062），
 * 读走 BaseMapper 的单条查询。
 */
@Mapper
public interface EmpAssessmentMapper extends BaseMapper<EmpAssessment> {

    /**
     * 写入或覆盖汇算结果
     *
     * @param assessment 汇算结果
     * @return 影响行数
     */
    int upsert(EmpAssessment assessment);

    /**
     * 物理清空某员工的汇算结果
     *
     * <p>方案重配后指标版本位全变，旧汇算行必须删除，否则会与新版本的得分位并存。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_emp_assessment WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);
}
