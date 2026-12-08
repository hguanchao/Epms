package com.epm.probation.biz.service;

import com.epm.probation.api.vo.AssessmentVO;
import com.epm.probation.api.vo.MyItemVO;
import com.epm.probation.api.vo.MyProbationVO;

import java.util.List;

/**
 * 员工端试用期查询服务
 *
 * <p>只读，且所有入口都先解析「当前登录人」再做对象级校验：
 * 本人可看自己的数据，环节执行人可看对应评估详情。管辖范围（HR/上级）随数据权限一并实现，
 * 本期不在这里留半成品判断——半成品判断比没有判断更容易被误认为已生效。
 */
public interface IEmployeeQueryService {

    /**
     * 我的试用期首屏
     *
     * <p>不满足展示条件（非试用中、未配置标准与事项）时返回 null，
     * Controller 输出「暂无数据」，与需求 6.4(1) 的显示条件一致。
     *
     * @return 首屏数据，不可见时为 null
     */
    MyProbationVO myProbation();

    /**
     * 我的事项（弹窗/移动端列表）
     *
     * @return 事项列表；无试用中记录时返回空列表
     */
    List<MyItemVO> myItems();

    /**
     * 评估详情
     *
     * @param dataId 数据ID
     * @return 评估详情；不存在或无权查看时返回 null
     */
    AssessmentVO assessment(String dataId);
}
