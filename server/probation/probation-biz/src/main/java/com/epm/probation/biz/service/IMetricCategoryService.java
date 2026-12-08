package com.epm.probation.biz.service;

import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.dto.MetricCategoryDTO;
import com.epm.probation.api.entity.MetricCategory;
import com.epm.probation.api.vo.MetricCategoryVO;

import java.util.List;

/**
 * 指标分类服务
 */
public interface IMetricCategoryService extends IService<MetricCategory> {

    /**
     * 查询分类树
     *
     * <p>分类总量在几十条量级，一次性返回整棵树，不做分页与懒加载。
     *
     * @return 树形分类列表
     */
    List<MetricCategoryVO> treeList();

    /**
     * 新增或修改分类
     *
     * @param body 分类入参
     * @return 是否成功
     */
    boolean save(MetricCategoryDTO body);

    /**
     * 删除分类
     *
     * <p>存在子分类或已挂指标时拒绝删除，避免出现无法归属的指标。
     *
     * @param ids 分类id列表
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);
}
