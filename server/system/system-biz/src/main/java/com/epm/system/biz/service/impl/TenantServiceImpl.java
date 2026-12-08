package com.epm.system.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.BeanUtil;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.common.jdbc.provider.Page;
import com.epm.system.api.dto.TenantDTO;
import com.epm.system.api.dto.query.TenantQuery;
import com.epm.system.api.entity.Tenant;
import com.epm.system.api.vo.TenantVO;
import com.epm.system.biz.mapper.TenantMapper;
import com.epm.system.biz.service.ITenantService;
import com.epm.system.biz.wrapper.TenantWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TenantServiceImpl extends ServiceImpl<TenantMapper, Tenant> implements ITenantService {

    @Override
    public List<TenantVO> list(TenantQuery body) {
        List<Tenant> dataList = list(TenantWrapper.build().lambda(body));
        return BeanUtil.copy(dataList, TenantVO.class);
    }

    @Override
    public IPage<TenantVO> pageList(TenantQuery body) {
        return baseMapper.selectPageList(Page.create(body), body);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(TenantDTO body) {
        Tenant tenant = BeanUtil.copy(body, Tenant.class);
        // 校验租户编码唯一，重复会导致登录归属错乱
        long count = count(Wrappers.<Tenant>lambdaQuery()
                .eq(Tenant::getCode, tenant.getCode())
                .ne(ObjUtil.isNotEmpty(tenant.getId()), Tenant::getId, tenant.getId()));
        if (count > IntConst.ZERO) {
            throw new ServiceException("租户编码[" + tenant.getCode() + "]已存在");
        }
        return saveOrUpdate(tenant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的租户");
        }
        return removeByIds(ids);
    }
}
