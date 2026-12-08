package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.FlowLaunchRequest;
import com.epm.probation.api.dto.FlowLaunchResult;
import com.epm.probation.api.dto.LaunchCheck;
import com.epm.probation.api.dto.StandardAchieveResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.api.vo.SchemeValueMapVO;
import com.epm.probation.biz.adapter.IFlowLaunchGateway;
import com.epm.probation.biz.domain.HrbpAlertType;
import com.epm.probation.biz.domain.LaunchEligibilityChecker;
import com.epm.probation.biz.domain.StandardAchieveJudge;
import com.epm.probation.biz.service.IAiSummaryService;
import com.epm.probation.biz.service.IHrbpNoticeService;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmployeeLaunchService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IEmployeeVerificationService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.IStandardStateService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 转正发起服务实现【设计 4.6】
 *
 * <p>关键顺序：完整性校验必须在汇算之前——校验异常时不应产出分数；
 * 汇算必须在标准判定之前——标准可能引用评估得分。AI 总结放在最后且吞掉异常，
 * 总结失败不影响已经发起的单据【5.4(4)】。
 */
@Slf4j
@AllArgsConstructor
@Service
public class EmployeeLaunchServiceImpl implements IEmployeeLaunchService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final IEmployeeService employeeService;
    private final ISchemeService schemeService;
    private final IEmployeeVerificationService verificationService;
    private final IAssessmentService assessmentService;
    private final IStandardStateService standardStateService;
    private final IAiSummaryService aiSummaryService;
    private final IFlowLaunchGateway flowGateway;
    private final IHrbpNoticeService hrbpNoticeService;

    @Override
    public FlowLaunchResult launch(String dataId, boolean manual) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        LaunchCheck check = LaunchEligibilityChecker.check(employee, LocalDate.now(), manual);
        if (!check.allowed()) {
            if (check.message() != null) {
                log.warn("转正发起被阻断 dataId={} reason={}", dataId, check.message());
            }
            return null;
        }

        // 完整性校验（内部会强制重判一次，不用昨天缓存的结论）
        String blockMessage = verificationService.blockMessage(dataId);
        if (StrUtil.isNotBlank(blockMessage)) {
            employeeService.markLaunchFailed(dataId);
            // 校验异常阻断发起：同步提醒 HRBP【设计 4.5.2、8.1】（告警失败不影响主流程）
            hrbpNoticeService.alert(employee, HrbpAlertType.VERIFY_ABNORMAL, blockMessage);
            return FlowLaunchResult.fail(blockMessage);
        }

        SchemeVO scheme = schemeService.detail(employee.getSchemeId());
        if (scheme == null) {
            employeeService.markLaunchFailed(dataId);
            hrbpNoticeService.alert(employee, HrbpAlertType.LAUNCH_FAILED, "转正方案不存在");
            return FlowLaunchResult.fail("转正方案不存在");
        }

        // 设评估事项时先强制汇算，标准判定可能引用最终得分
        boolean assessEnabled = ObjUtil.equals(scheme.getAssessEnabled(), IntConst.ONE);
        if (assessEnabled) {
            assessmentService.calculate(dataId, CalcSourceEnum.BEFORE_LAUNCH.getCode());
        }

        // 标准达成与 AI 评估结果（不依赖 AI 评价配置开关）
        StandardAchieveResult achieveResult = judgeAndSave(dataId, scheme);
        employeeService.markAiResult(dataId, achieveResult.aiResult().getCode());
        try {
            aiSummaryService.summarize(dataId);
        } catch (Exception e) {
            // 总结失败不影响已发起的单据【5.4(4)】
            log.warn("AI 总结异常，不影响发起 dataId={}", dataId, e);
        }

        // 组装并发起
        FlowLaunchRequest request = buildRequest(employee, scheme);
        FlowLaunchResult result;
        try {
            result = flowGateway.launch(request);
        } catch (Exception e) {
            // 网关契约要求内部吞异常，这里再兜一层：第三方实现的疏漏不能让整条链路 500
            log.error("流程发起网关异常 dataId={}", dataId, e);
            result = FlowLaunchResult.fail("流程发起异常：" + e.getMessage());
        }
        if (result.success()) {
            employeeService.markLaunchSuccess(dataId, result.billId(), result.billCode());
            log.info("转正发起成功 dataId={} billCode={}", dataId, result.billCode());
        } else {
            employeeService.markLaunchFailed(dataId);
            log.warn("转正发起失败 dataId={} reason={}", dataId, result.message());
            hrbpNoticeService.alert(employee, HrbpAlertType.LAUNCH_FAILED, result.message());
        }
        return result;
    }

    /**
     * 判定标准达成并落库
     *
     * @param dataId 数据ID
     * @param scheme 方案详情
     * @return 判定结果
     */
    private StandardAchieveResult judgeAndSave(String dataId, SchemeVO scheme) {
        List<EmpMetricValue> values = metricValues(dataId);
        Map<String, EmpMetricValue> valueMap = new HashMap<>();
        for (EmpMetricValue value : values) {
            valueMap.put(value.getMetricCode(), value);
        }
        StandardAchieveResult result = StandardAchieveJudge.judge(scheme.getStandards(), valueMap);
        standardStateService.replace(dataId, result);
        return result;
    }

    /**
     * 读取员工考核数据
     *
     * <p>通过汇算服务间接不现实（它只返回得分），这里只读本聚合的执行态表。
     *
     * @param dataId 数据ID
     * @return 考核数据列表
     */
    private List<EmpMetricValue> metricValues(String dataId) {
        return assessmentService.values(dataId);
    }

    /**
     * 组装发起请求
     *
     * @param employee 员工
     * @param scheme   方案
     * @return 发起请求
     */
    private FlowLaunchRequest buildRequest(Employee employee, SchemeVO scheme) {
        FlowLaunchRequest request = new FlowLaunchRequest();
        request.setDataId(employee.getDataId());
        request.setInitiatorId(employee.getHrbpId());
        request.setRegularDate(employee.getExpectedRegularDate() == null
                ? null : employee.getExpectedRegularDate().format(DATE_FORMAT));
        request.setEmpId(employee.getEmpId());
        request.setFlowType(scheme.getSchemeType() == SchemeTypeEnum.INTERN ? 2 : 1);
        request.setBillCode(employee.getBillCode());

        List<SchemeValueMapVO> maps = scheme.getValueMaps() == null
                ? List.of() : scheme.getValueMaps();
        Map<String, EmpMetricValue> values = new HashMap<>();
        for (EmpMetricValue value : assessmentService.values(employee.getDataId())) {
            values.put(value.getMetricCode(), value);
        }
        for (SchemeValueMapVO map : maps) {
            if (map.getBaseFieldKey() == null) {
                continue;
            }
            EmpMetricValue value = values.get(map.getMetricCode());
            String text = display(value);
            if (text == null) {
                request.getMissingFields().add(map.getBaseFieldKey());
                text = "";
            }
            request.getKeyData().put(map.getBaseFieldKey(), text);
        }
        if (!request.getMissingFields().isEmpty()) {
            // L-07：留空 + 预警，不阻断发起
            log.warn("流程传值存在缺失字段 dataId={} fields={}",
                    employee.getDataId(), request.getMissingFields());
        }
        return request;
    }

    /**
     * 考核数据展示值
     *
     * @param value 考核数据
     * @return 展示值；无值时返回 null
     */
    private String display(EmpMetricValue value) {
        if (value == null || !IntConst.ONE.equals(value.getHasValue())) {
            return null;
        }
        if (StrUtil.isNotBlank(value.getTextValue())) {
            return value.getTextValue();
        }
        return value.getNumValue() == null ? null : value.getNumValue().toPlainString();
    }
}
