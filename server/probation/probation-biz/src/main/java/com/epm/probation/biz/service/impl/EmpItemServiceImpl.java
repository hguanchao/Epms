package com.epm.probation.biz.service.impl;

import com.epm.common.core.constant.IntConst;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.entity.EmpItem;
import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.service.IEmpItemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 员工事项服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmpItemServiceImpl extends ServiceImpl<EmpItemMapper, EmpItem> implements IEmpItemService {

    /**
     * 环节表与事项同属「评估事项」聚合（环节是事项的子表），直接注入 Mapper 做计数，
     * 不再绕一层环节服务，避免两个服务互相依赖
     */
    private final EmpNodeMapper empNodeMapper;

    @Override
    public void markAccounted(Long itemId) {
        if (itemId == null) {
            return;
        }
        baseMapper.markAccounted(itemId);
    }

    @Override
    public void touchInProgress(Long itemId) {
        if (itemId == null) {
            return;
        }
        baseMapper.markInProgress(itemId);
    }

    @Override
    public int touchInProgressBatch(int shardIndex, int shardTotal) {
        return baseMapper.markInProgressBatch(shardIndex, shardTotal);
    }

    @Override
    public boolean tryComplete(Long itemId) {
        if (itemId == null) {
            return false;
        }
        if (empNodeMapper.countUnfinishedByItem(itemId) > IntConst.ZERO) {
            return false;
        }
        return baseMapper.markCompleted(itemId) > IntConst.ZERO;
    }

    @Override
    public boolean hasUnfinished(String dataId) {
        return baseMapper.countUnfinishedByData(dataId) > IntConst.ZERO;
    }
}
