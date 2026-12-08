package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.JsonUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.IntakeResult;
import com.epm.probation.api.dto.open.EmployeePushDTO;
import com.epm.probation.api.entity.PushLog;
import com.epm.probation.api.enums.PushStatusEnum;
import com.epm.probation.api.enums.PushTypeEnum;
import com.epm.probation.api.vo.PushAcceptVO;
import com.epm.probation.biz.mapper.PushLogMapper;
import com.epm.probation.biz.service.IEmployeeIntakeService;
import com.epm.probation.biz.service.IEmployeePushService;
import com.epm.probation.biz.service.IEmployeeSchemeService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 任职推送受理服务实现
 *
 * <p>幂等口径（设计 4.1.2 第 1 条）：同一 {@code assignRecordId} 只保留一条日志。
 * <ul>
 *   <li>报文一致且已成功/忽略 → 直接返回首次结论，不重复处理；</li>
 *   <li>报文一致但上次失败 → 重新处理，这是基座重推的修复路径；</li>
 *   <li>报文不一致 → 按「最新一条覆盖」，刷新报文后重新处理。</li>
 * </ul>
 *
 * <p>本方法**不加事务**：建档失败时 {@code ep_push_log} 的失败记录必须落下来，
 * 和业务写一起回滚就查不到事故现场了。业务写由 {@link IEmployeeIntakeService} 自己包事务。
 */
@Slf4j
@Service
@AllArgsConstructor
public class EmployeePushServiceImpl implements IEmployeePushService {

    /**
     * 失败原因长度上限，与 {@code ep_push_log.fail_reason} 列宽一致
     */
    private static final int FAIL_REASON_MAX = 500;

    private final PushLogMapper pushLogMapper;

    private final IEmployeeIntakeService intakeService;

    private final IEmployeeSchemeService employeeSchemeService;

    @Override
    public PushAcceptVO accept(EmployeePushDTO dto, String requestId) {
        String payload = JsonUtil.toJson(dto);
        PushLog pushLog = findByAssignRecordId(dto.getAssignRecordId());
        if (pushLog != null && isFinished(pushLog) && ObjUtil.equals(pushLog.getPayload(), payload)) {
            return buildVo(pushLog, requestId, null);
        }
        pushLog = pushLog == null ? createLog(dto, payload) : refreshLog(pushLog, dto, payload);
        try {
            IntakeResult result = intakeService.handle(dto);
            finish(pushLog, result);
            triggerMatch(result);
            return buildVo(pushLog, requestId, result);
        } catch (Exception e) {
            markFailed(pushLog, e);
            throw e;
        }
    }

    /**
     * 建档成功后触发方案匹配
     *
     * <p>匹配不在建档事务内（4.1.4），失败也不改推送结论：{@code match_status} 留在「待匹配」，
     * 由补偿任务或人工重匹配处理，不能让一次匹配失败把已经落库的档案判成推送失败。
     *
     * @param result 建档结果
     */
    private void triggerMatch(IntakeResult result) {
        if (!result.isCreated()) {
            return;
        }
        try {
            employeeSchemeService.autoMatch(result.getDataId());
        } catch (Exception e) {
            log.error("方案匹配失败，留待补偿，dataId={}", result.getDataId(), e);
        }
    }

    /**
     * 按任职记录ID查日志（唯一键）
     *
     * @param assignRecordId 任职记录ID
     * @return 日志，不存在返回 null
     */
    private PushLog findByAssignRecordId(String assignRecordId) {
        return pushLogMapper.selectOne(Wrappers.<PushLog>lambdaQuery()
                .eq(PushLog::getAssignRecordId, assignRecordId));
    }

    /**
     * 是否已处理完（成功或忽略）
     *
     * <p>失败不算：基座重推同一份报文是修复手段，不能因为「报文没变」就把失败结论原样返回。
     *
     * @param pushLog 日志
     * @return 是否已终结
     */
    private boolean isFinished(PushLog pushLog) {
        return PushStatusEnum.SUCCESS.getCode().equals(pushLog.getStatus())
                || PushStatusEnum.IGNORED.getCode().equals(pushLog.getStatus());
    }

    /**
     * 新建受理日志
     *
     * @param dto     推送报文
     * @param payload 报文 JSON
     * @return 日志
     */
    private PushLog createLog(EmployeePushDTO dto, String payload) {
        PushLog pushLog = new PushLog();
        pushLog.setAssignRecordId(dto.getAssignRecordId());
        pushLog.setEmpId(dto.getEmpId());
        // 新增/更新由处理结论回写，受理时先按新增占位
        pushLog.setPushType(PushTypeEnum.CREATE.getCode());
        pushLog.setPayload(payload);
        pushLog.setStatus(PushStatusEnum.PENDING.getCode());
        pushLog.setRetryCount(IntConst.ZERO);
        pushLog.setReceiveTime(DateUtil.now());
        pushLogMapper.insert(pushLog);
        return pushLog;
    }

    /**
     * 覆盖已有日志并重新受理
     *
     * <p>报文变了或者上次失败：刷新报文、状态回到待处理，重试次数加一。
     *
     * @param pushLog 已有日志
     * @param dto     推送报文
     * @param payload 报文 JSON
     * @return 日志
     */
    private PushLog refreshLog(PushLog pushLog, EmployeePushDTO dto, String payload) {
        pushLog.setEmpId(dto.getEmpId());
        pushLog.setPayload(payload);
        pushLog.setStatus(PushStatusEnum.PENDING.getCode());
        pushLog.setFailReason(null);
        pushLog.setProcessTime(null);
        pushLog.setRetryCount(pushLog.getRetryCount() == null
                ? IntConst.ONE : pushLog.getRetryCount() + IntConst.ONE);
        pushLogMapper.updateById(pushLog);
        return pushLog;
    }

    /**
     * 处理成功或忽略时回写日志
     *
     * @param pushLog 日志
     * @param result  处理结果
     */
    private void finish(PushLog pushLog, IntakeResult result) {
        pushLog.setPushType(result.isCreated() ? PushTypeEnum.CREATE.getCode() : PushTypeEnum.UPDATE.getCode());
        pushLog.setStatus(result.isIgnored()
                ? PushStatusEnum.IGNORED.getCode() : PushStatusEnum.SUCCESS.getCode());
        // 忽略不是失败，原因单独记在 fail_reason 仅供排查展示
        pushLog.setFailReason(result.isIgnored() ? result.getIgnoreReason() : null);
        pushLog.setProcessTime(DateUtil.now());
        pushLogMapper.updateById(pushLog);
    }

    /**
     * 处理失败时回写日志
     *
     * @param pushLog 日志
     * @param e       异常
     */
    private void markFailed(PushLog pushLog, Exception e) {
        String reason = StrUtil.isBlank(e.getMessage()) ? e.getClass().getSimpleName() : e.getMessage();
        pushLog.setStatus(PushStatusEnum.FAILED.getCode());
        pushLog.setFailReason(reason.length() > FAIL_REASON_MAX ? reason.substring(0, FAIL_REASON_MAX) : reason);
        pushLog.setProcessTime(DateUtil.now());
        pushLogMapper.updateById(pushLog);
        log.error("任职推送处理失败，assignRecordId={}", pushLog.getAssignRecordId(), e);
    }

    /**
     * 组装受理结果
     *
     * @param pushLog   日志
     * @param requestId 请求追踪号
     * @param result    处理结果，幂等直接命中时为 null
     * @return 受理结果
     */
    private PushAcceptVO buildVo(PushLog pushLog, String requestId, IntakeResult result) {
        PushStatusEnum status = PushStatusEnum.of(pushLog.getStatus());
        PushAcceptVO vo = new PushAcceptVO();
        vo.setRequestId(StrUtil.isBlank(requestId) ? pushLog.getAssignRecordId() : requestId);
        vo.setAssignRecordId(pushLog.getAssignRecordId());
        vo.setAccepted(true);
        vo.setStatus(status == null ? null : status.name());
        vo.setStatusName(status == null ? null : status.getDesc());
        if (result != null) {
            vo.setDataId(result.getDataId());
            vo.setMessage(result.getIgnoreReason());
        } else {
            vo.setMessage(pushLog.getFailReason());
        }
        return vo;
    }
}
