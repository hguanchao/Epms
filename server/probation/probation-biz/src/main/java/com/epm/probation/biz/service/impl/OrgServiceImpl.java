package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.entity.Org;
import com.epm.probation.biz.mapper.OrgMapper;
import com.epm.probation.biz.service.IOrgService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 组织树副本服务实现
 */
@Service
public class OrgServiceImpl extends ServiceImpl<OrgMapper, Org> implements IOrgService {

    @Override
    public Org findByDeptId(String deptId) {
        return getOne(Wrappers.<Org>lambdaQuery().eq(Org::getDeptId, deptId), false);
    }

    @Override
    public List<Org> listByDeptIds(Collection<String> deptIds) {
        if (deptIds == null || deptIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<Org>lambdaQuery().in(Org::getDeptId, deptIds));
    }

    @Override
    public List<String> selfAndChildIds(String deptId) {
        Org org = findByDeptId(deptId);
        if (org == null || org.getDeptPath() == null) {
            return List.of();
        }
        return list(Wrappers.<Org>lambdaQuery()
                        .likeRight(Org::getDeptPath, org.getDeptPath())
                        .eq(Org::getStatus, 1)
                        .select(Org::getDeptId))
                .stream().map(Org::getDeptId).toList();
    }

    @Override
    public List<Org> listAll() {
        return list(Wrappers.<Org>lambdaQuery()
                .eq(Org::getStatus, 1)
                .orderByAsc(Org::getDeptLevel, Org::getSortNo));
    }
}
