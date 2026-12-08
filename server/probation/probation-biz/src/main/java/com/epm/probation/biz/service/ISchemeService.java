package com.epm.probation.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.dto.SchemeDTO;
import com.epm.probation.api.dto.SchemeMatchCandidate;
import com.epm.probation.api.dto.query.SchemeQuery;
import com.epm.probation.api.entity.Scheme;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.SchemeVO;

import java.util.List;

/**
 * 试用期方案服务
 *
 * <p>方案是配置层的聚合根：向上被员工匹配，向下生成事项、标准与流程传值。
 * 版本化发布，员工侧钉住版本行 id，改方案不影响已匹配员工【需求 5.1】。
 */
public interface ISchemeService extends IService<Scheme> {

    /**
     * 分页查询当前版方案
     *
     * @param query 查询条件
     * @return 分页结果，不含子表明细
     */
    IPage<SchemeVO> pageList(SchemeQuery query);

    /**
     * 查询方案详情（含适用人群、节点时间、转正标准、流程传值）
     *
     * @param id 方案当前版行id
     * @return 方案详情
     */
    SchemeVO detail(Long id);

    /**
     * 查询可参与匹配的方案候选
     *
     * <p>只返回当前版、启用中的同类型方案，已按「优先级降序、创建时间倒序」排好；
     * 适用人群一并带出，调用方据此在内存里逐个试，不用逐个查详情。
     *
     * @param schemeType 方案类型
     * @return 候选列表，按匹配顺序排列
     */
    List<SchemeMatchCandidate> listMatchCandidates(SchemeTypeEnum schemeType);

    /**
     * 新增或发布新版本
     *
     * @param body 方案配置
     * @return 是否成功
     */
    boolean save(SchemeDTO body);

    /**
     * 启用或停用方案
     *
     * @param id     方案当前版行id
     * @param status 1启用 0停用
     * @return 是否成功
     */
    boolean updateStatus(Long id, Integer status);

    /**
     * 删除方案（逻辑删除当前版）
     *
     * @param ids 方案当前版行id列表
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);
}
