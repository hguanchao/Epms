package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.BeanUtil;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.dto.open.BaseFieldItemDTO;
import com.epm.probation.api.dto.open.BaseFieldSyncDTO;
import com.epm.probation.api.entity.BaseField;
import com.epm.probation.api.vo.BaseFieldSyncVO;
import com.epm.probation.api.vo.BaseFieldVO;
import com.epm.probation.biz.domain.BaseFieldSyncChecker;
import com.epm.probation.biz.mapper.BaseFieldMapper;
import com.epm.probation.biz.service.IBaseFieldService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 基座表单字段字典服务实现
 */
@Service
public class BaseFieldServiceImpl extends ServiceImpl<BaseFieldMapper, BaseField> implements IBaseFieldService {

    @Override
    public List<BaseFieldVO> listEnabled() {
        return list(Wrappers.<BaseField>lambdaQuery()
                .eq(BaseField::getStatus, IntConst.ONE)
                .orderByAsc(BaseField::getSortNo))
                .stream()
                .map(item -> BeanUtil.copy(item, BaseFieldVO.class))
                .toList();
    }

    @Override
    public Map<String, String> enabledNameMap() {
        Map<String, String> result = new HashMap<>();
        list(Wrappers.<BaseField>lambdaQuery().eq(BaseField::getStatus, IntConst.ONE))
                .forEach(item -> result.put(item.getFieldKey(), item.getFieldName()));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseFieldSyncVO sync(BaseFieldSyncDTO dto) {
        List<BaseFieldItemDTO> items = dto.getFields();
        List<String> errors = BaseFieldSyncChecker.check(items);
        if (!errors.isEmpty()) {
            throw new ServiceException(String.join("；", errors));
        }
        // 字典是有限小集合（实际几十条），整表加载后内存比对，比逐条 selectByKey 少几十次往返。
        // 注：本表没有删除入口，不处理「同 key 已被逻辑删除」导致 insert 撞唯一键的情况。
        Map<String, BaseField> existing = list().stream()
                .collect(Collectors.toMap(BaseField::getFieldKey, Function.identity(), (left, right) -> left));
        Date now = DateUtil.now();
        Set<String> pushedKeys = new HashSet<>(items.size());
        int inserted = 0;
        int updated = 0;
        int unchanged = 0;
        for (BaseFieldItemDTO item : items) {
            pushedKeys.add(item.getFieldKey());
            BaseField target = existing.get(item.getFieldKey());
            if (target == null) {
                save(toEntity(item, now));
                inserted++;
            } else if (apply(item, target, now)) {
                updateById(target);
                updated++;
            } else {
                unchanged++;
            }
        }
        int disabled = disableAbsent(existing.values(), pushedKeys, now);
        return buildResult(dto.getRequestId(), items.size(), inserted, updated, unchanged, disabled, now);
    }

    /**
     * 报文缺席的既有字段置为停用
     *
     * <p>只停用不删除：{@code ep_scheme_value_map} 按 {@code field_key} 引用字段，
     * 删掉之后历史方案连字段名都读不出来。停用后下拉不可选、新方案不能引用，历史数据仍可展示。
     *
     * @param existing   既有字段
     * @param pushedKeys 本次报文出现的字段标识
     * @param now        同步时间
     * @return 停用条数
     */
    private int disableAbsent(Collection<BaseField> existing, Set<String> pushedKeys, Date now) {
        int disabled = 0;
        for (BaseField field : existing) {
            if (pushedKeys.contains(field.getFieldKey()) || !IntConst.ONE.equals(field.getStatus())) {
                continue;
            }
            field.setStatus(IntConst.ZERO);
            field.setSyncTime(now);
            updateById(field);
            disabled++;
        }
        return disabled;
    }

    /**
     * 报文转实体
     *
     * @param item 报文字段
     * @param now  同步时间
     * @return 实体
     */
    private BaseField toEntity(BaseFieldItemDTO item, Date now) {
        BaseField entity = new BaseField();
        entity.setFieldKey(item.getFieldKey());
        entity.setFieldName(item.getFieldName());
        entity.setDataType(item.getDataType());
        entity.setSortNo(sortNo(item));
        entity.setStatus(status(item));
        entity.setSyncTime(now);
        return entity;
    }

    /**
     * 把报文写入既有实体
     *
     * <p>内容完全一致时返回 false 且不落库：全量同步每天都可能推同一份字典，
     * 无脑 update 会让 update_time 天天变，真出问题时反而看不出哪条真被改过。
     *
     * @param item   报文字段
     * @param target 既有实体
     * @param now    同步时间
     * @return 是否有变化
     */
    private boolean apply(BaseFieldItemDTO item, BaseField target, Date now) {
        Integer sortNo = sortNo(item);
        Integer status = status(item);
        boolean changed = !ObjUtil.equals(target.getFieldName(), item.getFieldName())
                || !ObjUtil.equals(target.getDataType(), item.getDataType())
                || !ObjUtil.equals(target.getSortNo(), sortNo)
                || !ObjUtil.equals(target.getStatus(), status);
        if (!changed) {
            return false;
        }
        target.setFieldName(item.getFieldName());
        target.setDataType(item.getDataType());
        target.setSortNo(sortNo);
        target.setStatus(status);
        target.setSyncTime(now);
        return true;
    }

    /**
     * 取排序号，缺省 0
     *
     * @param item 报文字段
     * @return 排序号
     */
    private Integer sortNo(BaseFieldItemDTO item) {
        return item.getSortNo() == null ? IntConst.ZERO : item.getSortNo();
    }

    /**
     * 取状态，缺省启用
     *
     * @param item 报文字段
     * @return 状态
     */
    private Integer status(BaseFieldItemDTO item) {
        return item.getStatus() == null ? IntConst.ONE : item.getStatus();
    }

    /**
     * 组装同步结果
     *
     * @param requestId 请求追踪号
     * @param total     报文条数
     * @param inserted  新增条数
     * @param updated   更新条数
     * @param unchanged 无变化条数
     * @param disabled  停用条数
     * @param now       同步时间
     * @return 同步结果
     */
    private BaseFieldSyncVO buildResult(String requestId, int total, int inserted,
                                        int updated, int unchanged, int disabled, Date now) {
        BaseFieldSyncVO result = new BaseFieldSyncVO();
        result.setRequestId(requestId);
        result.setTotal(total);
        result.setInserted(inserted);
        result.setUpdated(updated);
        result.setUnchanged(unchanged);
        result.setDisabled(disabled);
        result.setSyncTime(DateUtil.format(now));
        return result;
    }
}
