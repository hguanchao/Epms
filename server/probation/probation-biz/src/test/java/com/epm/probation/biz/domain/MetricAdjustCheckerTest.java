package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.MetricSourceTypeEnum;
import com.epm.probation.api.enums.NodeStatusEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 数据调整可编辑性判定测试
 *
 * <p>核心断言：抽屉状态与指标类编辑条件分开判定，标准/传值类数据不受结果确认状态影响。
 */
class MetricAdjustCheckerTest {

    @Test
    @DisplayName("待发起且已匹配方案时抽屉可打开")
    void display_pendingLaunch_allowed() {
        MetricAdjustCheck result = MetricAdjustChecker.display(employee(FlowStatusEnum.PENDING_LAUNCH));

        assertTrue(result.allowed());
        assertNull(result.reason());
    }

    @Test
    @DisplayName("发起失败时抽屉可打开")
    void display_launchFailed_allowed() {
        assertTrue(MetricAdjustChecker.display(employee(FlowStatusEnum.LAUNCH_FAILED)).allowed());
    }

    @Test
    @DisplayName("审批中时抽屉拒绝打开")
    void display_approving_rejected() {
        MetricAdjustCheck result = MetricAdjustChecker.display(employee(FlowStatusEnum.APPROVING));

        assertFalse(result.allowed());
        assertEquals("仅待发起或发起失败状态可调整", result.reason());
    }

    @Test
    @DisplayName("未匹配方案时抽屉拒绝打开")
    void display_noScheme_rejected() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH);
        employee.setSchemeId(null);

        assertFalse(MetricAdjustChecker.display(employee).allowed());
    }

    @Test
    @DisplayName("员工不存在时抽屉拒绝打开")
    void display_nullEmployee_rejected() {
        assertFalse(MetricAdjustChecker.display(null).allowed());
    }

    @Test
    @DisplayName("结果确认待开始时指标类可编辑")
    void metric_pending_allowed() {
        assertTrue(MetricAdjustChecker.metric(NodeStatusEnum.PENDING.getCode()).allowed());
        assertTrue(MetricAdjustChecker.metric(null).allowed());
    }

    @Test
    @DisplayName("结果确认已完成时指标类不可编辑")
    void metric_completed_rejected() {
        MetricAdjustCheck result = MetricAdjustChecker.metric(NodeStatusEnum.COMPLETED.getCode());

        assertFalse(result.allowed());
        assertEquals("结果确认环节已开始，指标计算类数据不可调整", result.reason());
    }

    @Test
    @DisplayName("结果确认已开始时仅指标计算来源被禁用")
    void itemEditable_completed_metricOnlyDisabled() {
        MetricAdjustCheck display = MetricAdjustChecker.display(employee(FlowStatusEnum.PENDING_LAUNCH));
        MetricAdjustCheck metric = MetricAdjustChecker.metric(NodeStatusEnum.COMPLETED.getCode());

        assertTrue(MetricAdjustChecker.itemEditable(display, metric, "2"));
        assertTrue(MetricAdjustChecker.itemEditable(display, metric, "4"));
        assertFalse(MetricAdjustChecker.itemEditable(display, metric, "1"));
        assertFalse(MetricAdjustChecker.itemEditable(display, metric, "1,2"));
    }

    @Test
    @DisplayName("抽屉不可打开时所有数据均不可编辑")
    void itemEditable_displayRejected_allDisabled() {
        MetricAdjustCheck display = MetricAdjustChecker.display(employee(FlowStatusEnum.EFFECTIVE));
        MetricAdjustCheck metric = MetricAdjustChecker.metric(null);

        assertFalse(MetricAdjustChecker.itemEditable(display, metric, "2"));
    }

    @Test
    @DisplayName("多来源按标准优先分组且标签并列")
    void groupSource_multiple_standardFirst() {
        assertEquals(MetricSourceTypeEnum.STANDARD, MetricAdjustChecker.groupSource("4,1,2"));
        assertEquals(MetricSourceTypeEnum.METRIC_CALC, MetricAdjustChecker.groupSource("1,4"));
        assertEquals(MetricSourceTypeEnum.VALUE_MAP, MetricAdjustChecker.groupSource("4"));
        assertEquals(List.of("转正标准", "指标计算", "流程传值"), MetricAdjustChecker.tags("4,1,2"));
    }

    @Test
    @DisplayName("无法识别的来源不误判为指标计算")
    void containsSource_dirtyValue_false() {
        assertFalse(MetricAdjustChecker.containsSource("abc, ,", MetricSourceTypeEnum.METRIC_CALC));
        assertFalse(MetricAdjustChecker.containsSource(null, MetricSourceTypeEnum.STANDARD));
    }

    private Employee employee(FlowStatusEnum flow) {
        Employee employee = new Employee();
        employee.setFlowStatus(flow.getCode());
        employee.setSchemeId(1L);
        return employee;
    }
}
