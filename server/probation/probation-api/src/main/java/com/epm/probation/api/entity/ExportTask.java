package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 异步导出任务
 */
@Data
@TableName("ep_export_task")
@EqualsAndHashCode(callSuper = true)
public class ExportTask extends BaseEntity {

    @TableId
    private Long id;

    /**
     * 任务编号
     */
    private String taskNo;

    /**
     * 导出类型 EMPLOYEE_LIST/DEPARTMENT_STATS/ASSESSMENT_DETAIL
     */
    private String exportType;

    /**
     * 查询条件快照 JSON
     */
    private String queryParams;

    private String fileName;

    private String fileUrl;

    private Long fileSize;

    /**
     * 1处理中 2成功 3失败
     */
    private Integer status;

    private String failReason;

    private String operatorId;

    private String operatorName;

    private Date finishTime;

    private Date expireTime;
}
