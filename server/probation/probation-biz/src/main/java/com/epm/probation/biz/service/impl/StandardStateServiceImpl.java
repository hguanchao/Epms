package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.dto.StandardAchieveResult;
import com.epm.probation.api.entity.EmpStandardState;
import com.epm.probation.api.enums.StandardAchieveEnum;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.service.IStandardStateService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 员工转正标准达成状态服务实现
 */
@AllArgsConstructor
@Service
public class StandardStateServiceImpl extends ServiceImpl<EmpStandardStateMapper, EmpStandardState>
        implements IStandardStateService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replace(String dataId, StandardAchieveResult result) {
        baseMapper.purgeByDataId(dataId);
        if (result == null || result.achieves().isEmpty()) {
            return;
        }
        for (Map.Entry<Long, StandardAchieveEnum> entry : result.achieves().entrySet()) {
            EmpStandardState row = new EmpStandardState();
            row.setId(IdWorker.getId());
            row.setDataId(dataId);
            row.setStandardId(entry.getKey());
            row.setAchieveStatus(entry.getValue().getCode());
            row.setUpdateTime(DateUtil.now());
            baseMapper.insert(row);
        }
    }

    @Override
    public void resetToPending(String dataId) {
        update(Wrappers.<EmpStandardState>lambdaUpdate()
                .eq(EmpStandardState::getDataId, dataId)
                .set(EmpStandardState::getAchieveStatus, StandardAchieveEnum.PENDING.getCode())
                .set(EmpStandardState::getUpdateTime, DateUtil.now()));
    }

    @Override
    public Map<Long, StandardAchieveEnum> states(String dataId) {
        List<EmpStandardState> rows = list(Wrappers.<EmpStandardState>lambdaQuery()
                .eq(EmpStandardState::getDataId, dataId));
        Map<Long, StandardAchieveEnum> result = new LinkedHashMap<>();
        for (EmpStandardState row : rows) {
            result.put(row.getStandardId(), StandardAchieveEnum.of(row.getAchieveStatus()));
        }
        return result;
    }
}
