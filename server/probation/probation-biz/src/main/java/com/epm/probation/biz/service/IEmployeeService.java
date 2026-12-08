package com.epm.probation.biz.service;

import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.dto.adjust.PostponePlan;
import com.epm.probation.api.entity.Employee;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 试用期员工主档服务
 *
 * <p>主档的读写只有两个入口会碰：M01 任职推送（建档、状态流转）、M07 方案匹配（匹配结果回写）。
 * 乐观锁与「查试用中记录」的口径收在这里，避免两个入口各写一套、条件写岔。
 */
public interface IEmployeeService extends IService<Employee> {

    /**
     * 查员工当前试用中记录
     *
     * <p>多条时取创建时间最早的一条并告警（需求 3.3 边界 3）。
     *
     * @param empId 员工ID
     * @return 试用中记录，没有返回 null
     */
    Employee findProbation(String empId);

    /**
     * 按版本号更新档案
     *
     * <p>条件里带旧版本号：影响 0 行说明这一行已被并发改过，调用方应让基座重推或重试，
     * 不能静默覆盖——否则后到的旧报文会把新状态改回去。
     *
     * @param current 当前记录（提供主键与旧版本号）
     * @param patch   待更新字段，方法内会把版本号置为旧版本 +1
     * @return 是否更新成功
     */
    boolean updateWithVersion(Employee current, Employee patch);

    /**
     * 标记方案匹配异常
     *
     * <p>需求 5.1：无匹配时不赋值方案，评估状态置「方案匹配异常」，不生成事项与标准。
     *
     * @param dataId 数据ID
     */
    void markMatchError(String dataId);

    /**
     * 全部事项完成后把评估状态置「已完成」
     *
     * <p>条件限定「评估中」：方案匹配异常、不涉及这两种终态不能被改写；
     * 已是已完成时重复调用影响 0 行，属幂等。
     *
     * @param dataId 数据ID
     * @return 是否发生了状态变更
     */
    boolean markAssessCompleted(String dataId);

    /**
     * 回写最终得分与出分时间
     *
     * <p>{@code score_time} 是考核数据冻结判定的依据（设计 4.4.2），
     * 必须与分数同事务写入；只写分数会让「已出分但永久可更新」的脏状态出现。
     *
     * @param dataId 数据ID
     * @param score  最终得分
     * @return 是否更新成功
     */
    boolean markScored(String dataId, BigDecimal score);

    /**
     * 写入考核数据校验结果
     *
     * @param dataId 数据ID
     * @param status 校验状态，见 {@link com.epm.probation.api.enums.VerifyStatusEnum}
     * @param detail 校验明细 JSON
     * @return 是否更新成功
     */
    boolean markVerified(String dataId, Integer status, String detail);

    /**
     * 校验状态重置为「待验证」
     *
     * <p>数据调整保存后调用：不即时判定，等下一次自动校验或发起前校验【设计 4.5.1】。
     *
     * @param dataId 数据ID
     * @return 是否更新成功
     */
    boolean resetVerify(String dataId);

    /**
     * 记录发起成功
     *
     * <p>刻意不改 {@code flow_status}：需求 5.3 规定发起成功后仍为「待发起」，
     * 由基座回传驱动为「待提交」。这里只留单据信息与发起时间，
     * 后者同时是「当日不重复发起」的幂等依据【设计 4.6.5】。
     *
     * @param dataId   数据ID
     * @param billId   基座单据ID
     * @param billCode 基座单据编码
     * @return 是否更新成功
     */
    boolean markLaunchSuccess(String dataId, String billId, String billCode);

    /**
     * 记录发起失败
     *
     * @param dataId 数据ID
     * @return 是否更新成功
     */
    boolean markLaunchFailed(String dataId);

    /**
     * 写入 AI 评估结果
     *
     * @param dataId   数据ID
     * @param aiResult 评估结果，见 {@link com.epm.probation.api.enums.AiResultEnum}
     * @return 是否更新成功
     */
    boolean markAiResult(String dataId, Integer aiResult);

    /**
     * 写入 AI 总结状态与失败原因
     *
     * @param dataId      数据ID
     * @param status      总结状态，见 {@link com.epm.probation.api.enums.AiSummaryStatusEnum}
     * @param failReason  失败原因，无失败时传 null
     * @return 是否更新成功
     */
    boolean markAiSummary(String dataId, Integer status, Integer failReason);

    /**
     * 写入基座回传结果
     *
     * <p>非法状态转移也照写——设计 4.8 明确「以基座为准」，系统侧只记录告警，
     * 不能用本地状态机把基座的事实拒之门外。
     *
     * @param dataId    数据ID
     * @param status    回传状态
     * @param billId    单据ID
     * @param billCode  单据编码
     * @param callbackTime 回传时间
     * @return 是否更新成功
     */
    boolean markFlowCallback(String dataId, Integer status, String billId,
                             String billCode, Date callbackTime);

    /**
     * 管理端调整领航员
     *
     * <p>条件里再挡一次流程状态，防止校验通过后并发进入审批；姓名由调用方从员工副本带入。
     *
     * @param dataId        数据ID
     * @param navigatorId   新领航员员工ID，空串表示清空
     * @param navigatorName 新领航员姓名，清空时传 null
     * @return 是否更新成功
     */
    boolean updateNavigator(String dataId, String navigatorId, String navigatorName);

    /**
     * 延期转正：更新日期并按重置清单清空得分、校验、AI 状态
     *
     * <p>带乐观锁；最终得分与出分时间必须同事务清空，否则考核数据会继续被冻结。
     *
     * @param current          当前档案（提供主键与版本号）
     * @param plan             延期重算计划
     * @param aiSummaryStatus  重置后的 AI 总结状态，见 {@link com.epm.probation.api.enums.AiSummaryStatusEnum}
     * @param resetStatuses    是否执行重置清单；关闭时只更新日期
     * @return 是否更新成功
     */
    boolean applyPostpone(Employee current, PostponePlan plan, Integer aiSummaryStatus, boolean resetStatuses);

    /**
     * 清空方案关联字段与执行状态（重新匹配/指定方案前调用）
     *
     * <p>带乐观锁；成功后再重建事项与标准，避免并发推送把旧方案写回来。
     *
     * @param current 当前档案（提供主键与版本号）
     * @return 是否更新成功
     */
    boolean clearAssignment(Employee current);
}
