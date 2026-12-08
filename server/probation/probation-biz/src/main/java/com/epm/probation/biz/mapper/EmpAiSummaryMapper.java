package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.EmpAiSummary;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * AI 总结结果数据访问
 */
@Mapper
public interface EmpAiSummaryMapper extends BaseMapper<EmpAiSummary> {

    /**
     * 按数据ID覆盖写
     *
     * <p>唯一键 {@code uk_data}；总结重算只保留最新一次，内容来源与 token 一并覆盖。
     *
     * @param row 总结结果
     * @return 影响行数
     */
    int upsert(@Param("row") EmpAiSummary row);

    /**
     * 物理清空某员工的 AI 总结
     *
     * <p>唯一键按 data_id，逻辑删除仍占键，重新生成时 upsert 会命中旧行。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_emp_ai_summary WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);
}
