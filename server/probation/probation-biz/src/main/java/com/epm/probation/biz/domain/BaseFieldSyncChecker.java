package com.epm.probation.biz.domain;

import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.OpenApiConst;
import com.epm.probation.api.dto.open.BaseFieldItemDTO;
import com.epm.probation.api.enums.BaseFieldDataTypeEnum;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 基座字段字典同步校验
 *
 * <p>一次返回全部问题而不是逐条中断：报文来自外部系统，出错时要让对接方一次改完，
 * 否则一轮一轮试错的成本远高于把错误收全。错误前缀带「第 N 条」，与报文顺序对齐。
 *
 * <p>纯函数，不查库、不依赖 Spring，方便单测覆盖每一条分支。
 */
public final class BaseFieldSyncChecker {

    /**
     * 字段标识长度上限，与 {@code ep_base_field.field_key} 列宽一致
     */
    public static final int MAX_KEY_LENGTH = 64;

    /**
     * 字段名称长度上限，与 {@code ep_base_field.field_name} 列宽一致
     */
    public static final int MAX_NAME_LENGTH = 128;

    private BaseFieldSyncChecker() {
    }

    /**
     * 校验同步报文
     *
     * @param items 字段列表
     * @return 错误信息列表，空列表表示通过
     */
    public static List<String> check(List<BaseFieldItemDTO> items) {
        List<String> errors = new ArrayList<>();
        if (items == null || items.isEmpty()) {
            // 全量语义下空报文等于「停用全部字段」，误推一次流程传值就全空了，必须拦住
            errors.add("字段列表不能为空：全量同步下空报文会停用全部字段");
            return errors;
        }
        if (items.size() > OpenApiConst.MAX_BASE_FIELD_COUNT) {
            errors.add("单次最多同步" + OpenApiConst.MAX_BASE_FIELD_COUNT + "个字段，本次" + items.size() + "个");
            return errors;
        }
        Set<String> keys = new HashSet<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            checkItem(items.get(i), i + 1, keys, errors);
        }
        return errors;
    }

    /**
     * 校验单条字段
     *
     * @param item   字段
     * @param seq    序号，从 1 开始
     * @param keys   已出现的字段标识，用于查重
     * @param errors 错误收集器
     */
    private static void checkItem(BaseFieldItemDTO item, int seq, Set<String> keys, List<String> errors) {
        if (item == null) {
            errors.add("第" + seq + "条：条目不能为空");
            return;
        }
        String prefix = "第" + seq + "条：";
        checkKey(item.getFieldKey(), prefix, keys, errors);
        String fieldName = item.getFieldName();
        if (StrUtil.isBlank(fieldName)) {
            errors.add(prefix + "字段名称不能为空");
        } else if (fieldName.length() > MAX_NAME_LENGTH) {
            errors.add(prefix + "字段名称不能超过" + MAX_NAME_LENGTH + "个字符");
        }
        if (item.getDataType() == null) {
            errors.add(prefix + "数据类型不能为空");
        } else if (BaseFieldDataTypeEnum.of(item.getDataType()) == null) {
            errors.add(prefix + "数据类型只支持 1数值 2文本 3日期，当前为" + item.getDataType());
        }
        if (item.getSortNo() != null && item.getSortNo() < 0) {
            errors.add(prefix + "展示排序不能为负数");
        }
        if (item.getStatus() != null
                && !IntConst.ZERO.equals(item.getStatus())
                && !IntConst.ONE.equals(item.getStatus())) {
            errors.add(prefix + "状态只支持 1启用 0停用，当前为" + item.getStatus());
        }
    }

    /**
     * 校验字段标识
     *
     * @param fieldKey 字段标识
     * @param prefix   错误前缀
     * @param keys     已出现的字段标识
     * @param errors   错误收集器
     */
    private static void checkKey(String fieldKey, String prefix, Set<String> keys, List<String> errors) {
        if (StrUtil.isBlank(fieldKey)) {
            errors.add(prefix + "字段标识不能为空");
            return;
        }
        if (fieldKey.length() > MAX_KEY_LENGTH) {
            errors.add(prefix + "字段标识不能超过" + MAX_KEY_LENGTH + "个字符");
        }
        if (fieldKey.chars().anyMatch(Character::isWhitespace)) {
            // 字段标识要拼进流程发起报文，带空白会被基座当成另一个字段
            errors.add(prefix + "字段标识不能包含空白字符：" + fieldKey);
        }
        if (!keys.add(fieldKey)) {
            errors.add(prefix + "字段标识重复：" + fieldKey);
        }
    }
}
