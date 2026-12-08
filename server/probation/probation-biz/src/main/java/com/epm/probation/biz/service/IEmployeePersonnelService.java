package com.epm.probation.biz.service;

import com.epm.common.core.exception.ServiceException;
import com.epm.probation.api.dto.adjust.PersonnelAdjustDTO;
import com.epm.probation.api.vo.NavigatorNodeVO;
import com.epm.probation.api.vo.StaffOptionVO;

import java.util.List;

/**
 * 管理端人员调整服务
 *
 * <p>调整对象是领航员与非终态环节执行人；候选人一期只按「在职 + 数据权限内」收口。
 */
public interface IEmployeePersonnelService {

    /**
     * 候选人列表
     *
     * @param dataId  数据ID
     * @param keyword 姓名或员工ID模糊匹配，可空
     * @return 候选人；无数据权限或状态不允许时返回 null
     */
    List<StaffOptionVO> candidates(String dataId, String keyword);

    /**
     * 环节列表（含可改派判定），供人员调整面板渲染
     *
     * @param dataId 数据ID
     * @return 环节行；无数据权限或状态不允许时返回 null
     */
    List<NavigatorNodeVO> listNodes(String dataId);

    /**
     * 保存人员调整
     *
     * @param dataId 数据ID
     * @param body   调整内容
     * @throws ServiceException 无权限、状态不允许、候选人越权或环节已结束
     */
    void adjust(String dataId, PersonnelAdjustDTO body);
}
