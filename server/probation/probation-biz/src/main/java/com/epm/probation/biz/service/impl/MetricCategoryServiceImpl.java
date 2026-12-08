package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.constant.SysConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.BeanUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.TreeUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.dto.MetricCategoryDTO;
import com.epm.probation.api.entity.Metric;
import com.epm.probation.api.entity.MetricCategory;
import com.epm.probation.api.vo.MetricCategoryVO;
import com.epm.probation.biz.mapper.MetricCategoryMapper;
import com.epm.probation.biz.mapper.MetricMapper;
import com.epm.probation.biz.service.IMetricCategoryService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 指标分类服务实现
 */
@Service
@AllArgsConstructor
public class MetricCategoryServiceImpl extends ServiceImpl<MetricCategoryMapper, MetricCategory>
        implements IMetricCategoryService {

    /**
     * 这里刻意用 Mapper 而不是 {@code IMetricService}：指标服务需要注入分类服务做校验，
     * 反过来注入会形成构造器循环依赖。删除分类只需一个计数，用 Mapper 打断环更简单。
     */
    private final MetricMapper metricMapper;

    @Override
    public List<MetricCategoryVO> treeList() {
        List<MetricCategory> list = list(Wrappers.<MetricCategory>lambdaQuery()
                .orderByAsc(MetricCategory::getLevel)
                .orderByAsc(MetricCategory::getSortNo));
        List<MetricCategoryVO> nodes = list.stream()
                .map(item -> BeanUtil.copy(item, MetricCategoryVO.class))
                .toList();
        return TreeUtil.build(nodes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(MetricCategoryDTO body) {
        Long parentId = TreeUtil.isRoot(body.getParentId()) ? SysConst.TOP_PARENT_ID : body.getParentId();
        String name = body.getCategoryName().trim();

        MetricCategory current = null;
        if (ObjUtil.isNotEmpty(body.getId())) {
            current = getById(body.getId());
            if (current == null) {
                throw new ServiceException("分类不存在或已删除");
            }
            // 改上级会牵动整棵子树的 level 与归属，本期不开放；需要的是一次子树重算，不是单行更新
            if (!parentId.equals(current.getParentId())) {
                throw new ServiceException("不支持修改上级分类");
            }
        }

        int level = resolveLevel(parentId);
        boolean duplicated = count(Wrappers.<MetricCategory>lambdaQuery()
                .eq(MetricCategory::getParentId, parentId)
                .eq(MetricCategory::getCategoryName, name)
                .ne(ObjUtil.isNotEmpty(body.getId()), MetricCategory::getId, body.getId())) > IntConst.ZERO;
        if (duplicated) {
            throw new ServiceException("同级已存在分类[" + name + "]");
        }

        MetricCategory entity = new MetricCategory();
        entity.setId(body.getId());
        entity.setParentId(parentId);
        entity.setCategoryName(name);
        entity.setLevel(level);
        entity.setSortNo(body.getSortNo() == null ? IntConst.ZERO : body.getSortNo());
        if (current == null) {
            entity.setStatus(IntConst.ONE);
        }
        return saveOrUpdate(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        for (Long id : ids) {
            long children = count(Wrappers.<MetricCategory>lambdaQuery()
                    .eq(MetricCategory::getParentId, id));
            if (children > IntConst.ZERO) {
                throw new ServiceException("存在子分类，不能删除");
            }
            Long metrics = metricMapper.selectCount(Wrappers.<Metric>lambdaQuery()
                    .eq(Metric::getCategoryId, id));
            if (metrics > IntConst.ZERO) {
                throw new ServiceException("分类下已配置指标，不能删除");
            }
        }
        // 唯一键 (parent_id, category_name) 不含删除标记，直接逻辑删除会让同名分类无法重建；
        // 删除前把名称改写为「原名#id」，既释放唯一键也保留可读的历史痕迹
        for (Long id : ids) {
            MetricCategory rename = new MetricCategory();
            rename.setId(id);
            rename.setCategoryName(getById(id).getCategoryName() + "#" + id);
            updateById(rename);
        }
        return removeByIds(ids);
    }

    /**
     * 计算层级
     *
     * @param parentId 上级分类id
     * @return 层级，根为 1
     */
    private int resolveLevel(Long parentId) {
        if (TreeUtil.isRoot(parentId)) {
            return IntConst.ONE;
        }
        MetricCategory parent = getById(parentId);
        if (parent == null) {
            throw new ServiceException("上级分类不存在或已删除");
        }
        return parent.getLevel() + IntConst.ONE;
    }
}
