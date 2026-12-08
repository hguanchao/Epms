package com.epm.probation.api.dto.adjust;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 延期重算计划
 *
 * <p>先算后写：计算阶段不碰库，服务端校验全部通过后才由一个事务落库。
 */
@Data
public class PostponePlan {

    private LocalDate expectedRegularDate;

    private LocalDate applyDate;

    private LocalDate verifyDate;

    private List<PostponeNodeDate> nodes;

    /**
     * 单个环节的新起止
     */
    @Data
    public static class PostponeNodeDate {

        private Long nodeId;

        private LocalDate startDate;

        private LocalDate endDate;
    }
}
