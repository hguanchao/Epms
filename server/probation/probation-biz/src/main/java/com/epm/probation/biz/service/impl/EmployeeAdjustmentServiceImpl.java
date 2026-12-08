package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.model.AuthUser;
import com.epm.common.security.utils.AuthUtil;
import com.epm.probation.api.constant.MetricTextOptions;
import com.epm.probation.api.dto.adjust.MetricAdjustItemDTO;
import com.epm.probation.api.dto.adjust.MetricAdjustSaveDTO;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.MetricAdjustLog;
import com.epm.probation.api.entity.MetricDict;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.vo.MetricAdjustGroupVO;
import com.epm.probation.api.vo.MetricAdjustItemVO;
import com.epm.probation.api.vo.MetricAdjustVO;
import com.epm.probation.biz.domain.MetricAdjustCheck;
import com.epm.probation.biz.domain.MetricAdjustChecker;
import com.epm.probation.biz.domain.MetricAdjustValueParser;
import com.epm.probation.biz.domain.MetricAdjustValueParser.MetricAdjustParsed;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.mapper.MetricAdjustLogMapper;
import com.epm.probation.biz.service.IEmployeeAdjustmentService;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IMetricDictService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端数据调整实现
 *
 * <p>写入只在方法级事务里做三件事：覆盖考核值、逐项留日志、重置校验状态。
 * 校验与解析全部前置，任何一项失败都整单拒绝，不产生部分写入【需求 6.2、设计 5.3.6】。
 */
@AllArgsConstructor
@Service
public class EmployeeAdjustmentServiceImpl implements IEmployeeAdjustmentService {

    /**
     * 人工调整来源，与 ep_emp_metric_value.value_source 一致
     */
    private static final int VALUE_SOURCE_MANUAL = 2;

    /**
     * 调整原因最大长度，与 ep_metric_adjust_log.adjust_reason 一致
     */
    private static final int REASON_MAX_LENGTH = 500;

    private final IEmployeeDataScopeService dataScopeService;
    private final IEmployeeService employeeService;
    private final EmpKeyMetricMapper keyMetricMapper;
    private final EmpMetricValueMapper valueMapper;
    private final IMetricDictService metricDictService;
    private final EmpNodeMapper nodeMapper;
    private final MetricAdjustLogMapper adjustLogMapper;

    @Override
    public MetricAdjustVO list(String dataId) {
        Employee employee = accessible(dataId);
        if (employee == null) {
            return null;
        }
        MetricAdjustCheck display = MetricAdjustChecker.display(employee);
        if (!display.allowed()) {
            return null;
        }
        Integer resultNodeStatus = resultNodeStatus(dataId);
        MetricAdjustCheck metric = MetricAdjustChecker.metric(resultNodeStatus);

        List<EmpKeyMetric> keyMetrics = keyMetrics(dataId);
        Map<String, MetricDict> dicts = dictMap(keyMetrics);
        Map<String, EmpMetricValue> values = valueMap(dataId);

        Map<Integer, List<MetricAdjustItemVO>> grouped = new LinkedHashMap<>();
        for (EmpKeyMetric key : keyMetrics) {
            MetricDict dict = dicts.get(key.getMetricCode());
            Integer dataType = dict == null || dict.getDataType() == null
                    ? IntConst.ONE : dict.getDataType();
            MetricAdjustItemVO item = new MetricAdjustItemVO();
            item.setMetricCode(key.getMetricCode());
            item.setMetricName(dict == null ? key.getMetricCode() : dict.getMetricName());
            item.setDataType(dataType);
            item.setDataTypeName(Integer.valueOf(2).equals(dataType) ? "文本" : "数值");
            item.setUnit(dict == null ? null : dict.getUnit());
            item.setFetchMode(dict == null ? null : dict.getFetchMode());
            item.setCurrentValue(currentValue(dataType, values.get(key.getMetricCode())));
            item.setEditable(MetricAdjustChecker.itemEditable(display, metric, key.getSourceTypes()));
            item.setTags(MetricAdjustChecker.tags(key.getSourceTypes()));
            item.setOptions(Integer.valueOf(2).equals(dataType) ? MetricTextOptions.OPTIONS : List.of());
            grouped.computeIfAbsent(MetricAdjustChecker.groupSource(key.getSourceTypes()).getCode(),
                    code -> new ArrayList<>()).add(item);
        }

        MetricAdjustVO result = new MetricAdjustVO();
        result.setEditable(metric.allowed());
        result.setEditableReason(metric.reason());
        result.setMatchTime(employee.getMatchTime() == null ? null
                : DateUtil.format(employee.getMatchTime(), DateUtil.NORM_DATETIME_PATTERN));
        List<MetricAdjustGroupVO> groups = new ArrayList<>();
        for (var source : MetricAdjustChecker.groupOrder()) {
            List<MetricAdjustItemVO> items = grouped.get(source.getCode());
            if (CollUtil.isEmpty(items)) {
                continue;
            }
            MetricAdjustGroupVO group = new MetricAdjustGroupVO();
            group.setSourceType(source.getCode());
            group.setSourceTypeName(source.getDesc());
            group.setItems(items);
            groups.add(group);
        }
        result.setGroups(groups);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(String dataId, MetricAdjustSaveDTO body) {
        Employee employee = accessible(dataId);
        if (employee == null) {
            throw new ServiceException("无数据权限");
        }
        MetricAdjustCheck display = MetricAdjustChecker.display(employee);
        if (!display.allowed()) {
            throw new ServiceException(display.reason());
        }
        MetricAdjustCheck metric = MetricAdjustChecker.metric(resultNodeStatus(dataId));
        if (body == null || CollUtil.isEmpty(body.getItems())) {
            throw new ServiceException("没有需要调整的数据");
        }

        AuthUser user = AuthUtil.getUser();
        if (user == null) {
            throw new ServiceException("未获取到登录用户，请重新登录");
        }
        List<EmpKeyMetric> keyMetrics = keyMetrics(dataId);
        Map<String, EmpKeyMetric> keyMap = keyMetrics.stream()
                .collect(Collectors.toMap(EmpKeyMetric::getMetricCode, Function.identity(), (a, b) -> a));
        Map<String, MetricDict> dicts = dictMap(keyMetrics);
        Map<String, EmpMetricValue> oldValues = valueMap(dataId);

        // 校验与解析全部前置，中途失败时一条都不写
        Set<String> submitted = new HashSet<>();
        List<EmpMetricValue> rows = new ArrayList<>();
        List<MetricAdjustLog> logs = new ArrayList<>();
        Date now = DateUtil.now();
        String operatorId = String.valueOf(user.getId());
        String operatorName = StrUtil.isNotBlank(user.getNickname()) ? user.getNickname() : user.getAccount();
        String reason = body.getReason() == null ? null
                : (body.getReason().length() > REASON_MAX_LENGTH
                ? body.getReason().substring(0, REASON_MAX_LENGTH) : body.getReason());

        for (MetricAdjustItemDTO input : body.getItems()) {
            String code = input == null ? null : input.getMetricCode();
            if (StrUtil.isBlank(code)) {
                throw new ServiceException("考核数据编码不能为空");
            }
            if (!submitted.add(code)) {
                throw new ServiceException("考核数据 " + code + " 重复提交");
            }
            EmpKeyMetric key = keyMap.get(code);
            if (key == null) {
                throw new ServiceException("考核数据 " + code + " 不在当前方案的数据范围内");
            }
            if (!MetricAdjustChecker.itemEditable(display, metric, key.getSourceTypes())) {
                throw new ServiceException(metric.reason());
            }
            MetricDict dict = dicts.get(code);
            Integer dataType = dict == null || dict.getDataType() == null
                    ? IntConst.ONE : dict.getDataType();
            MetricAdjustParsed parsed = MetricAdjustValueParser.parse(dataType, input.getValue());
            if (parsed.error() != null) {
                throw new ServiceException((dict == null ? code : dict.getMetricName()) + "：" + parsed.error());
            }

            EmpMetricValue old = oldValues.get(code);
            EmpMetricValue row = new EmpMetricValue();
            row.setId(old == null ? IdWorker.getId() : old.getId());
            row.setDataId(dataId);
            row.setMetricCode(code);
            row.setNumValue(parsed.numValue());
            row.setTextValue(parsed.textValue());
            row.setHasValue(parsed.hasValue());
            row.setValueSource(VALUE_SOURCE_MANUAL);
            // 调整只改值，数据期间沿用原行；没有原行时留空由取数任务后续补齐
            row.setDataPeriod(old == null ? null : old.getDataPeriod());
            rows.add(row);

            MetricAdjustLog log = new MetricAdjustLog();
            log.setId(IdWorker.getId());
            log.setDataId(dataId);
            log.setMetricCode(code);
            log.setMetricName(dict == null ? code : dict.getMetricName());
            log.setOldNumValue(old == null ? null : old.getNumValue());
            log.setOldTextValue(old == null ? null : old.getTextValue());
            log.setNewNumValue(parsed.numValue());
            log.setNewTextValue(parsed.textValue());
            log.setAdjustReason(reason);
            log.setOperatorId(operatorId);
            log.setOperatorName(operatorName);
            log.setAdjustTime(now);
            logs.add(log);
        }

        valueMapper.upsertAdjustBatch(rows, user.getId());
        for (MetricAdjustLog log : logs) {
            adjustLogMapper.insert(log);
        }
        employeeService.resetVerify(dataId);
    }

    /**
     * 对象级鉴权后再读员工；越权与不存在都返回 null，避免探测
     */
    private Employee accessible(String dataId) {
        if (StrUtil.isBlank(dataId) || !dataScopeService.canAccess(dataId)) {
            return null;
        }
        return employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
    }

    /**
     * 结果确认环节状态；没有评估事项时视为待开始
     */
    private Integer resultNodeStatus(String dataId) {
        List<EmpNode> nodes = nodeMapper.selectList(Wrappers.<EmpNode>lambdaQuery()
                .eq(EmpNode::getDataId, dataId)
                .eq(EmpNode::getNodeType, NodeTypeEnum.RESULT_CONFIRM.getCode())
                .orderByDesc(EmpNode::getSeqNo));
        return nodes.isEmpty() ? null : nodes.get(0).getStatus();
    }

    private List<EmpKeyMetric> keyMetrics(String dataId) {
        return keyMetricMapper.selectList(Wrappers.<EmpKeyMetric>lambdaQuery()
                .eq(EmpKeyMetric::getDataId, dataId)
                .orderByAsc(EmpKeyMetric::getSortNo));
    }

    private Map<String, MetricDict> dictMap(List<EmpKeyMetric> keyMetrics) {
        if (keyMetrics.isEmpty()) {
            return Map.of();
        }
        Set<String> codes = keyMetrics.stream().map(EmpKeyMetric::getMetricCode).collect(Collectors.toSet());
        return metricDictService.listByCodes(codes).stream()
                .collect(Collectors.toMap(MetricDict::getMetricCode, Function.identity(), (a, b) -> a));
    }

    private Map<String, EmpMetricValue> valueMap(String dataId) {
        return valueMapper.selectList(Wrappers.<EmpMetricValue>lambdaQuery()
                        .eq(EmpMetricValue::getDataId, dataId))
                .stream().collect(Collectors.toMap(EmpMetricValue::getMetricCode, Function.identity(),
                        (a, b) -> a));
    }

    private String currentValue(Integer dataType, EmpMetricValue value) {
        if (value == null || !ObjUtil.equals(IntConst.ONE, value.getHasValue())) {
            return null;
        }
        if (Integer.valueOf(2).equals(dataType)) {
            return value.getTextValue();
        }
        return value.getNumValue() == null ? null : value.getNumValue().toPlainString();
    }
}
