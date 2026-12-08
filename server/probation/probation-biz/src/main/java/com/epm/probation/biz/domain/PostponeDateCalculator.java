package com.epm.probation.biz.domain;

import com.epm.common.core.utils.ObjUtil;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.SchemeNodeTimeVO;
import com.epm.probation.api.vo.SchemeVO;

import java.time.LocalDate;

/**
 * 延期转正前置条件与日期算法（纯函数）
 *
 * <p>日期口径必须与方案匹配时一致：申请日＝预计转正日 − 方案提前天数；
 * 校验日＝结果确认截止日 − 3 天（未设评估事项时取申请日 − 3 天）；
 * 环节起止按方案偏移相对入职日或预计转正日推算。偏移存正数，方向由基准决定：
 * 入职日基准向后加，转正日基准向前减（与方案匹配时完全一致）。
 */
public final class PostponeDateCalculator {

    /**
     * 环节偏移基准：入职日期
     */
    private static final int OFFSET_BASE_ENTRY = 1;

    /**
     * 完整性校验提前天数
     */
    private static final int VERIFY_ADVANCE_DAYS = 3;

    private PostponeDateCalculator() {
    }

    /**
     * 延期前置条件
     *
     * @param employee  员工主档
     * @param scheme    已匹配的方案；可为空
     * @param newDate   新的预计转正时间
     * @param today     业务日期；null 时跳过历史日期校验
     * @return 判定结果
     */
    public static AdminCheck eligibility(Employee employee, SchemeVO scheme,
                                         LocalDate newDate, LocalDate today) {
        AdminCheck base = AdminOperationChecker.check(employee);
        if (!base.allowed()) {
            return base;
        }
        if (!ObjUtil.equals(employee.getProbationStatus(), ProbationStatusEnum.PROBATION.getCode())) {
            return AdminCheck.reject("仅试用中员工可延期");
        }
        if (scheme == null || scheme.getSchemeType() != SchemeTypeEnum.INTERN) {
            return AdminCheck.reject("仅实习生通过考核期方案可延期");
        }
        if (newDate == null) {
            return AdminCheck.reject("请选择新的预计转正时间");
        }
        if (today != null && newDate.isBefore(today)) {
            return AdminCheck.reject("预计转正时间不能早于今天");
        }
        return AdminCheck.allow();
    }

    /**
     * 校验日
     *
     * @param employee      员工主档
     * @param scheme        方案
     * @param regularDate   预计转正日期
     * @param applyDate     转正申请日期
     * @param assessEnabled 是否设评估事项
     * @return 校验日；关键日期缺失时返回 null
     */
    public static LocalDate verifyDate(Employee employee, SchemeVO scheme, LocalDate regularDate,
                                       LocalDate applyDate, boolean assessEnabled) {
        if (applyDate == null) {
            return null;
        }
        if (!assessEnabled || scheme.getNodeTimes() == null) {
            return applyDate.minusDays(VERIFY_ADVANCE_DAYS);
        }
        return scheme.getNodeTimes().stream()
                .filter(item -> NodeTypeEnum.RESULT_CONFIRM == item.getNodeType()
                        && item.getEndOffset() != null)
                .findFirst()
                .map(item -> {
                    boolean fromEntry = ObjUtil.equals(item.getOffsetBase(), OFFSET_BASE_ENTRY);
                    LocalDate base = fromEntry ? employee.getStartDate() : regularDate;
                    LocalDate end = RegularDateCalculator.offset(base, item.getEndOffset(), fromEntry);
                    return end == null ? null : end.minusDays(VERIFY_ADVANCE_DAYS);
                })
                .orElseGet(() -> applyDate.minusDays(VERIFY_ADVANCE_DAYS));
    }

    /**
     * 单个环节在新转正日下的起止
     *
     * @param employee    员工主档
     * @param nodeTime    方案节点时间配置
     * @param regularDate 新的预计转正日期
     * @return 起止日期；配置缺失时返回 null
     */
    public static Window nodeWindow(Employee employee, SchemeNodeTimeVO nodeTime, LocalDate regularDate) {
        if (nodeTime == null) {
            return null;
        }
        boolean fromEntry = ObjUtil.equals(nodeTime.getOffsetBase(), OFFSET_BASE_ENTRY);
        LocalDate base = fromEntry ? employee.getStartDate() : regularDate;
        return new Window(
                RegularDateCalculator.offset(base, nodeTime.getStartOffset(), fromEntry),
                RegularDateCalculator.offset(base, nodeTime.getEndOffset(), fromEntry));
    }

    /**
     * 环节起止
     */
    public record Window(LocalDate startDate, LocalDate endDate) {
    }
}
