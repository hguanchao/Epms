package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.biz.mapper.StaffMapper;
import com.epm.probation.biz.service.IStaffService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 员工副本服务实现
 */
@Service
public class StaffServiceImpl extends ServiceImpl<StaffMapper, Staff> implements IStaffService {

    @Override
    public Staff findByEmpId(String empId) {
        return getOne(Wrappers.<Staff>lambdaQuery().eq(Staff::getEmpId, empId), false);
    }

    @Override
    public List<Staff> listActiveCandidates(Collection<String> deptIds, String keyword) {
        if (deptIds != null && deptIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<Staff> query = Wrappers.<Staff>lambdaQuery()
                .eq(Staff::getStatus, IntConst.ONE);
        if (CollUtil.isNotEmpty(deptIds)) {
            query.in(Staff::getDeptId, deptIds);
        }
        if (StrUtil.isNotBlank(keyword)) {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like(Staff::getEmpName, value)
                    .or().like(Staff::getEmpId, value));
        }
        query.orderByAsc(Staff::getDeptId, Staff::getEmpId);
        return list(query);
    }

    @Override
    public int upsertAll(List<Staff> staffList) {
        if (CollUtil.isEmpty(staffList)) {
            return 0;
        }
        List<String> empIds = staffList.stream()
                .map(Staff::getEmpId)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
        if (empIds.isEmpty()) {
            return 0;
        }
        Map<String, Staff> existing = list(Wrappers.<Staff>lambdaQuery()
                .in(Staff::getEmpId, empIds))
                .stream().collect(Collectors.toMap(Staff::getEmpId, Function.identity(), (a, b) -> a));
        int count = 0;
        for (Staff input : staffList) {
            if (StrUtil.isBlank(input.getEmpId())) {
                continue;
            }
            input.setSyncTime(DateUtil.now());
            Staff current = existing.get(input.getEmpId());
            if (current == null) {
                input.setId(IdWorker.getId());
                if (input.getStatus() == null) {
                    input.setStatus(IntConst.ONE);
                }
                save(input);
            } else {
                // updateById 默认忽略 null：报文缺的字段保持原值，不会被清空
                input.setId(current.getId());
                updateById(input);
            }
            count++;
        }
        return count;
    }
}
