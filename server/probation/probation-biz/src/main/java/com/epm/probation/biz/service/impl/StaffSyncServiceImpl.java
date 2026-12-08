package com.epm.probation.biz.service.impl;

import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.MockStaffSyncDTO;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.biz.service.IStaffService;
import com.epm.probation.biz.service.IStaffSyncService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 模拟基座员工同步实现
 */
@AllArgsConstructor
@Service
public class StaffSyncServiceImpl implements IStaffSyncService {

    private final IStaffService staffService;

    @Override
    public int sync(MockStaffSyncDTO body) {
        if (body == null || body.getRecords() == null || body.getRecords().isEmpty()) {
            throw new ServiceException("员工记录不能为空");
        }
        List<Staff> staffList = new ArrayList<>();
        for (MockStaffSyncDTO.Record record : body.getRecords()) {
            if (record == null || StrUtil.isBlank(record.getEmpId())) {
                throw new ServiceException("员工ID不能为空");
            }
            Staff staff = new Staff();
            staff.setEmpId(record.getEmpId());
            staff.setEmpName(record.getEmpName());
            staff.setDeptId(record.getDeptId());
            staff.setDeptName(record.getDeptName());
            staff.setPositionName(record.getPositionName());
            staff.setEmail(record.getEmail());
            staff.setHrbpId(record.getHrbpId());
            staff.setHrbpName(record.getHrbpName());
            staff.setStatus(record.getStatus());
            staffList.add(staff);
        }
        return staffService.upsertAll(staffList);
    }
}
