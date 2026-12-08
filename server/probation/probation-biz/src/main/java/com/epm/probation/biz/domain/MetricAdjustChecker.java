package com.epm.probation.biz.domain;

import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.MetricSourceTypeEnum;
import com.epm.probation.api.enums.NodeStatusEnum;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据调整可编辑性与分组判定（纯函数）
 *
 * <p>口径来自需求 6.2：只有「待发起 / 发起失败」且已匹配方案的数据可进抽屉；
 * 来源位不含「指标计算」的行始终可改，含「指标计算」的行只有结果确认环节
 * 仍为「待开始」时可改。分组按 转正标准 → 指标计算 → 流程传值 排列，
 * 一条数据多来源时归入优先级最高的组，标签并列展示。
 */
public final class MetricAdjustChecker {

    /**
     * 分组顺序：标准 &lt; 指标 &lt; 传值；与方案匹配时写入的 sort_no 顺序一致
     */
    private static final List<MetricSourceTypeEnum> GROUP_ORDER =
            List.of(MetricSourceTypeEnum.STANDARD, MetricSourceTypeEnum.METRIC_CALC,
                    MetricSourceTypeEnum.VALUE_MAP);

    private MetricAdjustChecker() {
    }

    /**
     * 抽屉显示条件
     *
     * @param employee 员工主档，可为 null
     * @return 判定结果
     */
    public static MetricAdjustCheck display(Employee employee) {
        AdminCheck check = AdminOperationChecker.check(employee);
        return check.allowed() ? MetricAdjustCheck.allow() : MetricAdjustCheck.reject(check.reason());
    }

    /**
     * 指标计算类数据的可编辑条件
     *
     * @param resultNodeStatus 结果确认环节状态；无评估事项时传 null（视为待开始）
     * @return 判定结果
     */
    public static MetricAdjustCheck metric(Integer resultNodeStatus) {
        NodeStatusEnum nodeStatus = NodeStatusEnum.of(resultNodeStatus);
        if (nodeStatus == null) {
            nodeStatus = NodeStatusEnum.PENDING;
        }
        if (nodeStatus != NodeStatusEnum.PENDING) {
            return MetricAdjustCheck.reject("结果确认环节已开始，指标计算类数据不可调整");
        }
        return MetricAdjustCheck.allow();
    }

    /**
     * 单行是否可编辑
     *
     * <p>不含「指标计算」来源的行不受结果确认状态影响；抽屉本身不可打开时一律不可编辑。
     *
     * @param display      抽屉显示条件判定
     * @param metricCheck  指标类判定
     * @param sourceTypes  来源位集合，如 {@code 1,2}
     * @return true 表示可编辑
     */
    public static boolean itemEditable(MetricAdjustCheck display, MetricAdjustCheck metricCheck,
                                       String sourceTypes) {
        if (!display.allowed()) {
            return false;
        }
        return metricCheck.allowed() || !containsSource(sourceTypes, MetricSourceTypeEnum.METRIC_CALC);
    }

    /**
     * 分组展示顺序
     */
    public static List<MetricSourceTypeEnum> groupOrder() {
        return GROUP_ORDER;
    }

    /**
     * 这条数据归入哪个分组
     *
     * @param sourceTypes 来源位集合
     * @return 优先级最高的来源；没有可识别来源时返回流程传值，避免丢行
     */
    public static MetricSourceTypeEnum groupSource(String sourceTypes) {
        for (MetricSourceTypeEnum source : GROUP_ORDER) {
            if (containsSource(sourceTypes, source)) {
                return source;
            }
        }
        return MetricSourceTypeEnum.VALUE_MAP;
    }

    /**
     * 关联内容标签，按 标准 → 指标计算 → 流程传值 排列
     *
     * @param sourceTypes 来源位集合
     * @return 标签列表
     */
    public static List<String> tags(String sourceTypes) {
        List<String> result = new ArrayList<>();
        for (MetricSourceTypeEnum source : GROUP_ORDER) {
            if (containsSource(sourceTypes, source)) {
                result.add(source.getDesc());
            }
        }
        return result;
    }

    /**
     * 是否含某个来源位
     *
     * <p>解析失败时按「不含」处理，不让脏数据把整行判成不可编辑。
     */
    public static boolean containsSource(String sourceTypes, MetricSourceTypeEnum source) {
        if (StrUtil.isBlank(sourceTypes) || source == null) {
            return false;
        }
        for (String part : sourceTypes.split(",")) {
            String value = part.trim();
            if (value.isEmpty()) {
                continue;
            }
            try {
                if (ObjUtil.equals(Integer.valueOf(value), source.getCode())) {
                    return true;
                }
            } catch (NumberFormatException ignored) {
                // 脏数据不参与判定
            }
        }
        return false;
    }
}
