package com.epm.probation.api.vo;

import com.epm.probation.api.enums.ConsistencyEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 管理端列表行
 *
 * <p>行尾操作是否可用由前端按 {@code flowStatus + schemeId} 自行判断，
 * 服务端在具体操作接口里再做二次校验——前端按钮状态不是安全边界。
 */
@Data
public class EmployeeListVO {

    private String dataId;
    private String empId;
    private String empName;
    private String deptName;
    private String deptCategory;
    private String positionName;
    private String leaderName;
    private String hrbpName;
    private LocalDate startDate;
    private LocalDate expectedRegularDate;
    private LocalDate applyDate;
    private Integer probationStatus;
    private String probationStatusName;
    private Integer flowStatus;
    private String flowStatusName;
    private Integer schemeType;
    private String schemeTypeName;
    private String schemeName;
    private BigDecimal finalScore;
    private Integer aiResult;
    private ConsistencyEnum consistency;
}
