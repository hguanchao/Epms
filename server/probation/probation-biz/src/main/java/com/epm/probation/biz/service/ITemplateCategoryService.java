package com.epm.probation.biz.service;

import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.dto.TemplateCategoryDTO;
import com.epm.probation.api.entity.TemplateCategory;
import com.epm.probation.api.vo.TemplateCategoryVO;

import java.util.List;

/**
 * 模板分类服务
 *
 * <p>与指标分类是两棵树，互不共用：指标分类回答「考核什么」，
 * 模板分类回答「适用于谁」。
 */
public interface ITemplateCategoryService extends IService<TemplateCategory> {

    /**
     * 查询分类树
     *
     * @return 树形分类列表
     */
    List<TemplateCategoryVO> treeList();

    /**
     * 新增或修改分类
     *
     * @param body 分类入参
     * @return 是否成功
     */
    boolean save(TemplateCategoryDTO body);

    /**
     * 删除分类
     *
     * <p>存在子分类或已挂模板时拒绝删除。
     *
     * @param ids 分类id列表
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);
}
