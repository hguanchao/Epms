package com.epm.probation.api.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 通知日志查询
 */
@Data
public class NotifyLogQuery {

    @Schema(description = "1催办 2预警 3祝贺信")
    private Integer notifyType;

    @Schema(description = "0待投递 1成功 2失败待重试 3死信 4已投递待消费")
    private Integer status;

    @Schema(description = "接收人ID")
    private String receiverId;

    @Schema(description = "接收人姓名，模糊匹配")
    private String receiverName;

    @Schema(description = "业务日期起")
    private String bizDateFrom;

    @Schema(description = "业务日期止")
    private String bizDateTo;

    private Integer pageNo = 1;

    private Integer pageSize = 20;

    /**
     * 页码兜底
     */
    public int safePageNo() {
        return pageNo == null || pageNo < 1 ? 1 : pageNo;
    }

    /**
     * 页大小兜底，上限 200
     */
    public int safePageSize() {
        if (pageSize == null || pageSize < 1) {
            return 20;
        }
        return Math.min(pageSize, 200);
    }
}
