package com.epm.probation.api.dto;

import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.SchemeScopeVO;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 方案匹配候选
 *
 * <p>自动匹配要按「优先级降序、同优先级创建时间倒序」逐个试适用人群，因此候选必须
 * 一次取全（方案 + 适用人群），不能逐个调详情接口——那会变成 N+1 查询。
 * 命中之后再取方案详情生成固化产物。
 */
@Data
public class SchemeMatchCandidate {

    /**
     * 方案版本行id
     */
    private Long schemeId;

    /**
     * 方案稳定标识
     */
    private String configKey;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 方案类型
     */
    private SchemeTypeEnum schemeType;

    /**
     * 优先级，数值越大越先匹配
     */
    private Integer priority;

    /**
     * 创建时间，同优先级按它倒序
     */
    private Date createTime;

    /**
     * 适用人群条件
     */
    private List<SchemeScopeVO> scopes;
}
