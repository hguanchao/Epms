package com.epm.probation.biz.domain;

import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.StrUtil;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 批量调整入参归一化（纯函数）
 *
 * <p>空值剔除、去重且保留顺序；条数上限防止一次请求拖垮匹配链路。
 */
public final class BatchAdjustValidator {

    private BatchAdjustValidator() {
    }

    /**
     * 校验并归一化
     *
     * @param dataIds  原始数据ID
     * @param maxSize  单次上限
     * @return 校验结果
     */
    public static Validation check(Collection<String> dataIds, int maxSize) {
        if (CollUtil.isEmpty(dataIds)) {
            return Validation.reject("请选择员工");
        }
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (String dataId : dataIds) {
            if (StrUtil.isNotBlank(dataId)) {
                ids.add(dataId.trim());
            }
        }
        if (ids.isEmpty()) {
            return Validation.reject("请选择员工");
        }
        if (ids.size() > maxSize) {
            return Validation.reject("单次最多处理 " + maxSize + " 名员工");
        }
        return Validation.allow(List.copyOf(ids));
    }

    /**
     * 校验结果
     */
    public record Validation(boolean allowed, String reason, List<String> dataIds) {

        public static Validation allow(List<String> dataIds) {
            return new Validation(true, null, dataIds);
        }

        public static Validation reject(String reason) {
            return new Validation(false, reason, List.of());
        }
    }
}
