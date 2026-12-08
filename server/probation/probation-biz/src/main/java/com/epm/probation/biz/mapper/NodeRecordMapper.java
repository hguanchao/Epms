package com.epm.probation.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.probation.api.entity.NodeRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 流程记录数据访问
 *
 * <p>只增不改：时间轴是历史证据，任何「修正」都应新增一条记录，而不是覆盖原有记录。
 */
@Mapper
public interface NodeRecordMapper extends BaseMapper<NodeRecord> {

    /**
     * 物理清空某员工的流程记录
     *
     * <p>方案重新匹配要重置执行进度，旧时间轴留着会与新环节对不上。
     *
     * @param dataId 数据ID
     * @return 删除行数
     */
    @Delete("DELETE FROM ep_node_record WHERE data_id = #{dataId}")
    int purgeByDataId(@Param("dataId") String dataId);
}
