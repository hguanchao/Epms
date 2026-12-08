package com.epm.probation.api.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 基座流程发起请求
 *
 * <p>契约由本系统定义（设计 4.6.3），基座接口尚未定稿（QD-30）时先固化 DTO：
 * 真实网关接入只实现 {@code IFlowLaunchGateway}，业务组装代码不动。
 *
 * <p>关键数据用有序 Map：{@code key = 基座字段标识}，{@code value = 考核数据取值}。
 * 单个字段缺失时留空字符串并另行预警，不阻断整次发起【L-07】。
 */
@Data
public class FlowLaunchRequest {

    /**
     * 数据ID
     */
    private String dataId;

    /**
     * 发起人基座员工ID（默认 HRBP）
     */
    private String initiatorId;

    /**
     * 转正日期
     */
    private String regularDate;

    /**
     * 转正人员基座员工ID
     */
    private String empId;

    /**
     * 流程类型码：1转正 2实习生通过考核期
     */
    private Integer flowType;

    /**
     * 单据编码，新建不传、重发传原编码
     */
    private String billCode;

    /**
     * 关键数据：基座字段标识 → 取值
     */
    private Map<String, String> keyData = new LinkedHashMap<>();

    /**
     * 缺失的字段标识，供网关侧预警（不阻断）
     */
    private List<String> missingFields = new ArrayList<>();
}
