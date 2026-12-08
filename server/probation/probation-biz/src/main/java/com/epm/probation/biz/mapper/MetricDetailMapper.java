package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.epm.probation.api.dto.query.MetricDetailQuery;
import com.epm.probation.api.vo.MetricColumnVO;
import com.epm.probation.api.vo.MetricDetailVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 考核数据明细访问
 */
@Mapper
public interface MetricDetailMapper {

    /**
     * 按方案查出该方案员工实际涉及的考核数据列
     */
    List<MetricColumnVO> selectColumns(@Param("schemeId") Long schemeId);

    /**
     * 明细分页
     */
    IPage<MetricDetailVO> selectPage(Page<?> page, @Param("q") MetricDetailQuery query,
                                     @Param("deptIds") List<String> deptIds);

    /**
     * 明细全量（导出用）
     */
    List<MetricDetailVO> selectAll(@Param("q") MetricDetailQuery query,
                                   @Param("deptIds") List<String> deptIds,
                                   @Param("limit") int limit);
}
