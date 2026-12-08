package com.epm.probation.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.dto.TemplateDTO;
import com.epm.probation.api.dto.query.TemplateQuery;
import com.epm.probation.api.entity.Template;
import com.epm.probation.api.vo.TemplateVO;

import java.util.List;

/**
 * 评估模板服务
 *
 * <p>模板是版本化配置：编辑不覆盖旧行，而是生成新版本行。方案引用的是具体版本行 id，
 * 因此改模板不影响已匹配员工【需求 5.1】。
 */
public interface ITemplateService extends IService<Template> {

    /**
     * 分页查询当前版模板
     *
     * @param query 查询条件
     * @return 分页结果，不含环节与指标明细
     */
    IPage<TemplateVO> pageList(TemplateQuery query);

    /**
     * 查询模板详情（含环节与评估内容）
     *
     * @param id 模板当前版行id
     * @return 模板详情
     */
    TemplateVO detail(Long id);

    /**
     * 新增或发布新版本
     *
     * @param body 模板配置
     * @return 是否成功
     */
    boolean save(TemplateDTO body);

    /**
     * 启用或停用模板
     *
     * <p>停用后方案不能再引用，已引用的方案不受影响【需求 4.2】。
     *
     * @param id     模板当前版行id
     * @param status 1启用 0停用
     * @return 是否成功
     */
    boolean updateStatus(Long id, Integer status);

    /**
     * 删除模板（逻辑删除当前版）
     *
     * @param ids 模板当前版行id列表
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);
}
