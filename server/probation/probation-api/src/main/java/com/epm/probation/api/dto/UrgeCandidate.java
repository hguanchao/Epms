package com.epm.probation.api.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 催办候选：进行中/已超期的环节
 */
@Data
public class UrgeCandidate {

    private String dataId;

    private String empName;

    /**
     * 1目标确认 2结果确认
     */
    private Integer nodeType;

    private LocalDate endDate;

    private String executorId;

    private String executorName;
}
