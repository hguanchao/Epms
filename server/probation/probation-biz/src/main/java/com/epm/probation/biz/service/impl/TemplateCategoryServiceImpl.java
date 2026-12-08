package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.constant.SysConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.BeanUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.TreeUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.dto.TemplateCategoryDTO;
import com.epm.probation.api.entity.Template;
import com.epm.probation.api.entity.TemplateCategory;
import com.epm.probation.api.vo.TemplateCategoryVO;
import com.epm.probation.biz.mapper.TemplateCategoryMapper;
import com.epm.probation.biz.mapper.TemplateMapper;
import com.epm.probation.biz.service.ITemplateCategoryService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 模板分类服务实现
 */
@Service
@AllArgsConstructor
public class TemplateCategoryServiceImpl extends ServiceImpl<TemplateCategoryMapper, TemplateCategory>
        implements ITemplateCategoryService {

    private final TemplateMapper templateMapper;

    @Override
    public List<TemplateCategoryVO> treeList() {
        List<TemplateCategory> list = list(Wrappers.<TemplateCategory>lambdaQuery()
                .orderByAsc(TemplateCategory::getLevel)
                .orderByAsc(TemplateCategory::getSortNo));
        List<TemplateCategoryVO> nodes = list.stream()
                .map(item -> BeanUtil.copy(item, TemplateCategoryVO.class))
                .toList();
        return TreeUtil.build(nodes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(TemplateCategoryDTO body) {
        Long parentId = TreeUtil.isRoot(body.getParentId()) ? SysConst.TOP_PARENT_ID : body.getParentId();
        String name = body.getCategoryName().trim();

        TemplateCategory current = null;
        if (ObjUtil.isNotEmpty(body.getId())) {
            current = getById(body.getId());
            if (current == null) {
                throw new ServiceException("分类不存在或已删除");
            }
            // 改上级会牵动整棵子树的 level 与归属，需要的是一次子树重算，不是单行更新
            if (!parentId.equals(current.getParentId())) {
                throw new ServiceException("不支持修改上级分类");
            }
        }

        int level = resolveLevel(parentId);
        boolean duplicated = count(Wrappers.<TemplateCategory>lambdaQuery()
                .eq(TemplateCategory::getParentId, parentId)
                .eq(TemplateCategory::getCategoryName, name)
                .ne(ObjUtil.isNotEmpty(body.getId()), TemplateCategory::getId, body.getId())) > IntConst.ZERO;
        if (duplicated) {
            throw new ServiceException("同级已存在分类[" + name + "]");
        }

        TemplateCategory entity = new TemplateCategory();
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
            long children = count(Wrappers.<TemplateCategory>lambdaQuery()
                    .eq(TemplateCategory::getParentId, id));
            if (children > IntConst.ZERO) {
                throw new ServiceException("存在子分类，不能删除");
            }
            // 只拦当前版：历史版本行是审计凭证，不能因为它挂在分类下就禁止删分类
            long templates = templateMapper.selectCount(Wrappers.<Template>lambdaQuery()
                    .eq(Template::getCategoryId, id)
                    .eq(Template::getIsCurrent, IntConst.ONE));
            if (templates > IntConst.ZERO) {
                throw new ServiceException("分类下已配置模板，不能删除");
            }
        }
        // 唯一键 (parent_id, category_name) 不含删除标记，改名释放唯一键，避免同名分类无法重建
        for (Long id : ids) {
            TemplateCategory rename = new TemplateCategory();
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
        TemplateCategory parent = getById(parentId);
        if (parent == null) {
            throw new ServiceException("上级分类不存在或已删除");
        }
        return parent.getLevel() + IntConst.ONE;
    }
}
